package ba.riboshop.repo;

import ba.riboshop.domain.DiscountHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscountHistoryRepository extends JpaRepository<DiscountHistory, Long> {
    Page<DiscountHistory> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
