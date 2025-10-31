// path: ./src/main/java/com/example/demo/service/PriceSurveyService.java
package com.example.demo.service;

import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Objects;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import com.example.demo.ai.PriceExtractAi;
import com.example.demo.naver.NaverWebSearch;
import com.example.demo.web.HtmlFetcher;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class PriceSurveyService {

    private final NaverWebSearch naverWebSearch;
    private final HtmlFetcher htmlFetcher;
    private final PriceExtractAi priceExtractAi;

    private final Cache<String, String> htmlCache = Caffeine.newBuilder()
        .maximumSize(2000).build();

    @Data @Builder
    public static class PlacePrice {
        private String title;
        private String link;
        private double price;
        private double confidence;
        private String evidence;
    }

    @Data @Builder
    public static class PriceSurveyResult {
        private String address;
        private String foodName;
        private int totalTried;
        private int counted;
        private double average;     // 반올림된 평균
        private List<PlacePrice> details;
    }

    public Mono<PriceSurveyResult> survey(String address, String foodName, int limit) {
        return naverWebSearch.findPlaceLinks(address, foodName, limit)
            .flatMap(links -> Flux.fromIterable(links)
                .flatMap(link -> getHtmlCached(link)
                    .map(html -> {
                        String title = parseTitle(html, link);
                        var rec = priceExtractAi.extract(title, foodName, html == null ? "" : html);
                        return PlacePrice.builder()
                            .title(title)
                            .link(link)
                            .price(rec.price())
                            .confidence(rec.confidence())
                            .evidence(rec.evidence())
                            .build();
                    })
                , 4) // 동시 요청수 (과도하게 올리지 말 것)
                .collectList()
                .map(list -> {
                    DoubleSummaryStatistics stat = list.stream()
                        .map(pp -> pp.getPrice() >= 0 ? pp.getPrice() : null)
                        .filter(Objects::nonNull)
                        .mapToDouble(Double::doubleValue)
                        .summaryStatistics();
                    double avg = stat.getCount() > 0 ? Math.round(stat.getAverage()) : -1;

                    return PriceSurveyResult.builder()
                        .address(address)
                        .foodName(foodName)
                        .totalTried(list.size())
                        .counted((int) stat.getCount())
                        .average(avg)
                        .details(list)
                        .build();
                })
            );
    }

    private Mono<String> getHtmlCached(String url) {
        String cached = htmlCache.getIfPresent(url);
        if (cached != null) return Mono.just(cached);
        return htmlFetcher.get(url).map(html -> { htmlCache.put(url, html); return html; });
    }

    private String parseTitle(String html, String fallback) {
        try {
            Document doc = Jsoup.parse(html == null ? "" : html);
            String t = doc.title();
            if (t != null && !t.isBlank()) return t;
        } catch (Exception ignored) {}
        return "NaverPlace - " + fallback.substring(fallback.lastIndexOf('/') + 1);
    }
}
