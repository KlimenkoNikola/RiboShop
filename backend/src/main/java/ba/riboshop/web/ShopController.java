package ba.riboshop.web;

import ba.riboshop.service.CartService;
import ba.riboshop.service.CurrentUser;
import ba.riboshop.service.FavoriteService;
import ba.riboshop.web.dto.CatalogDtos.ProductDto;
import ba.riboshop.web.dto.ShopDtos.CartAddRequest;
import ba.riboshop.web.dto.ShopDtos.CartDto;
import ba.riboshop.web.dto.ShopDtos.CartQtyRequest;
import ba.riboshop.web.dto.ShopDtos.SummaryDto;
import ba.riboshop.web.dto.ShopDtos.WishlistDto;
import ba.riboshop.web.dto.ShopDtos.WishlistRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ShopController {
    private final CurrentUser currentUser;
    private final CartService carts;
    private final FavoriteService favorites;

    public ShopController(CurrentUser currentUser, CartService carts, FavoriteService favorites) {
        this.currentUser = currentUser;
        this.carts = carts;
        this.favorites = favorites;
    }

    @GetMapping("/me/summary")
    public SummaryDto summary() {
        return carts.summary(currentUser.require());
    }

    @GetMapping("/cart")
    public CartDto cart() {
        return carts.get(currentUser.require());
    }

    @PostMapping("/cart")
    public CartDto add(@Valid @RequestBody CartAddRequest request) {
        int quantity = request.quantity() == null ? 1 : request.quantity();
        return carts.add(currentUser.require(), request.productId(), quantity);
    }

    @PutMapping("/cart/{itemId}")
    public CartDto qty(@PathVariable Long itemId, @Valid @RequestBody CartQtyRequest request) {
        return carts.updateQty(currentUser.require(), itemId, request.quantity());
    }

    @DeleteMapping("/cart/{itemId}")
    public CartDto remove(@PathVariable Long itemId) {
        return carts.remove(currentUser.require(), itemId);
    }

    @GetMapping("/favorites")
    public List<ProductDto> favorites() {
        return favorites.listFavorites(currentUser.require());
    }

    @PostMapping("/favorites/{productId}")
    public ProductDto toggleFavorite(@PathVariable Long productId) {
        return favorites.toggleFavorite(currentUser.require(), productId);
    }

    @GetMapping("/wishlist")
    public List<WishlistDto> wishlist() {
        return favorites.listWishlist(currentUser.require());
    }

    @PostMapping("/wishlist/{productId}")
    public WishlistDto addWishlist(@PathVariable Long productId, @RequestBody(required = false) WishlistRequest request) {
        String note = request == null ? null : request.note();
        return favorites.addWishlist(currentUser.require(), productId, note);
    }

    @DeleteMapping("/wishlist/{productId}")
    public void removeWishlist(@PathVariable Long productId) {
        favorites.removeWishlist(currentUser.require(), productId);
    }
}
