package ba.riboshop.service;

import ba.riboshop.domain.Category;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.repo.CategoryRepository;
import ba.riboshop.repo.ProductRepository;
import ba.riboshop.web.ApiException;
import ba.riboshop.web.dto.CatalogDtos.CategoryDto;
import ba.riboshop.web.dto.CatalogDtos.CategoryRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CategoryService {
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final ProductViews views;
    private final FileStorageService files;
    private final AuditService audit;

    public CategoryService(
            CategoryRepository categories,
            ProductRepository products,
            ProductViews views,
            FileStorageService files,
            AuditService audit
    ) {
        this.categories = categories;
        this.products = products;
        this.views = views;
        this.files = files;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> tree(boolean onlyActive) {
        List<Category> all = categories.findAllWithParent();
        Map<Long, CategoryDto> nodes = new LinkedHashMap<>();
        List<Category> visible = all.stream().filter(category -> !onlyActive || category.isActive()).toList();
        for (Category category : visible) {
            nodes.put(category.getId(), views.category(category, new ArrayList<>()));
        }
        List<CategoryDto> roots = new ArrayList<>();
        for (Category category : visible) {
            CategoryDto node = nodes.get(category.getId());
            if (category.getParent() == null) {
                roots.add(node);
            } else if (nodes.containsKey(category.getParent().getId())) {
                nodes.get(category.getParent().getId()).children().add(node);
            }
        }
        return roots;
    }

    @Transactional(readOnly = true)
    public List<Long> idsForSlug(String slug, boolean onlyActive) {
        Category root = categories.findBySlug(slug)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Kategorija nije pronadjena."));
        if (onlyActive && !root.isActive()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Kategorija nije pronadjena.");
        }
        List<Category> all = categories.findAllWithParent();
        List<Long> ids = new ArrayList<>();
        collect(root.getId(), all, ids, onlyActive);
        return ids;
    }

    @Transactional
    public CategoryDto create(CategoryRequest request, UserAccount actor) {
        Category category = new Category();
        apply(category, request);
        categories.save(category);
        audit.log(actor, "CATEGORY_CREATE", "category", category.getId(), category.getSlug());
        return views.category(category, List.of());
    }

    @Transactional
    public CategoryDto update(Long id, CategoryRequest request, UserAccount actor) {
        Category category = require(id);
        apply(category, request);
        audit.log(actor, "CATEGORY_UPDATE", "category", category.getId(), category.getSlug());
        return views.category(category, List.of());
    }

    @Transactional
    public CategoryDto updateImage(Long id, MultipartFile file, UserAccount actor) {
        Category category = require(id);
        String previous = category.getImagePath();
        category.setImagePath(files.store(file));
        files.delete(previous);
        audit.log(actor, "CATEGORY_IMAGE", "category", category.getId(), category.getImagePath());
        return views.category(category, List.of());
    }

    @Transactional
    public void delete(Long id, UserAccount actor) {
        Category category = require(id);
        if (categories.countByParentId(id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "HAS_CHILDREN", "Prvo obrisite ili premjestite podkategorije.");
        }
        if (products.countByCategoryId(id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "HAS_PRODUCTS", "Kategorija ima proizvode i ne moze se obrisati.");
        }
        files.delete(category.getImagePath());
        categories.delete(category);
        audit.log(actor, "CATEGORY_DELETE", "category", id, category.getSlug());
    }

    private void apply(Category category, CategoryRequest request) {
        Category parent = null;
        if (request.parentId() != null) {
            parent = require(request.parentId());
            if (category.getId() != null) {
                Category cursor = parent;
                while (cursor != null) {
                    if (cursor.getId().equals(category.getId())) {
                        throw new ApiException(HttpStatus.BAD_REQUEST, "CATEGORY_CYCLE", "Kategorija ne moze biti sama sebi nadredjena.");
                    }
                    cursor = cursor.getParent();
                }
            }
        }
        String nameEn = Texts.clean(request.nameEn());
        category.setParent(parent);
        category.setNameBs(request.nameBs().trim());
        category.setNameEn(nameEn == null ? category.getNameBs() : nameEn);
        category.setDescriptionBs(Texts.clean(request.descriptionBs()));
        category.setDescriptionEn(Texts.clean(request.descriptionEn()));
        category.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        category.setActive(request.active() == null || request.active());
        category.setSlug(uniqueSlug(Slugs.slug(category.getNameBs()), category.getId()));
    }

    private String uniqueSlug(String base, Long currentId) {
        String slug = base;
        int suffix = 2;
        while (true) {
            var existing = categories.findBySlug(slug);
            if (existing.isEmpty() || existing.get().getId().equals(currentId)) {
                return slug;
            }
            slug = base + "-" + suffix++;
        }
    }

    private Category require(Long id) {
        return categories.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Kategorija nije pronadjena."));
    }

    private void collect(Long id, List<Category> all, List<Long> ids, boolean onlyActive) {
        ids.add(id);
        for (Category category : all) {
            if (category.getParent() != null && id.equals(category.getParent().getId()) && (!onlyActive || category.isActive())) {
                collect(category.getId(), all, ids, onlyActive);
            }
        }
    }
}
