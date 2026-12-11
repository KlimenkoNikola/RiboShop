package ba.riboshop.service;

import ba.riboshop.domain.Cart;
import ba.riboshop.domain.CartItem;
import ba.riboshop.domain.Product;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.repo.CartRepository;
import ba.riboshop.repo.ProductRepository;
import ba.riboshop.web.ApiException;
import ba.riboshop.web.dto.CatalogDtos.ProductDto;
import ba.riboshop.web.dto.ShopDtos.CartDto;
import ba.riboshop.web.dto.ShopDtos.CartItemDto;
import ba.riboshop.web.dto.ShopDtos.SummaryDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartService {
    private final CartRepository carts;
    private final ProductRepository products;
    private final ProductViews views;
    private final FavoriteService favorites;

    public CartService(CartRepository carts, ProductRepository products, ProductViews views, FavoriteService favorites) {
        this.carts = carts;
        this.products = products;
        this.views = views;
        this.favorites = favorites;
    }

    @Transactional(readOnly = true)
    public SummaryDto summary(UserAccount user) {
        return new SummaryDto(carts.sumQuantity(user), favorites.count(user), favorites.wishlistCount(user));
    }

    @Transactional
    public CartDto get(UserAccount user) {
        return toDto(load(user), user);
    }

    @Transactional
    public CartDto add(UserAccount user, Long productId, int quantity) {
        Product product = activeProduct(productId);
        Cart cart = load(user);
        CartItem item = cart.getItems().stream()
                .filter(existing -> existing.getProduct().getId().equals(productId))
                .findFirst()
                .orElse(null);
        int next = quantity + (item == null ? 0 : item.getQuantity());
        ensureStock(product, next);
        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(next);
            cart.getItems().add(item);
        } else {
            item.setQuantity(next);
        }
        cart.setUpdatedAt(Instant.now());
        return toDto(cart, user);
    }

    @Transactional
    public CartDto updateQty(UserAccount user, Long itemId, int quantity) {
        Cart cart = load(user);
        CartItem item = cart.getItems().stream()
                .filter(existing -> existing.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Stavka nije pronadjena."));
        Product product = activeProduct(item.getProduct().getId());
        ensureStock(product, quantity);
        item.setQuantity(quantity);
        cart.setUpdatedAt(Instant.now());
        return toDto(cart, user);
    }

    @Transactional
    public CartDto remove(UserAccount user, Long itemId) {
        Cart cart = load(user);
        cart.getItems().removeIf(item -> item.getId().equals(itemId));
        cart.setUpdatedAt(Instant.now());
        return toDto(cart, user);
    }

    private Cart load(UserAccount user) {
        return carts.findDetailedByUser(user).orElseGet(() -> {
            Cart cart = new Cart();
            cart.setUser(user);
            cart.setUpdatedAt(Instant.now());
            return carts.save(cart);
        });
    }

    private Product activeProduct(Long id) {
        Product product = products.findWithDetails(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Proizvod nije pronadjen."));
        if (!product.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNAVAILABLE", "Proizvod nije dostupan.");
        }
        return product;
    }

    private void ensureStock(Product product, int quantity) {
        if (quantity < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "QUANTITY", "Kolicina mora biti najmanje 1.");
        }
        if (product.getStock() < quantity) {
            throw new ApiException(HttpStatus.CONFLICT, "STOCK", "Nema dovoljno komada na stanju.");
        }
    }

    private CartDto toDto(Cart cart, UserAccount user) {
        var ids = cart.getItems().stream().map(item -> item.getProduct().getId()).toList();
        var loaded = ids.isEmpty() ? List.<Product>of() : products.findAllWithCategory(ids);
        var imageMap = views.groupedImages(ids);
        var favorite = views.favoriteIds(user);
        var wished = views.wishlistIds(user);
        List<CartItemDto> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            Product product = loaded.stream().filter(candidate -> candidate.getId().equals(item.getProduct().getId())).findFirst().orElse(item.getProduct());
            ProductDto dto = views.product(product, imageMap.getOrDefault(product.getId(), List.of()), favorite.contains(product.getId()), wished.contains(product.getId()));
            BigDecimal line = dto.effectivePrice().multiply(BigDecimal.valueOf(item.getQuantity())).setScale(2);
            total = total.add(line);
            items.add(new CartItemDto(item.getId(), item.getQuantity(), dto, line));
        }
        return new CartDto(items, PriceCalculator.money(total));
    }
}
