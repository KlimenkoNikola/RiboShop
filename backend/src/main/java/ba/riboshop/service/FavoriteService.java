package ba.riboshop.service;

import ba.riboshop.domain.Favorite;
import ba.riboshop.domain.Product;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.domain.WishlistItem;
import ba.riboshop.repo.FavoriteRepository;
import ba.riboshop.repo.ProductRepository;
import ba.riboshop.repo.WishlistRepository;
import ba.riboshop.web.ApiException;
import ba.riboshop.web.dto.CatalogDtos.ProductDto;
import ba.riboshop.web.dto.ShopDtos.WishlistDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class FavoriteService {
    private final FavoriteRepository favorites;
    private final WishlistRepository wishlist;
    private final ProductRepository products;
    private final ProductViews views;

    public FavoriteService(FavoriteRepository favorites, WishlistRepository wishlist, ProductRepository products, ProductViews views) {
        this.favorites = favorites;
        this.wishlist = wishlist;
        this.products = products;
        this.views = views;
    }

    public long count(UserAccount user) {
        return favorites.countByUser(user);
    }

    public long wishlistCount(UserAccount user) {
        return wishlist.countByUser(user);
    }

    @Transactional(readOnly = true)
    public List<ProductDto> listFavorites(UserAccount user) {
        List<Favorite> rows = favorites.findByUserOrderByCreatedAtDesc(user);
        return map(user, rows.stream().map(row -> row.getProduct().getId()).toList(), true);
    }

    @Transactional
    public ProductDto toggleFavorite(UserAccount user, Long productId) {
        Product product = requireProduct(productId);
        var existing = favorites.findByUserAndProductId(user, productId);
        if (existing.isPresent()) {
            favorites.delete(existing.get());
        } else {
            Favorite favorite = new Favorite();
            favorite.setUser(user);
            favorite.setProduct(product);
            favorite.setCreatedAt(Instant.now());
            favorites.save(favorite);
        }
        return views.product(product, views.groupedImages(List.of(productId)).getOrDefault(productId, List.of()),
                favorites.existsByUserAndProductId(user, productId),
                wishlist.existsByUserAndProductId(user, productId));
    }

    @Transactional(readOnly = true)
    public List<WishlistDto> listWishlist(UserAccount user) {
        List<WishlistItem> rows = wishlist.findByUserOrderByCreatedAtDesc(user);
        List<Long> ids = rows.stream().map(row -> row.getProduct().getId()).toList();
        var loaded = ids.isEmpty() ? List.<Product>of() : products.findAllWithCategory(ids);
        var imageMap = views.groupedImages(ids);
        var favoriteIds = views.favoriteIds(user);
        List<WishlistDto> result = new ArrayList<>();
        for (WishlistItem row : rows) {
            Product product = loaded.stream().filter(item -> item.getId().equals(row.getProduct().getId())).findFirst().orElse(row.getProduct());
            result.add(new WishlistDto(
                    row.getId(),
                    row.getNote(),
                    row.getCreatedAt(),
                    views.product(product, imageMap.getOrDefault(product.getId(), List.of()), favoriteIds.contains(product.getId()), true)
            ));
        }
        return result;
    }

    @Transactional
    public WishlistDto addWishlist(UserAccount user, Long productId, String note) {
        Product product = requireProduct(productId);
        WishlistItem item = wishlist.findByUserAndProductId(user, productId).orElseGet(() -> {
            WishlistItem created = new WishlistItem();
            created.setUser(user);
            created.setProduct(product);
            created.setCreatedAt(Instant.now());
            return created;
        });
        item.setNote(Texts.clean(note));
        wishlist.save(item);
        ProductDto dto = views.product(product, views.groupedImages(List.of(productId)).getOrDefault(productId, List.of()),
                favorites.existsByUserAndProductId(user, productId), true);
        return new WishlistDto(item.getId(), item.getNote(), item.getCreatedAt(), dto);
    }

    @Transactional
    public void removeWishlist(UserAccount user, Long productId) {
        wishlist.findByUserAndProductId(user, productId).ifPresent(wishlist::delete);
    }

    private List<ProductDto> map(UserAccount user, List<Long> ids, boolean favoriteFlag) {
        var loaded = ids.isEmpty() ? List.<Product>of() : products.findAllWithCategory(ids);
        var imageMap = views.groupedImages(ids);
        var wished = views.wishlistIds(user);
        List<ProductDto> result = new ArrayList<>();
        for (Long id : ids) {
            Product product = loaded.stream().filter(item -> item.getId().equals(id)).findFirst().orElse(null);
            if (product == null) {
                continue;
            }
            result.add(views.product(product, imageMap.getOrDefault(id, List.of()), favoriteFlag, wished.contains(id)));
        }
        return result;
    }

    private Product requireProduct(Long id) {
        return products.findWithDetails(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Proizvod nije pronadjen."));
    }
}
