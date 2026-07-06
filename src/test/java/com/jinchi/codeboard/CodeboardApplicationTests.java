package com.jinchi.codeboard;

import com.jinchi.codeboard.ai.AiCodeHelper;
import com.jinchi.codeboard.ai.AiCodeHelperService;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.service.Result;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class CodeboardApplicationTests {

    @Test
    void contextLoads() {
    }

    @Resource
    private AiCodeHelper aiCodeHelper;

    @Resource
    private AiCodeHelperService aiCodeHelperService;

    @Test
    void chat(){
        aiCodeHelper.chat("你好，我是一名程序员");
    }

    @Test
    void chatWithMessage(){
        UserMessage userMessage = UserMessage.from(
                TextContent.from("描述图片"),
                ImageContent.from("https://teams.paycrypto.com/assets/br-575ab789.svg")
        );
        aiCodeHelper.chatWithMessage(userMessage);
    }

    @Test
    void testChat(){
        String result = aiCodeHelperService.chat("你好，我是码农");
        System.out.println(result);
        result = aiCodeHelperService.chat("你好，我是谁？");
        System.out.println(result);
    }

    @Test
    void testForReport(){
        String userMessage = "你好，我是码农，学习编程两年，请帮我制定学习报告";
        AiCodeHelperService.Report report = aiCodeHelperService.chatReport(userMessage);
        System.out.println(report);
    }

    @Test
    void testWithRag(){
        Result<String> result = aiCodeHelperService.chatRag("怎么学习java");
        System.out.println(result);
        System.out.println(result.content());
    }

    @Test
    void testWithMcp(){
        String result = aiCodeHelperService.chat("什么是程序员鱼片？");
        System.out.println(result);
    }
}
