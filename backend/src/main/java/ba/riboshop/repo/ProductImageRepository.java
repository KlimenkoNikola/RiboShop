package ba.riboshop.repo;

import ba.riboshop.domain.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    @Query("select i from ProductImage i where i.product.id in :ids order by i.sortOrder asc, i.id asc")
    List<ProductImage> findForProducts(@Param("ids") Collection<Long> ids);
}
