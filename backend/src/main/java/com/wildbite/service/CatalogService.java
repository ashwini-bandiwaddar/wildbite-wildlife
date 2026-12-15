package com.wildbite.service;

import com.wildbite.dto.CatalogDtos.AnimalDto;
import com.wildbite.dto.CatalogDtos.AnimalRequest;
import com.wildbite.dto.CatalogDtos.DestinationDto;
import com.wildbite.dto.CatalogDtos.DestinationRequest;
import com.wildbite.exception.ApiException;
import com.wildbite.model.Animal;
import com.wildbite.model.Destination;
import com.wildbite.repository.AnimalRepository;
import com.wildbite.repository.DestinationRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Provides wildlife destination and animal catalog operations for public browsing and admin CRUD.
 */
@Service
public class CatalogService {

    private final DestinationRepository destinationRepository;
    private final AnimalRepository animalRepository;

    public CatalogService(DestinationRepository destinationRepository, AnimalRepository animalRepository) {
        this.destinationRepository = destinationRepository;
        this.animalRepository = animalRepository;
    }

    @Transactional(readOnly = true)
    public List<DestinationDto> listPublicDestinations(String query, String state) {
        String q = normalizeBlank(query);
        String s = normalizeBlank(state);
        List<Destination> results = (q == null && s == null)
                ? destinationRepository.findByActiveTrueOrderByFeaturedDescNameAsc()
                : destinationRepository.searchActive(q, s);
        return results.stream().map(this::toDestinationDto).toList();
    }

    @Transactional(readOnly = true)
    public List<DestinationDto> listAllDestinationsAdmin() {
        return destinationRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDestinationDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public DestinationDto getDestination(Long id) {
        Destination dest = destinationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Destination not found"));
        return toDestinationDto(dest);
    }

    @Transactional
    public DestinationDto createDestination(DestinationRequest request) {
        Destination dest = new Destination();
        applyDestinationFields(dest, request);
        return toDestinationDto(destinationRepository.save(dest));
    }

    @Transactional
    public DestinationDto updateDestination(Long id, DestinationRequest request) {
        Destination dest = destinationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Destination not found"));
        applyDestinationFields(dest, request);
        return toDestinationDto(destinationRepository.save(dest));
    }

    @Transactional
    public void deleteDestination(Long id) {
        Destination dest = destinationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Destination not found"));
        dest.setActive(false);
        destinationRepository.save(dest);
    }

    @Transactional(readOnly = true)
    public List<AnimalDto> listAnimals(String query, String status) {
        String q = normalizeBlank(query);
        String s = normalizeBlank(status);
        List<Animal> animals = (q == null && s == null)
                ? animalRepository.findAllByOrderByFeaturedDescNameAsc()
                : animalRepository.searchAnimals(q, s);
        return animals.stream().map(this::toAnimalDto).toList();
    }

    @Transactional(readOnly = true)
    public AnimalDto getAnimal(Long id) {
        Animal animal = animalRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Animal not found"));
        return toAnimalDto(animal);
    }

    @Transactional
    public AnimalDto createAnimal(AnimalRequest request) {
        Animal animal = new Animal();
        applyAnimalFields(animal, request);
        return toAnimalDto(animalRepository.save(animal));
    }

    @Transactional
    public AnimalDto updateAnimal(Long id, AnimalRequest request) {
        Animal animal = animalRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Animal not found"));
        applyAnimalFields(animal, request);
        return toAnimalDto(animalRepository.save(animal));
    }

    @Transactional
    public void deleteAnimal(Long id) {
        if (!animalRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Animal not found");
        }
        animalRepository.deleteById(id);
    }

    private void applyDestinationFields(Destination dest, DestinationRequest request) {
        dest.setName(request.name().trim());
        dest.setLocation(request.location().trim());
        dest.setState(request.state().trim());
        dest.setDescription(request.description().trim());
        dest.setActivities(request.activities().trim());
        dest.setEntryFee(request.entryFee());
        dest.setSafariPricePerPerson(request.safariPricePerPerson());
        dest.setBestSeason(request.bestSeason().trim());
        dest.setImageUrl(request.imageUrl().trim());
        dest.setFeatured(request.featured());
        dest.setActive(request.active());
    }

    private void applyAnimalFields(Animal animal, AnimalRequest request) {
        animal.setName(request.name().trim());
        animal.setSpecies(request.species().trim());
        animal.setHabitat(request.habitat().trim());
        animal.setFoodHabits(request.foodHabits().trim());
        animal.setConservationStatus(request.conservationStatus().trim());
        animal.setInterestingFacts(request.interestingFacts().trim());
        animal.setImageUrl(request.imageUrl().trim());
        animal.setFeatured(request.featured());
        if (request.destinationId() != null) {
            Destination dest = destinationRepository.findById(request.destinationId())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Linked destination not found"));
            animal.setDestination(dest);
        } else {
            animal.setDestination(null);
        }
    }

    private DestinationDto toDestinationDto(Destination d) {
        return new DestinationDto(
                d.getId(),
                d.getName(),
                d.getLocation(),
                d.getState(),
                d.getDescription(),
                d.getActivities(),
                d.getEntryFee(),
                d.getSafariPricePerPerson(),
                d.getBestSeason(),
                d.getImageUrl(),
                d.isFeatured(),
                d.isActive()
        );
    }

    private AnimalDto toAnimalDto(Animal a) {
        return new AnimalDto(
                a.getId(),
                a.getName(),
                a.getSpecies(),
                a.getHabitat(),
                a.getFoodHabits(),
                a.getConservationStatus(),
                a.getInterestingFacts(),
                a.getImageUrl(),
                a.getDestination() != null ? a.getDestination().getId() : null,
                a.getDestination() != null ? a.getDestination().getName() : null,
                a.isFeatured()
        );
    }

    private String normalizeBlank(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
