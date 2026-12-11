package ba.riboshop.repo;

import ba.riboshop.domain.Favorite;
import ba.riboshop.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    List<Favorite> findByUserOrderByCreatedAtDesc(UserAccount user);
    Optional<Favorite> findByUserAndProductId(UserAccount user, Long productId);
    boolean existsByUserAndProductId(UserAccount user, Long productId);
    long countByUser(UserAccount user);

    @Query("select f.product.id from Favorite f where f.user = :user")
    List<Long> findProductIds(@Param("user") UserAccount user);
}
