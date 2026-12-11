package ba.riboshop.repo;

import ba.riboshop.domain.Cart;
import ba.riboshop.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {
    @Query("select distinct c from Cart c left join fetch c.items i left join fetch i.product where c.user = :user")
    Optional<Cart> findDetailedByUser(@Param("user") UserAccount user);

    Optional<Cart> findByUser(UserAccount user);

    @Query("select coalesce(sum(i.quantity), 0) from CartItem i where i.cart.user = :user")
    long sumQuantity(@Param("user") UserAccount user);
}
