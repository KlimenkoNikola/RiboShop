package ba.riboshop.repo;

import ba.riboshop.domain.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    long countByCategoryId(Long categoryId);

    Optional<Product> findBySku(String sku);

    @Query("select distinct p from Product p left join fetch p.category where p.id in :ids")
    List<Product> findAllWithCategory(@Param("ids") Collection<Long> ids);

    @Query("select p from Product p left join fetch p.category left join fetch p.images where p.id = :id")
    Optional<Product> findWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> lockById(@Param("id") Long id);

    @Query("select p from Product p where p.id in :ids")
    List<Product> findAllByIdIn(@Param("ids") Collection<Long> ids);

    @Query(
            value = """
                    select p from Product p
                    where (:onlyActive = false or p.active = true)
                      and (:filterCategory = false or p.category.id in :categoryIds)
                      and (
                        :q is null
                        or lower(p.nameBs) like :q
                        or lower(p.nameEn) like :q
                        or lower(coalesce(p.sku, '')) like :q
                      )
                    """,
            countQuery = """
                    select count(p) from Product p
                    where (:onlyActive = false or p.active = true)
                      and (:filterCategory = false or p.category.id in :categoryIds)
                      and (
                        :q is null
                        or lower(p.nameBs) like :q
                        or lower(p.nameEn) like :q
                        or lower(coalesce(p.sku, '')) like :q
                      )
                    """
    )
    Page<Product> search(
            @Param("onlyActive") boolean onlyActive,
            @Param("filterCategory") boolean filterCategory,
            @Param("categoryIds") List<Long> categoryIds,
            @Param("q") String q,
            Pageable pageable
    );
}
