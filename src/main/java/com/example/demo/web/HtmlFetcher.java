// path: ./src/main/java/com/example/demo/web/HtmlFetcher.java
package com.example.demo.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class HtmlFetcher {
    private final WebClient client;
    private final Throttle throttle;
    private final long minDelayMs;

    public HtmlFetcher(
        Throttle throttle,
        @Value("${scraper.user-agent:Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome Safari}") String ua,
        @Value("${scraper.min-delay-ms:800}") long minDelayMs
    ) {
        this.throttle = throttle;
        this.minDelayMs = minDelayMs;
        this.client = WebClient.builder()
            .defaultHeader(HttpHeaders.USER_AGENT, ua)
            .defaultHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE + ",application/xhtml+xml")
            .exchangeStrategies(ExchangeStrategies.builder()
                .codecs(c -> c.defaultCodecs().maxInMemorySize(4 * 1024 * 1024))
                .build())
            .build();
    }

    public Mono<String> get(String url) {
        throttle.sleepAtLeast(minDelayMs);
        return client.get().uri(url).retrieve().bodyToMono(String.class).onErrorReturn("");
    }
}
