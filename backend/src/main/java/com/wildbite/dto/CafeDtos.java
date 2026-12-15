package com.wildbite.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class CafeDtos {

    private CafeDtos() {
    }

    public record CafeCategoryDto(
            Long id,
            String name,
            String description,
            int displayOrder
    ) {
    }

    public record CafeCategoryRequest(
            @NotBlank(message = "Category name is required") String name,
            String description,
            @Min(1) int displayOrder
    ) {
    }

    public record CafeMenuItemDto(
            Long id,
            Long categoryId,
            String categoryName,
            String name,
            String description,
            BigDecimal price,
            String imageUrl,
            boolean vegetarian,
            boolean available
    ) {
    }

    public record CafeMenuItemRequest(
            @NotNull(message = "Category is required") Long categoryId,
            @NotBlank(message = "Item name is required") String name,
            @NotBlank(message = "Description is required") String description,
            @NotNull @DecimalMin(value = "1.0") BigDecimal price,
            @NotBlank(message = "Image URL is required") String imageUrl,
            boolean vegetarian,
            boolean available
    ) {
    }

    public record CartItemRequest(
            @NotNull(message = "Menu item ID is required") Long menuItemId,
            @Min(value = 1, message = "Quantity must be at least 1")
            @Max(value = 25, message = "Maximum 25 per item")
            int quantity
    ) {
    }

    public record CartQuantityRequest(
            @Min(value = 0, message = "Quantity cannot be negative")
            @Max(value = 25, message = "Maximum 25 per item")
            int quantity
    ) {
    }

    public record CartLineDto(
            Long cartItemId,
            Long menuItemId,
            String name,
            String categoryName,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal,
            String imageUrl,
            boolean vegetarian
    ) {
    }

    public record CartSummaryDto(
            List<CartLineDto> items,
            int totalQuantity,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal taxRatePercent,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            String appliedOfferCode
    ) {
    }

    public record PlaceOrderRequest(
            String offerCode,
            String deliveryNotes
    ) {
    }

    public record FoodOrderItemDto(
            Long id,
            Long menuItemId,
            String itemName,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal
    ) {
    }

    public record FoodOrderResponse(
            Long id,
            String orderCode,
            Long userId,
            String userName,
            String userEmail,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            String offerCode,
            String status,
            String deliveryNotes,
            List<FoodOrderItemDto> items,
            LocalDateTime createdAt
    ) {
    }

    public record OrderStatusUpdateRequest(
            @NotBlank(message = "Status is required") String status
    ) {
    }
}
