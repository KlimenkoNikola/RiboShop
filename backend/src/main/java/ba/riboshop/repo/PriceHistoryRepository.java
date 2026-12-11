package ba.riboshop.repo;

import ba.riboshop.domain.PriceHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {
    Page<PriceHistory> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
