package ba.riboshop.repo;

import ba.riboshop.domain.UserAccount;
import ba.riboshop.domain.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {
    List<WishlistItem> findByUserOrderByCreatedAtDesc(UserAccount user);
    Optional<WishlistItem> findByUserAndProductId(UserAccount user, Long productId);
    boolean existsByUserAndProductId(UserAccount user, Long productId);
    long countByUser(UserAccount user);

    @Query("select w.product.id from WishlistItem w where w.user = :user")
    List<Long> findProductIds(@Param("user") UserAccount user);
}
