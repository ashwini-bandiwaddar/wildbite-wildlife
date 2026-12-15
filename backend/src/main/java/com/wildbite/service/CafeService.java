package com.wildbite.service;

import com.wildbite.dto.CafeDtos.CafeCategoryDto;
import com.wildbite.dto.CafeDtos.CafeCategoryRequest;
import com.wildbite.dto.CafeDtos.CafeMenuItemDto;
import com.wildbite.dto.CafeDtos.CafeMenuItemRequest;
import com.wildbite.dto.CafeDtos.CartItemRequest;
import com.wildbite.dto.CafeDtos.CartLineDto;
import com.wildbite.dto.CafeDtos.CartSummaryDto;
import com.wildbite.dto.CafeDtos.FoodOrderItemDto;
import com.wildbite.dto.CafeDtos.FoodOrderResponse;
import com.wildbite.dto.CafeDtos.PlaceOrderRequest;
import com.wildbite.exception.ApiException;
import com.wildbite.model.CafeCategory;
import com.wildbite.model.CafeMenuItem;
import com.wildbite.model.CartItem;
import com.wildbite.model.FoodOrder;
import com.wildbite.model.FoodOrderItem;
import com.wildbite.model.Offer;
import com.wildbite.model.User;
import com.wildbite.repository.CafeCategoryRepository;
import com.wildbite.repository.CafeMenuItemRepository;
import com.wildbite.repository.CartItemRepository;
import com.wildbite.repository.FoodOrderRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the integrated WildBite Cafe menu, persistent shopping cart, tax/discount billing, and food orders.
 */
@Service
public class CafeService {

    private static final BigDecimal TAX_RATE_PERCENT = new BigDecimal("5.00");
    private static final BigDecimal TAX_MULTIPLIER = new BigDecimal("0.05");
    private static final Set<String> VALID_ORDER_STATUSES =
            Set.of("PLACED", "PREPARING", "READY", "DELIVERED", "CANCELLED");

    private final CafeCategoryRepository categoryRepository;
    private final CafeMenuItemRepository menuRepository;
    private final CartItemRepository cartRepository;
    private final FoodOrderRepository orderRepository;
    private final AuthService authService;
    private final OfferService offerService;
    private final NotificationService notificationService;

    public CafeService(
            CafeCategoryRepository categoryRepository,
            CafeMenuItemRepository menuRepository,
            CartItemRepository cartRepository,
            FoodOrderRepository orderRepository,
            AuthService authService,
            OfferService offerService,
            NotificationService notificationService
    ) {
        this.categoryRepository = categoryRepository;
        this.menuRepository = menuRepository;
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.authService = authService;
        this.offerService = offerService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<CafeCategoryDto> listCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .map(c -> new CafeCategoryDto(c.getId(), c.getName(), c.getDescription(), c.getDisplayOrder()))
                .toList();
    }

    @Transactional
    public CafeCategoryDto createCategory(CafeCategoryRequest request) {
        if (categoryRepository.findByNameIgnoreCase(request.name().trim()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Cafe category already exists");
        }
        CafeCategory cat = new CafeCategory();
        cat.setName(request.name().trim());
        cat.setDescription(request.description() != null ? request.description().trim() : null);
        cat.setDisplayOrder(request.displayOrder());
        CafeCategory saved = categoryRepository.save(cat);
        return new CafeCategoryDto(saved.getId(), saved.getName(), saved.getDescription(), saved.getDisplayOrder());
    }

    @Transactional(readOnly = true)
    public List<CafeMenuItemDto> listMenu(Long categoryId, String query, boolean vegOnly, boolean onlyAvailable) {
        String q = (query == null || query.isBlank()) ? null : query.trim();
        return menuRepository.searchMenu(categoryId, q, vegOnly, onlyAvailable).stream()
                .map(this::toMenuDto)
                .toList();
    }

    @Transactional
    public CafeMenuItemDto createMenuItem(CafeMenuItemRequest request) {
        CafeCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Cafe category not found"));
        CafeMenuItem item = new CafeMenuItem();
        applyMenuFields(item, category, request);
        return toMenuDto(menuRepository.save(item));
    }

    @Transactional
    public CafeMenuItemDto updateMenuItem(Long id, CafeMenuItemRequest request) {
        CafeMenuItem item = menuRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cafe menu item not found"));
        CafeCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Cafe category not found"));
        applyMenuFields(item, category, request);
        return toMenuDto(menuRepository.save(item));
    }

    @Transactional
    public void deleteMenuItem(Long id) {
        if (!menuRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Cafe menu item not found");
        }
        menuRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public CartSummaryDto getCart(Long userId, String offerCode) {
        List<CartItem> entries = cartRepository.findByUserIdOrderByCreatedAtAsc(userId);
        return buildCartSummary(entries, offerCode);
    }

    @Transactional
    public CartSummaryDto addToCart(Long userId, CartItemRequest request) {
        User user = authService.getRequiredUser(userId);
        CafeMenuItem menuItem = menuRepository.findById(request.menuItemId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cafe item not found"));
        if (!menuItem.isAvailable()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This cafe item is currently out of stock");
        }

        CartItem cartItem = cartRepository.findByUserIdAndMenuItemId(userId, menuItem.getId())
                .orElseGet(() -> {
                    CartItem created = new CartItem();
                    created.setUser(user);
                    created.setMenuItem(menuItem);
                    created.setQuantity(0);
                    return created;
                });

        int newQty = Math.min(25, cartItem.getQuantity() + request.quantity());
        cartItem.setQuantity(newQty);
        cartRepository.save(cartItem);
        return getCart(userId, null);
    }

    @Transactional
    public CartSummaryDto updateCartQuantity(Long userId, Long cartItemId, int quantity) {
        CartItem cartItem = cartRepository.findById(cartItemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cart item not found"));
        if (!cartItem.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not allowed to modify this cart item");
        }
        if (quantity <= 0) {
            cartRepository.delete(cartItem);
        } else {
            cartItem.setQuantity(quantity);
            cartRepository.save(cartItem);
        }
        return getCart(userId, null);
    }

    @Transactional
    public CartSummaryDto removeCartItem(Long userId, Long cartItemId) {
        return updateCartQuantity(userId, cartItemId, 0);
    }

    @Transactional
    public FoodOrderResponse placeOrder(Long userId, PlaceOrderRequest request) {
        User user = authService.getRequiredUser(userId);
        List<CartItem> entries = cartRepository.findByUserIdOrderByCreatedAtAsc(userId);
        if (entries.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Your WildBite Cafe cart is empty");
        }

        CartSummaryDto summary = buildCartSummary(entries, request != null ? request.offerCode() : null);

        FoodOrder order = new FoodOrder();
        order.setOrderCode("WB-CAF-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        order.setUser(user);
        order.setSubtotal(summary.subtotal());
        order.setDiscountAmount(summary.discountAmount());
        order.setTaxAmount(summary.taxAmount());
        order.setTotalAmount(summary.totalAmount());
        order.setOfferCode(summary.appliedOfferCode());
        order.setStatus("PLACED");
        order.setDeliveryNotes(
                request != null && request.deliveryNotes() != null ? request.deliveryNotes().trim() : null
        );

        for (CartItem entry : entries) {
            CafeMenuItem menuItem = entry.getMenuItem();
            FoodOrderItem line = new FoodOrderItem();
            line.setMenuItem(menuItem);
            line.setItemName(menuItem.getName());
            line.setUnitPrice(menuItem.getPrice());
            line.setQuantity(entry.getQuantity());
            line.setLineTotal(menuItem.getPrice()
                    .multiply(BigDecimal.valueOf(entry.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP));
            order.addItem(line);
        }

        FoodOrder saved = orderRepository.save(order);
        cartRepository.deleteByUserId(userId);

        notificationService.notifyUser(
                user,
                "Cafe Order Placed",
                "Order " + saved.getOrderCode() + " (Total: INR " + saved.getTotalAmount() + ") is being prepared.",
                "CAFE"
        );
        return toOrderResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FoodOrderResponse> getUserOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toOrderResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FoodOrderResponse getOrderForInvoice(Long requesterId, boolean isAdmin, Long orderId) {
        FoodOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
        if (!isAdmin && !order.getUser().getId().equals(requesterId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not allowed to access this invoice");
        }
        return toOrderResponse(order);
    }

    @Transactional(readOnly = true)
    public List<FoodOrderResponse> getAllOrdersAdmin() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toOrderResponse)
                .toList();
    }

    @Transactional
    public FoodOrderResponse adminUpdateOrderStatus(Long orderId, String status) {
        String normalized = status.trim().toUpperCase();
        if (!VALID_ORDER_STATUSES.contains(normalized)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid order status: " + status);
        }
        FoodOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Food order not found"));
        order.setStatus(normalized);
        FoodOrder saved = orderRepository.save(order);
        notificationService.notifyUser(
                order.getUser(),
                "Cafe Order Status Updated",
                "Your WildBite Cafe order " + saved.getOrderCode() + " is now " + normalized + ".",
                "CAFE"
        );
        return toOrderResponse(saved);
    }

    private CartSummaryDto buildCartSummary(List<CartItem> entries, String offerCode) {
        List<CartLineDto> lines = entries.stream()
                .map(e -> {
                    BigDecimal lineTotal = e.getMenuItem().getPrice()
                            .multiply(BigDecimal.valueOf(e.getQuantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                    return new CartLineDto(
                            e.getId(),
                            e.getMenuItem().getId(),
                            e.getMenuItem().getName(),
                            e.getMenuItem().getCategory().getName(),
                            e.getMenuItem().getPrice(),
                            e.getQuantity(),
                            lineTotal,
                            e.getMenuItem().getImageUrl(),
                            e.getMenuItem().isVegetarian()
                    );
                })
                .toList();

        int totalQuantity = lines.stream().mapToInt(CartLineDto::quantity).sum();
        BigDecimal subtotal = lines.stream()
                .map(CartLineDto::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        Offer offer = null;
        if (offerCode != null && !offerCode.isBlank() && subtotal.compareTo(BigDecimal.ZERO) > 0) {
            offer = offerService.validateApplicableOffer(offerCode, "CAFE");
        }
        BigDecimal discount = offerService.computeDiscount(subtotal, offer);
        BigDecimal taxable = subtotal.subtract(discount).max(BigDecimal.ZERO);
        BigDecimal tax = taxable.multiply(TAX_MULTIPLIER).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(tax).setScale(2, RoundingMode.HALF_UP);

        return new CartSummaryDto(
                lines,
                totalQuantity,
                subtotal,
                discount,
                TAX_RATE_PERCENT,
                tax,
                total,
                offer != null ? offer.getCode() : null
        );
    }

    private void applyMenuFields(CafeMenuItem item, CafeCategory category, CafeMenuItemRequest request) {
        item.setCategory(category);
        item.setName(request.name().trim());
        item.setDescription(request.description().trim());
        item.setPrice(request.price());
        item.setImageUrl(request.imageUrl().trim());
        item.setVegetarian(request.vegetarian());
        item.setAvailable(request.available());
    }

    private CafeMenuItemDto toMenuDto(CafeMenuItem m) {
        return new CafeMenuItemDto(
                m.getId(),
                m.getCategory().getId(),
                m.getCategory().getName(),
                m.getName(),
                m.getDescription(),
                m.getPrice(),
                m.getImageUrl(),
                m.isVegetarian(),
                m.isAvailable()
        );
    }

    private FoodOrderResponse toOrderResponse(FoodOrder o) {
        List<FoodOrderItemDto> itemDtos = o.getItems().stream()
                .map(i -> new FoodOrderItemDto(
                        i.getId(),
                        i.getMenuItem() != null ? i.getMenuItem().getId() : null,
                        i.getItemName(),
                        i.getUnitPrice(),
                        i.getQuantity(),
                        i.getLineTotal()
                ))
                .toList();
        return new FoodOrderResponse(
                o.getId(),
                o.getOrderCode(),
                o.getUser().getId(),
                o.getUser().getFullName(),
                o.getUser().getEmail(),
                o.getSubtotal(),
                o.getDiscountAmount(),
                o.getTaxAmount(),
                o.getTotalAmount(),
                o.getOfferCode(),
                o.getStatus(),
                o.getDeliveryNotes(),
                itemDtos,
                o.getCreatedAt()
        );
    }
}
