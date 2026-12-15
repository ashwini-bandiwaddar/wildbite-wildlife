package com.wildbite.controller;

import com.wildbite.dto.OfferDtos.ApplyOfferResponse;
import com.wildbite.dto.OfferDtos.OfferDto;
import com.wildbite.service.OfferService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public endpoints for active seasonal offers and promo-code validation.
 */
@RestController
@RequestMapping("/api/offers")
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @GetMapping("/active")
    public List<OfferDto> listActiveOffers() {
        return offerService.listCurrentlyActiveOffers();
    }

    @GetMapping("/validate")
    public ApplyOfferResponse validateOffer(
            @RequestParam String code,
            @RequestParam(defaultValue = "ALL") String scope
    ) {
        return offerService.checkOffer(code, scope);
    }
}
