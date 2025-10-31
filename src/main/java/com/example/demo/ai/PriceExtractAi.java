// path: ./src/main/java/com/example/demo/ai/PriceExtractAi.java
package com.example.demo.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PriceExtractAi {

    private final ChatClient chatClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public PriceResult extract(String title, String foodName, String html) {
        String snippet = (html == null) ? "" :
                (html.length() <= 4800 ? html
                        : html.substring(0, 3200) + "\n...\n" + html.substring(html.length() - 1400));

        String systemText = """
            너는 HTML 텍스트에서 특정 음식의 가격을 찾는 모델이다.
            반드시 JSON 한 줄로만 출력:
            {"price": number, "confidence": number, "evidence": "string"}
            규칙:
            - '%FOOD%'의 '단품/대표' 가격 1개만 추출
            - 가격은 원 단위 숫자만(쉼표 제거). 없으면 -1
            - evidence에는 가격 근처의 짧은 원문
            """.replace("%FOOD%", foodName);

        String userText = "페이지 제목: " + safe(title) + "\n"
                + "[HTML 스니펫 시작]\n" + snippet + "\n[HTML 스니펫 끝]\n";

        String out = chatClient.prompt()
                .system(systemText)
                .user(userText)
                .call()
                .content();

        double price = -1, confidence = 0.0;
        String evidence = "";
        try {
            String json = sliceJson(out);
            if (json != null) {
                JsonNode root = mapper.readTree(json);
                if (root.has("price"))      price = root.get("price").asDouble(-1);
                if (root.has("confidence")) confidence = root.get("confidence").asDouble(0.0);
                if (root.has("evidence"))   evidence = root.get("evidence").asText("");
            }
        } catch (Exception ignored) {}
        return new PriceResult(price, confidence, evidence, out);
    }

    private String sliceJson(String s) {
        if (s == null) return null;
        int a = s.indexOf('{'); int b = s.lastIndexOf('}');
        return (a >= 0 && b > a) ? s.substring(a, b + 1) : null;
    }
    private String safe(String t) { return t == null ? "" : t; }

    public record PriceResult(double price, double confidence, String evidence, String raw) { }
}
