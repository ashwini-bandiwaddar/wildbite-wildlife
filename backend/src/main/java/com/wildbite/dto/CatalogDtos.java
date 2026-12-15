package com.wildbite.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record DestinationDto(
            Long id,
            String name,
            String location,
            String state,
            String description,
            String activities,
            BigDecimal entryFee,
            BigDecimal safariPricePerPerson,
            String bestSeason,
            String imageUrl,
            boolean featured,
            boolean active
    ) {
    }

    public record DestinationRequest(
            @NotBlank(message = "Destination name is required") String name,
            @NotBlank(message = "Location is required") String location,
            @NotBlank(message = "State is required") String state,
            @NotBlank(message = "Description is required") String description,
            @NotBlank(message = "Activities are required") String activities,
            @NotNull @DecimalMin(value = "0.0") BigDecimal entryFee,
            @NotNull @DecimalMin(value = "1.0") BigDecimal safariPricePerPerson,
            @NotBlank(message = "Best season is required") String bestSeason,
            @NotBlank(message = "Image URL is required") String imageUrl,
            boolean featured,
            boolean active
    ) {
    }

    public record AnimalDto(
            Long id,
            String name,
            String species,
            String habitat,
            String foodHabits,
            String conservationStatus,
            String interestingFacts,
            String imageUrl,
            Long destinationId,
            String destinationName,
            boolean featured
    ) {
    }

    public record AnimalRequest(
            @NotBlank(message = "Animal name is required") String name,
            @NotBlank(message = "Species is required") String species,
            @NotBlank(message = "Habitat is required") String habitat,
            @NotBlank(message = "Food habits are required") String foodHabits,
            @NotBlank(message = "Conservation status is required") String conservationStatus,
            @NotBlank(message = "Interesting facts are required") String interestingFacts,
            @NotBlank(message = "Image URL is required") String imageUrl,
            Long destinationId,
            boolean featured
    ) {
    }
}
