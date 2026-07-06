package com.jinchi.codeboard.ai.tools;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class InterviewQuestionTool {

    private  static  final String URL = "https://www.mianshiya.com/search/all?searchText=";

    @Tool(name = "interviewQuestionSearch",value = """
            Retrieves relevant interview questions from mianshiya.com based on a keyword""")
    public String searchInterviewQuestion(@P(value = "the keyword to search") String keyword) {
        List<String> questions = new ArrayList<>();
        String encodedKeyword = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        String url = URL.concat(encodedKeyword);
        Document doc;
        try {
            doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0")
                    .timeout(5000)
                    .get();

        } catch (IOException e) {
            log.error("get web result error {}", e.getMessage());
            return e.getMessage();
        }
        Elements questionElements = doc.select(".ant-table-cell > a");
        questionElements.forEach(element -> questions.add(element.text().trim()));
        return String.join("\n", questions);
    }
}
