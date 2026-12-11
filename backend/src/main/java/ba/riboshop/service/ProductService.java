package ba.riboshop.service;

import ba.riboshop.domain.DiscountHistory;
import ba.riboshop.domain.PriceHistory;
import ba.riboshop.domain.Product;
import ba.riboshop.domain.ProductImage;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.repo.CategoryRepository;
import ba.riboshop.repo.DiscountHistoryRepository;
import ba.riboshop.repo.PriceHistoryRepository;
import ba.riboshop.repo.ProductRepository;
import ba.riboshop.web.ApiException;
import ba.riboshop.web.dto.CatalogDtos.PageResponse;
import ba.riboshop.web.dto.CatalogDtos.ProductDto;
import ba.riboshop.web.dto.CatalogDtos.ProductRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final PriceHistoryRepository priceHistory;
    private final DiscountHistoryRepository discountHistory;
    private final CategoryService categoryService;
    private final ProductViews views;
    private final FileStorageService files;
    private final AuditService audit;

    public ProductService(
            ProductRepository products,
            CategoryRepository categories,
            PriceHistoryRepository priceHistory,
            DiscountHistoryRepository discountHistory,
            CategoryService categoryService,
            ProductViews views,
            FileStorageService files,
            AuditService audit
    ) {
        this.products = products;
        this.categories = categories;
        this.priceHistory = priceHistory;
        this.discountHistory = discountHistory;
        this.categoryService = categoryService;
        this.views = views;
        this.files = files;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductDto> search(String categorySlug, String query, int page, int size, boolean onlyActive, UserAccount viewer) {
        boolean filter = categorySlug != null && !categorySlug.isBlank();
        List<Long> ids = filter ? categoryService.idsForSlug(categorySlug, onlyActive) : List.of(-1L);
        String q = like(query);
        Page<Product> result = products.search(
                onlyActive,
                filter,
                ids,
                q,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 48), Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return mapPage(result, viewer);
    }

    @Transactional(readOnly = true)
    public ProductDto get(Long id, boolean onlyActive, UserAccount viewer) {
        Product product = products.findWithDetails(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Proizvod nije pronadjen."));
        if (onlyActive && !product.isActive()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Proizvod nije pronadjen.");
        }
        Set<Long> favorite = views.favoriteIds(viewer);
        Set<Long> wished = views.wishlistIds(viewer);
        return views.product(product, product.getImages(), favorite.contains(product.getId()), wished.contains(product.getId()));
    }

    @Transactional
    public ProductDto create(ProductRequest request, UserAccount actor) {
        Product product = new Product();
        apply(product, request, actor, true);
        products.save(product);
        recordPrice(product, product.getPrice(), product.getPrice(), actor, "initial");
        if (product.getDiscountPercent().signum() > 0 || product.getDiscountAmount().signum() > 0) {
            recordDiscount(product, null, null, null, null, actor, "initial");
        }
        audit.log(actor, "PRODUCT_CREATE", "product", product.getId(), product.getNameBs());
        return get(product.getId(), false, actor);
    }

    @Transactional
    public ProductDto update(Long id, ProductRequest request, UserAccount actor) {
        Product product = require(id);
        BigDecimal oldPrice = product.getPrice();
        BigDecimal oldPercent = product.getDiscountPercent();
        BigDecimal oldAmount = product.getDiscountAmount();
        Instant oldStart = product.getDiscountStartsAt();
        Instant oldEnd = product.getDiscountEndsAt();
        apply(product, request, actor, false);
        if (oldPrice.compareTo(product.getPrice()) != 0) {
            recordPrice(product, oldPrice, product.getPrice(), actor, "admin-update");
        }
        if (oldPercent.compareTo(product.getDiscountPercent()) != 0
                || oldAmount.compareTo(product.getDiscountAmount()) != 0
                || !Objects.equals(oldStart, product.getDiscountStartsAt())
                || !Objects.equals(oldEnd, product.getDiscountEndsAt())) {
            recordDiscount(product, oldPercent, oldAmount, oldStart, oldEnd, actor, "admin-update");
        }
        audit.log(actor, "PRODUCT_UPDATE", "product", product.getId(), product.getNameBs());
        return get(product.getId(), false, actor);
    }

    @Transactional
    public ProductDto addImages(Long id, List<MultipartFile> uploads, UserAccount actor) {
        Product product = products.findWithDetails(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Proizvod nije pronadjen."));
        if (uploads == null || uploads.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILE_REQUIRED", "Slika je obavezna.");
        }
        int order = product.getImages().size();
        for (MultipartFile upload : uploads) {
            ProductImage image = new ProductImage();
            image.setProduct(product);
            image.setPath(files.store(upload));
            image.setSortOrder(order++);
            product.getImages().add(image);
        }
        audit.log(actor, "PRODUCT_IMAGES", "product", product.getId(), uploads.size() + " images");
        return get(product.getId(), false, actor);
    }

    @Transactional
    public ProductDto deleteImage(Long productId, Long imageId, UserAccount actor) {
        Product product = products.findWithDetails(productId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Proizvod nije pronadjen."));
        ProductImage image = product.getImages().stream()
                .filter(item -> item.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Slika nije pronadjena."));
        product.getImages().remove(image);
        files.delete(image.getPath());
        audit.log(actor, "PRODUCT_IMAGE_DELETE", "product", product.getId(), image.getPath());
        return get(product.getId(), false, actor);
    }

    @Transactional
    public void delete(Long id, UserAccount actor) {
        Product product = products.findWithDetails(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Proizvod nije pronadjen."));
        product.getImages().forEach(image -> files.delete(image.getPath()));
        products.delete(product);
        audit.log(actor, "PRODUCT_DELETE", "product", id, product.getNameBs());
    }

    private void apply(Product product, ProductRequest request, UserAccount actor, boolean creating) {
        var category = categories.findById(request.categoryId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Kategorija nije pronadjena."));
        if (request.stock() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "STOCK", "Zaliha ne moze biti negativna.");
        }
        String sku = Texts.clean(request.sku());
        if (sku != null) {
            products.findBySku(sku).filter(existing -> !existing.getId().equals(product.getId())).ifPresent(existing -> {
                throw new ApiException(HttpStatus.CONFLICT, "SKU_TAKEN", "SKU je vec zauzet.");
            });
        }
        BigDecimal percent = PriceCalculator.money(request.discountPercent());
        BigDecimal amount = PriceCalculator.money(request.discountAmount());
        if (request.discountStartsAt() != null && request.discountEndsAt() != null
                && request.discountEndsAt().isBefore(request.discountStartsAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DISCOUNT_WINDOW", "Kraj popusta je prije pocetka.");
        }
        String nameEn = Texts.clean(request.nameEn());
        product.setCategory(category);
        product.setSku(sku);
        product.setNameBs(request.nameBs().trim());
        product.setNameEn(nameEn == null ? product.getNameBs() : nameEn);
        product.setDescriptionBs(Texts.clean(request.descriptionBs()));
        product.setDescriptionEn(Texts.clean(request.descriptionEn()));
        product.setPrice(PriceCalculator.money(request.price()));
        product.setDiscountPercent(percent);
        product.setDiscountAmount(amount);
        product.setDiscountStartsAt(request.discountStartsAt());
        product.setDiscountEndsAt(request.discountEndsAt());
        product.setStock(request.stock());
        product.setActive(request.active() == null || request.active());
        if (creating) {
            product.setImages(new ArrayList<>());
        }
    }

    private void recordPrice(Product product, BigDecimal oldPrice, BigDecimal newPrice, UserAccount actor, String reason) {
        PriceHistory row = new PriceHistory();
        row.setProduct(product);
        row.setOldPrice(PriceCalculator.money(oldPrice));
        row.setNewPrice(PriceCalculator.money(newPrice));
        row.setChangedBy(actor);
        row.setReason(reason);
        row.setCreatedAt(Instant.now());
        priceHistory.save(row);
    }

    private void recordDiscount(Product product, BigDecimal oldPercent, BigDecimal oldAmount, Instant oldStart, Instant oldEnd, UserAccount actor, String note) {
        DiscountHistory row = new DiscountHistory();
        row.setProduct(product);
        row.setOldPercent(oldPercent == null ? null : PriceCalculator.money(oldPercent));
        row.setNewPercent(product.getDiscountPercent());
        row.setOldAmount(oldAmount == null ? null : PriceCalculator.money(oldAmount));
        row.setNewAmount(product.getDiscountAmount());
        row.setOldStartsAt(oldStart);
        row.setNewStartsAt(product.getDiscountStartsAt());
        row.setOldEndsAt(oldEnd);
        row.setNewEndsAt(product.getDiscountEndsAt());
        row.setChangedBy(actor);
        row.setNote(note);
        row.setCreatedAt(Instant.now());
        discountHistory.save(row);
    }

    private Product require(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Proizvod nije pronadjen."));
    }

    private PageResponse<ProductDto> mapPage(Page<Product> result, UserAccount viewer) {
        List<Long> ids = result.getContent().stream().map(Product::getId).toList();
        var withCategory = ids.isEmpty() ? List.<Product>of() : products.findAllWithCategory(ids);
        var imageMap = views.groupedImages(ids);
        Set<Long> favorite = views.favoriteIds(viewer);
        Set<Long> wished = views.wishlistIds(viewer);
        List<ProductDto> items = new ArrayList<>();
        for (Product pageItem : result.getContent()) {
            Product product = withCategory.stream().filter(item -> item.getId().equals(pageItem.getId())).findFirst().orElse(pageItem);
            items.add(views.product(product, imageMap.getOrDefault(product.getId(), List.of()), favorite.contains(product.getId()), wished.contains(product.getId())));
        }
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    private String like(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        return "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
