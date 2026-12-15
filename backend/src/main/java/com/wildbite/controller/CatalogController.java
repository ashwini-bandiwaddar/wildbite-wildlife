package com.wildbite.controller;

import com.wildbite.dto.CatalogDtos.AnimalDto;
import com.wildbite.dto.CatalogDtos.DestinationDto;
import com.wildbite.service.CatalogService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public catalog endpoints for browsing and searching wildlife destinations and animals.
 */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/destinations")
    public List<DestinationDto> listDestinations(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String state
    ) {
        return catalogService.listPublicDestinations(q, state);
    }

    @GetMapping("/destinations/{id}")
    public DestinationDto getDestination(@PathVariable Long id) {
        return catalogService.getDestination(id);
    }

    @GetMapping("/animals")
    public List<AnimalDto> listAnimals(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status
    ) {
        return catalogService.listAnimals(q, status);
    }

    @GetMapping("/animals/{id}")
    public AnimalDto getAnimal(@PathVariable Long id) {
        return catalogService.getAnimal(id);
    }
}
