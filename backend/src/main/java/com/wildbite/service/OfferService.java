package com.wildbite.service;

import com.wildbite.dto.OfferDtos.ApplyOfferResponse;
import com.wildbite.dto.OfferDtos.OfferDto;
import com.wildbite.dto.OfferDtos.OfferRequest;
import com.wildbite.exception.ApiException;
import com.wildbite.model.Offer;
import com.wildbite.repository.OfferRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages promotional and seasonal offers along with discount calculation.
 */
@Service
public class OfferService {

    private final OfferRepository offerRepository;

    public OfferService(OfferRepository offerRepository) {
        this.offerRepository = offerRepository;
    }

    @Transactional(readOnly = true)
    public List<OfferDto> listCurrentlyActiveOffers() {
        return offerRepository.findCurrentlyValid(LocalDate.now()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OfferDto> listAllOffersAdmin() {
        return offerRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Offer validateApplicableOffer(String code, String targetScope) {
        if (code == null || code.isBlank()) {
            return null;
        }
        Offer offer = offerRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Offer code not found: " + code));

        LocalDate today = LocalDate.now();
        if (!offer.isActive() || today.isBefore(offer.getValidFrom()) || today.isAfter(offer.getValidUntil())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Offer code is expired or inactive");
        }

        String scope = offer.getApplicableTo().toUpperCase();
        if (!"ALL".equals(scope) && !scope.equals(targetScope.toUpperCase())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Offer code " + offer.getCode() + " is only valid for " + scope);
        }
        return offer;
    }

    @Transactional(readOnly = true)
    public ApplyOfferResponse checkOffer(String code, String targetScope) {
        Offer offer = validateApplicableOffer(code, targetScope);
        return new ApplyOfferResponse(
                offer.getCode(),
                offer.getTitle(),
                offer.getDiscountPercent(),
                offer.getApplicableTo()
        );
    }

    public BigDecimal computeDiscount(BigDecimal subtotal, Offer offer) {
        if (offer == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return subtotal.multiply(offer.getDiscountPercent())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    @Transactional
    public OfferDto createOffer(OfferRequest request) {
        if (request.validUntil().isBefore(request.validFrom())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Valid until date cannot precede valid from date");
        }
        String code = request.code().trim().toUpperCase();
        if (offerRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Offer code already exists: " + code);
        }
        Offer offer = new Offer();
        applyFields(offer, request, code);
        return toDto(offerRepository.save(offer));
    }

    @Transactional
    public OfferDto updateOffer(Long id, OfferRequest request) {
        if (request.validUntil().isBefore(request.validFrom())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Valid until date cannot precede valid from date");
        }
        Offer offer = offerRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Offer not found"));
        String code = request.code().trim().toUpperCase();
        offerRepository.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ApiException(HttpStatus.CONFLICT, "Offer code already exists: " + code);
            }
        });
        applyFields(offer, request, code);
        return toDto(offerRepository.save(offer));
    }

    @Transactional
    public void deleteOffer(Long id) {
        if (!offerRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Offer not found");
        }
        offerRepository.deleteById(id);
    }

    private void applyFields(Offer offer, OfferRequest request, String code) {
        offer.setCode(code);
        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.setDiscountPercent(request.discountPercent());
        offer.setApplicableTo(request.applicableTo().trim().toUpperCase());
        offer.setValidFrom(request.validFrom());
        offer.setValidUntil(request.validUntil());
        offer.setSeasonal(request.seasonal());
        offer.setActive(request.active());
    }

    private OfferDto toDto(Offer o) {
        return new OfferDto(
                o.getId(),
                o.getCode(),
                o.getTitle(),
                o.getDescription(),
                o.getDiscountPercent(),
                o.getApplicableTo(),
                o.getValidFrom(),
                o.getValidUntil(),
                o.isSeasonal(),
                o.isActive()
        );
    }
}
