package ba.riboshop.repo;

import ba.riboshop.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findBySlug(String slug);
    boolean existsBySlug(String slug);
    long countByParentId(Long parentId);

    @Query("select distinct c from Category c left join fetch c.parent order by c.sortOrder asc, c.id asc")
    List<Category> findAllWithParent();
}
