// path: ./src/main/java/com/example/demo/naver/NaverWebSearch.java
package com.example.demo.naver;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

import com.example.demo.web.HtmlFetcher;
import reactor.core.publisher.Mono;

/**
 * 네이버 통합검색 페이지에서 m.place.naver.com/restaurant/* 링크 추출
 * 검색어 = "{address} {food}"
 */
@Component
public class NaverWebSearch {

    private final HtmlFetcher fetcher;

    public NaverWebSearch(HtmlFetcher fetcher) {
        this.fetcher = fetcher;
    }

    public Mono<List<String>> findPlaceLinks(String address, String food, int limit) {
        int lim = Math.max(1, Math.min(30, limit));
        String q = URLEncoder.encode(address + " " + food, StandardCharsets.UTF_8);
        String url = "https://search.naver.com/search.naver?where=nexearch&sm=top_hty&query=" + q;
        return fetcher.get(url).map(html -> extractLinks(html, lim));
    }

    private List<String> extractLinks(String html, int limit) {
        // 1) 정규식으로 1차
        Pattern p = Pattern.compile("https://m\\.place\\.naver\\.com/restaurant/\\d+");
        Matcher m = p.matcher(html);
        Set<String> links = new LinkedHashSet<>();
        while (m.find() && links.size() < limit) links.add(m.group());

        // 2) 보조: Jsoup DOM 탐색
        if (links.size() < limit) {
            Document doc = Jsoup.parse(html);
            doc.select("a[href]").stream()
               .map(el -> el.attr("abs:href"))
               .filter(h -> h.startsWith("https://m.place.naver.com/restaurant/"))
               .limit(limit - links.size())
               .forEach(links::add);
        }
        return List.copyOf(links);
    }
}
