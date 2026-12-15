package com.wildbite.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class OfferDtos {

    private OfferDtos() {
    }

    public record OfferDto(
            Long id,
            String code,
            String title,
            String description,
            BigDecimal discountPercent,
            String applicableTo,
            LocalDate validFrom,
            LocalDate validUntil,
            boolean seasonal,
            boolean active
    ) {
    }

    public record OfferRequest(
            @NotBlank(message = "Offer code is required") String code,
            @NotBlank(message = "Title is required") String title,
            @NotBlank(message = "Description is required") String description,
            @NotNull @DecimalMin("1.0") @DecimalMax("80.0") BigDecimal discountPercent,
            @NotBlank(message = "Applicable scope is required") String applicableTo,
            @NotNull(message = "Valid from date is required") LocalDate validFrom,
            @NotNull(message = "Valid until date is required") LocalDate validUntil,
            boolean seasonal,
            boolean active
    ) {
    }

    public record ApplyOfferResponse(
            String code,
            String title,
            BigDecimal discountPercent,
            String applicableTo
    ) {
    }
}
