package ba.riboshop.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class CatalogDtos {
    private CatalogDtos() {
    }

    public record PageResponse<T>(List<T> items, int page, int size, long total) {
    }

    public record CategoryRequest(
            Long parentId,
            @NotBlank @Size(max = 200) String nameBs,
            @Size(max = 200) String nameEn,
            String descriptionBs,
            String descriptionEn,
            Integer sortOrder,
            Boolean active
    ) {
    }

    public record CategoryDto(
            Long id,
            Long parentId,
            String slug,
            String nameBs,
            String nameEn,
            String descriptionBs,
            String descriptionEn,
            String imagePath,
            int sortOrder,
            boolean active,
            List<CategoryDto> children
    ) {
    }

    public record ProductRequest(
            @NotNull Long categoryId,
            @Size(max = 80) String sku,
            @NotBlank @Size(max = 250) String nameBs,
            @Size(max = 250) String nameEn,
            String descriptionBs,
            String descriptionEn,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal discountPercent,
            @DecimalMin("0.00") BigDecimal discountAmount,
            Instant discountStartsAt,
            Instant discountEndsAt,
            @NotNull Integer stock,
            Boolean active
    ) {
    }

    public record ProductDto(
            Long id,
            Long categoryId,
            String categorySlug,
            String categoryNameBs,
            String categoryNameEn,
            String sku,
            String nameBs,
            String nameEn,
            String descriptionBs,
            String descriptionEn,
            BigDecimal price,
            BigDecimal effectivePrice,
            BigDecimal discountPercent,
            BigDecimal discountAmount,
            Instant discountStartsAt,
            Instant discountEndsAt,
            boolean discountActive,
            int stock,
            boolean active,
            List<String> images,
            boolean favorite,
            boolean wishlist,
            List<Long> imageIds
    ) {
    }
}
