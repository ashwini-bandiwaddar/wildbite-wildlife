package com.wildbite.controller;

import com.wildbite.dto.CafeDtos.CafeCategoryDto;
import com.wildbite.dto.CafeDtos.CafeMenuItemDto;
import com.wildbite.dto.CafeDtos.CartItemRequest;
import com.wildbite.dto.CafeDtos.CartQuantityRequest;
import com.wildbite.dto.CafeDtos.CartSummaryDto;
import com.wildbite.dto.CafeDtos.FoodOrderResponse;
import com.wildbite.dto.CafeDtos.PlaceOrderRequest;
import com.wildbite.security.WildBiteUserPrincipal;
import com.wildbite.service.CafeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Integrated WildBite Cafe menu, shopping cart, billing, and food order endpoints.
 */
@RestController
@RequestMapping("/api")
public class CafeController {

    private final CafeService cafeService;

    public CafeController(CafeService cafeService) {
        this.cafeService = cafeService;
    }

    @GetMapping("/cafe/categories")
    public List<CafeCategoryDto> listCategories() {
        return cafeService.listCategories();
    }

    @GetMapping("/cafe/menu")
    public List<CafeMenuItemDto> listMenu(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean vegOnly
    ) {
        return cafeService.listMenu(categoryId, q, vegOnly, true);
    }

    @GetMapping("/cart")
    public CartSummaryDto getCart(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @RequestParam(required = false) String offerCode
    ) {
        return cafeService.getCart(principal.getUserId(), offerCode);
    }

    @PostMapping("/cart/items")
    public CartSummaryDto addToCart(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @Valid @RequestBody CartItemRequest request
    ) {
        return cafeService.addToCart(principal.getUserId(), request);
    }

    @PatchMapping("/cart/items/{cartItemId}")
    public CartSummaryDto updateQuantity(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @PathVariable Long cartItemId,
            @Valid @RequestBody CartQuantityRequest request
    ) {
        return cafeService.updateCartQuantity(principal.getUserId(), cartItemId, request.quantity());
    }

    @DeleteMapping("/cart/items/{cartItemId}")
    public CartSummaryDto removeCartItem(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @PathVariable Long cartItemId
    ) {
        return cafeService.removeCartItem(principal.getUserId(), cartItemId);
    }

    @PostMapping("/cafe/orders")
    public ResponseEntity<FoodOrderResponse> placeOrder(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @RequestBody(required = false) PlaceOrderRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cafeService.placeOrder(principal.getUserId(), request));
    }

    @GetMapping("/cafe/orders/my")
    public List<FoodOrderResponse> myOrders(@AuthenticationPrincipal WildBiteUserPrincipal principal) {
        return cafeService.getUserOrders(principal.getUserId());
    }

    @GetMapping("/cafe/orders/{id}")
    public FoodOrderResponse getOrderInvoice(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @PathVariable Long id
    ) {
        boolean isAdmin = "ROLE_ADMIN".equals(principal.getRoleName());
        return cafeService.getOrderForInvoice(principal.getUserId(), isAdmin, id);
    }
}
