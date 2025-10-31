// path: ./src/main/java/com/example/demo/controller/PriceController.java
package com.example.demo.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.service.PriceSurveyService;
import com.example.demo.service.PriceSurveyService.PriceSurveyResult;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

@RestController
@Validated
@RequiredArgsConstructor
public class PriceController {

    private final PriceSurveyService priceSurveyService;

    // 예) /price/avg?address=밀양&food=국밥집&limit=10
    @GetMapping("/price/avg")
    public Mono<PriceSurveyResult> avgPrice(
            @RequestParam("address") @NotBlank String address,
            @RequestParam("food") @NotBlank String foodName,
            @RequestParam("limit") @Min(1) @Max(30) Integer limit // ✅ 이름 명시
    ) {
        return priceSurveyService.survey(address, foodName, limit);
    }
}
