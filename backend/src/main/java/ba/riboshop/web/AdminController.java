package ba.riboshop.web;

import ba.riboshop.service.AdminQueryService;
import ba.riboshop.service.CategoryService;
import ba.riboshop.service.ContactService;
import ba.riboshop.service.CurrentUser;
import ba.riboshop.service.OrderService;
import ba.riboshop.service.ProductService;
import ba.riboshop.web.dto.AuthDtos.UserResponse;
import ba.riboshop.web.dto.CatalogDtos.CategoryDto;
import ba.riboshop.web.dto.CatalogDtos.CategoryRequest;
import ba.riboshop.web.dto.CatalogDtos.PageResponse;
import ba.riboshop.web.dto.CatalogDtos.ProductDto;
import ba.riboshop.web.dto.CatalogDtos.ProductRequest;
import ba.riboshop.web.dto.ShopDtos.ActiveRequest;
import ba.riboshop.web.dto.ShopDtos.AuditDto;
import ba.riboshop.web.dto.ShopDtos.ContactDto;
import ba.riboshop.web.dto.ShopDtos.DiscountLogDto;
import ba.riboshop.web.dto.ShopDtos.OrderDto;
import ba.riboshop.web.dto.ShopDtos.PriceLogDto;
import ba.riboshop.web.dto.ShopDtos.StatusLogDto;
import ba.riboshop.web.dto.ShopDtos.StatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final CurrentUser currentUser;
    private final CategoryService categories;
    private final ProductService products;
    private final OrderService orders;
    private final ContactService contacts;
    private final AdminQueryService admin;

    public AdminController(
            CurrentUser currentUser,
            CategoryService categories,
            ProductService products,
            OrderService orders,
            ContactService contacts,
            AdminQueryService admin
    ) {
        this.currentUser = currentUser;
        this.categories = categories;
        this.products = products;
        this.orders = orders;
        this.contacts = contacts;
        this.admin = admin;
    }

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return categories.tree(false);
    }

    @PostMapping("/categories")
    public CategoryDto createCategory(@Valid @RequestBody CategoryRequest request) {
        return categories.create(request, currentUser.require());
    }

    @PutMapping("/categories/{id}")
    public CategoryDto updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return categories.update(id, request, currentUser.require());
    }

    @PostMapping(value = "/categories/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CategoryDto categoryImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return categories.updateImage(id, file, currentUser.require());
    }

    @DeleteMapping("/categories/{id}")
    public void deleteCategory(@PathVariable Long id) {
        categories.delete(id, currentUser.require());
    }

    @GetMapping("/products")
    public PageResponse<ProductDto> products(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return products.search(category, q, page, size, false, currentUser.require());
    }

    @PostMapping("/products")
    public ProductDto createProduct(@Valid @RequestBody ProductRequest request) {
        return products.create(request, currentUser.require());
    }

    @PutMapping("/products/{id}")
    public ProductDto updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return products.update(id, request, currentUser.require());
    }

    @PostMapping(value = "/products/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductDto productImages(@PathVariable Long id, @RequestPart("files") List<MultipartFile> files) {
        return products.addImages(id, files, currentUser.require());
    }

    @DeleteMapping("/products/{id}/images/{imageId}")
    public ProductDto deleteImage(@PathVariable Long id, @PathVariable Long imageId) {
        return products.deleteImage(id, imageId, currentUser.require());
    }

    @DeleteMapping("/products/{id}")
    public void deleteProduct(@PathVariable Long id) {
        products.delete(id, currentUser.require());
    }

    @GetMapping("/orders")
    public PageResponse<OrderDto> orders(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return orders.adminOrders(status, page, size);
    }

    @GetMapping("/orders/{id}")
    public OrderDto order(@PathVariable Long id) {
        return orders.get(id, currentUser.require(), true);
    }

    @PatchMapping("/orders/{id}/status")
    public OrderDto status(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return orders.updateStatus(id, request.status(), request.note(), currentUser.require());
    }

    @GetMapping("/users")
    public List<UserResponse> users() {
        return admin.users();
    }

    @PatchMapping("/users/{id}/active")
    public UserResponse active(@PathVariable Long id, @Valid @RequestBody ActiveRequest request) {
        return admin.setActive(id, request.active(), currentUser.require());
    }

    @GetMapping("/messages")
    public PageResponse<ContactDto> messages(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return contacts.list(page, size);
    }

    @PatchMapping("/messages/{id}/read")
    public ContactDto read(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean read) {
        return contacts.markRead(id, read);
    }

    @GetMapping("/logs/audit")
    public PageResponse<AuditDto> audit(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "30") int size) {
        return admin.audits(page, size);
    }

    @GetMapping("/logs/prices")
    public PageResponse<PriceLogDto> prices(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "30") int size) {
        return admin.prices(page, size);
    }

    @GetMapping("/logs/discounts")
    public PageResponse<DiscountLogDto> discounts(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "30") int size) {
        return admin.discounts(page, size);
    }

    @GetMapping("/logs/orders")
    public PageResponse<StatusLogDto> orderLogs(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "30") int size) {
        return admin.orderLogs(page, size);
    }
}
