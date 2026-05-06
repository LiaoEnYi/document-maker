package com.guang.documentmaker.prompt;

import com.guang.documentmaker.constant.PromptConstant;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

/**
 * @Author L.
 * @Date 2026/5/6 15:01
 * @Description TODO
 * @Version 1.0
 */
//@SpringBootTest
public class PromptTemplateTest {
    @Test
    void promptTemplateInject() {
        String template = """
                Generate the filmography of 5 movies for {actor}.
                {format}
                """;
        PromptTemplate promptTemplate = PromptTemplate.builder().template(template).build();
        String render = promptTemplate.render(Map.of("actor", "andy",
                "format", "jack"));
        String contents = promptTemplate.getTemplate();
        System.out.println("contents = " + contents);
        System.out.println("render = " + render);
    }

}
