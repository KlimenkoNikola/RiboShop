package ba.riboshop.web;

import ba.riboshop.domain.UserAccount;
import ba.riboshop.service.CategoryService;
import ba.riboshop.service.ProductService;
import ba.riboshop.web.dto.CatalogDtos.CategoryDto;
import ba.riboshop.web.dto.CatalogDtos.PageResponse;
import ba.riboshop.web.dto.CatalogDtos.ProductDto;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CategoryService categories;
    private final ProductService products;
    private final ba.riboshop.repo.UserAccountRepository users;

    public CatalogController(CategoryService categories, ProductService products, ba.riboshop.repo.UserAccountRepository users) {
        this.categories = categories;
        this.products = products;
        this.users = users;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return categories.tree(true);
    }

    @GetMapping("/products")
    public PageResponse<ProductDto> products(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return products.search(category, q, page, size, true, viewer());
    }

    @GetMapping("/products/{id}")
    public ProductDto product(@PathVariable Long id) {
        return products.get(id, true, viewer());
    }

    private UserAccount viewer() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetails details)) {
            return null;
        }
        return users.findByUsername(details.getUsername()).filter(UserAccount::isActive).orElse(null);
    }
}
