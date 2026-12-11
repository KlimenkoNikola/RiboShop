package ba.riboshop.repo;

import ba.riboshop.domain.OrderStatusLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderStatusLogRepository extends JpaRepository<OrderStatusLog, Long> {
    Page<OrderStatusLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
