package ba.riboshop.service;

import ba.riboshop.domain.Category;
import ba.riboshop.domain.Product;
import ba.riboshop.domain.ProductImage;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.repo.FavoriteRepository;
import ba.riboshop.repo.ProductImageRepository;
import ba.riboshop.repo.WishlistRepository;
import ba.riboshop.web.dto.CatalogDtos.CategoryDto;
import ba.riboshop.web.dto.CatalogDtos.ProductDto;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ProductViews {
    private final ProductImageRepository images;
    private final FavoriteRepository favorites;
    private final WishlistRepository wishlist;

    public ProductViews(ProductImageRepository images, FavoriteRepository favorites, WishlistRepository wishlist) {
        this.images = images;
        this.favorites = favorites;
        this.wishlist = wishlist;
    }

    public CategoryDto category(Category category, List<CategoryDto> children) {
        Long parentId = category.getParent() == null ? null : category.getParent().getId();
        return new CategoryDto(
                category.getId(),
                parentId,
                category.getSlug(),
                category.getNameBs(),
                category.getNameEn(),
                category.getDescriptionBs(),
                category.getDescriptionEn(),
                category.getImagePath(),
                category.getSortOrder(),
                category.isActive(),
                children
        );
    }

    public Map<Long, List<ProductImage>> groupedImages(Collection<Long> productIds) {
        Map<Long, List<ProductImage>> map = new HashMap<>();
        if (productIds.isEmpty()) {
            return map;
        }
        for (ProductImage image : images.findForProducts(productIds)) {
            map.computeIfAbsent(image.getProduct().getId(), key -> new ArrayList<>()).add(image);
        }
        return map;
    }

    public ProductDto product(Product product, List<ProductImage> shots, boolean favorite, boolean wished) {
        List<String> paths = shots == null ? List.of() : shots.stream().map(ProductImage::getPath).toList();
        List<Long> imageIds = shots == null ? List.of() : shots.stream().map(ProductImage::getId).toList();
        Instant now = Instant.now();
        boolean discount = PriceCalculator.discountActive(
                product.getDiscountPercent(),
                product.getDiscountAmount(),
                product.getDiscountStartsAt(),
                product.getDiscountEndsAt(),
                now
        );
        Category category = product.getCategory();
        return new ProductDto(
                product.getId(),
                category.getId(),
                category.getSlug(),
                category.getNameBs(),
                category.getNameEn(),
                product.getSku(),
                product.getNameBs(),
                product.getNameEn(),
                product.getDescriptionBs(),
                product.getDescriptionEn(),
                PriceCalculator.money(product.getPrice()),
                PriceCalculator.effective(product.getPrice(), product.getDiscountPercent(), product.getDiscountAmount(),
                        product.getDiscountStartsAt(), product.getDiscountEndsAt(), now),
                PriceCalculator.money(product.getDiscountPercent()),
                PriceCalculator.money(product.getDiscountAmount()),
                product.getDiscountStartsAt(),
                product.getDiscountEndsAt(),
                discount,
                product.getStock(),
                product.isActive(),
                paths,
                favorite,
                wished,
                imageIds
        );
    }

    public Set<Long> favoriteIds(UserAccount user) {
        if (user == null) {
            return Set.of();
        }
        return new HashSet<>(favorites.findProductIds(user));
    }

    public Set<Long> wishlistIds(UserAccount user) {
        if (user == null) {
            return Set.of();
        }
        return new HashSet<>(wishlist.findProductIds(user));
    }
}
