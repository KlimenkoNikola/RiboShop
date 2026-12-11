package ba.riboshop.repo;

import ba.riboshop.domain.CustomerOrder;
import ba.riboshop.domain.OrderStatus;
import ba.riboshop.domain.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    @Query(value = "select nextval('order_number_seq')", nativeQuery = true)
    Long nextOrderNumber();

    Page<CustomerOrder> findByUserOrderByCreatedAtDesc(UserAccount user, Pageable pageable);

    Page<CustomerOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<CustomerOrder> findByStatusOrderByCreatedAtDesc(OrderStatus status, Pageable pageable);

    @Query("select distinct o from CustomerOrder o left join fetch o.items where o.id = :id")
    Optional<CustomerOrder> findWithItems(@Param("id") Long id);
}
