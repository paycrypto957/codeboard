# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

`codeboard` 是基于 Spring Boot 3.5.13（Java 21、Maven）的服务，封装了一个 LangChain4j 驱动的 AI 助手，聚焦于编程学习与求职辅导。它对外暴露一个 SSE 流式接口，并在内部整合了 RAG、MCP 工具、函数调用、输入护栏与对话记忆。

## 构建 / 运行

```bash
./mvnw clean package                 # 构建并执行测试（会加载 Spring 上下文）
./mvnw spring-boot:run               # 本地运行（默认激活 `local` profile）
./mvnw test                          # 执行全部测试
./mvnw test -Dtest=CodeboardApplicationTests#testWithRag   # 执行单个测试方法
```

`CodeboardApplicationTests` 中的测试属于集成测试——它们会启动 Spring 容器并调用真实的 Qwen / BigModel 接口，因此执行时需要联网与有效的 API Key。

## 架构说明

AI 能力围绕 `AiServices` 代理（LangChain4j 的声明式接口模式）构建，而非手写 Prompt 代码。所有跨模块的装配都集中在 `AiCodeHelperServiceFactory`：

- **`AiCodeHelperService`**（`ai/AiCodeHelperService.java`）—— LangChain4j 声明式接口，每个方法对应一种调用形态：
  - `chat` —— 基础调用，附带 system prompt、RAG、工具与护栏
  - `chatReport` —— 结构化输出（返回 `Report` record）
  - `chatRag` —— 返回 `Result<String>`，可拿到 RAG 命中的来源内容
  - `chatStream(memoryId, message)` —— 响应式 `Flux<String>` 流式输出，通过 `@MemoryId` 区分会话
  - 所有方法共用 `src/main/resources/system-prompt.txt` 中的系统提示词，并被 `@InputGuardrails({SafeInputGuardrail.class})` 保护
- **`AiCodeHelperServiceFactory`** —— 装配代理所需的一切：`qwenChatModel`、`qwenStreamChatModel`、`ContentRetriever`（RAG）、`InterviewQuestionTool`（本地函数）、`McpToolProvider`（远程 MCP 网页搜索），以及基于 `memoryId` 的 `MessageWindowChatMemory`（窗口大小 10）。
- **`AiController`** —— 唯一的 HTTP 入口：`GET /ai/chat?memoryId=&message=`，返回 `Flux<ServerSentEvent<String>>`。
- **`AiCodeHelper`** —— 直接调用 `ChatModel` 的低层封装，仅被测试使用；不走代理，因此没有工具、RAG、记忆能力。

### RAG 流水线（`ai/rag/`）

- `EmbeddingStoreConfig` —— 注册 `InMemoryEmbeddingStore`（无持久化，每次启动都会重新构建）。
- `RagConfig` —— 启动时加载 `src/main/resources/docs/` 下的全部文件，按段落切片（10/8），在每个片段前拼接 `file_name` 元数据，使用 `qwenEmbeddingModel` 计算向量，最终构建 `EmbeddingStoreContentRetriever`（`maxResults=5`、`minScore=0.75`）。**新增或删除文档必须重启应用**——注入是在 Bean 构造阶段一次性完成的。

### 工具与 MCP

- `ai/tools/InterviewQuestionTool.java` —— `@Tool` 注解的函数，通过 Jsoup 抓取 `mianshiya.com` 的面试题，暴露给模型做函数调用。
- `ai/mcp/McpConfig.java` —— 注册一个走 SSE 的远程 MCP 客户端，连接 BigModel 的 `web_search` 接口。

### 护栏

- `ai/guardrail/SafeInputGuardrail.java` —— 在每条用户消息进入模型前，做一次 token 级黑名单（`kill`、`evil`）拦截。

## 需要留意的事项

- `application.yml` 直接将激活的 Spring profile 硬编码为 `local`，并且 **API Key（Qwen DashScope、BigModel）是明文提交在仓库中的**。请按真实密钥对待：对外分享仓库前先轮换，并避免粘贴到其它地方。
- `McpConfig` 通过 `@Value("${bigmodel.api-key}")` 读取 `bigmodel.api-key`。该属性定义在 `application.yml` 的顶层（不在任何 Spring 前缀下），因此 `${...}` 占位符是扁平的——如果想把它移到某个嵌套块下面，需要相应调整。
- `qwenStreamChatModel` 与 `qwenChatModel` Bean 由 `langchain4j-community-dashscope-spring-boot-starter` 根据 `application.yml` 中 `langchain4j.community.dashscope.*` 配置自动装配。
- Lombok 通过 `maven-compiler-plugin` 的 `annotationProcessorPaths` 接入（不仅仅是 `<optional>true</optional>`）。新增其它注解处理器时，需要同时扩展 `default-compile` 与 `default-testCompile` 两个 execution。
- `MessageWindowChatMemory.withMaxMessages(10)` 既作为固定 `chatMemory`、也作为按 `memoryId` 的 `chatMemoryProvider` 注入。流式调用走 provider；不带 `@MemoryId` 的方法（`chat`、`chatReport`、`chatRag`）共享同一个内存实例。