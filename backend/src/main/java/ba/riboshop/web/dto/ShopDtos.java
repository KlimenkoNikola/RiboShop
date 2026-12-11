package ba.riboshop.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ShopDtos {
    private ShopDtos() {
    }

    public record SummaryDto(long cartCount, long favoriteCount, long wishlistCount) {
    }

    public record CartAddRequest(@NotNull Long productId, @Min(1) Integer quantity) {
    }

    public record CartQtyRequest(@NotNull @Min(1) Integer quantity) {
    }

    public record CartItemDto(Long id, int quantity, CatalogDtos.ProductDto product, BigDecimal lineTotal) {
    }

    public record CartDto(List<CartItemDto> items, BigDecimal total) {
    }

    public record WishlistRequest(@Size(max = 500) String note) {
    }

    public record WishlistDto(Long id, String note, Instant createdAt, CatalogDtos.ProductDto product) {
    }

    public record CheckoutRequest(
            @NotBlank @Size(max = 200) String customerName,
            @NotBlank @Email String email,
            @Size(max = 50) String phone,
            @NotBlank @Size(max = 500) String address,
            @Size(max = 100) String city,
            @Size(max = 20) String postalCode,
            @Size(max = 1000) String note
    ) {
    }

    public record OrderItemDto(
            Long id,
            Long productId,
            String productName,
            String sku,
            BigDecimal unitPrice,
            BigDecimal originalPrice,
            BigDecimal discountPercent,
            int quantity,
            BigDecimal lineTotal
    ) {
    }

    public record OrderDto(
            Long id,
            String orderNumber,
            String status,
            String customerName,
            String email,
            String phone,
            String address,
            String city,
            String postalCode,
            String note,
            BigDecimal subtotal,
            BigDecimal discountTotal,
            BigDecimal total,
            Instant createdAt,
            List<OrderItemDto> items
    ) {
    }

    public record ContactRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 10, max = 4000) String message
    ) {
    }

    public record ContactDto(Long id, String name, String email, String message, boolean read, Instant createdAt) {
    }

    public record StatusRequest(@NotBlank String status, @Size(max = 500) String note) {
    }

    public record ActiveRequest(@NotNull Boolean active) {
    }

    public record AuditDto(Long id, String actor, String action, String entityType, Long entityId, String details, Instant createdAt) {
    }

    public record PriceLogDto(Long id, Long productId, String productName, BigDecimal oldPrice, BigDecimal newPrice, String actor, String reason, Instant createdAt) {
    }

    public record DiscountLogDto(
            Long id,
            Long productId,
            String productName,
            BigDecimal oldPercent,
            BigDecimal newPercent,
            BigDecimal oldAmount,
            BigDecimal newAmount,
            Instant oldStartsAt,
            Instant newStartsAt,
            Instant oldEndsAt,
            Instant newEndsAt,
            String actor,
            String note,
            Instant createdAt
    ) {
    }

    public record StatusLogDto(Long id, String orderNumber, String oldStatus, String newStatus, String actor, String note, Instant createdAt) {
    }
}
