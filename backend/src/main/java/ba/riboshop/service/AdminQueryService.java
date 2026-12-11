package ba.riboshop.service;

import ba.riboshop.domain.Role;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.repo.AuditLogRepository;
import ba.riboshop.repo.DiscountHistoryRepository;
import ba.riboshop.repo.OrderStatusLogRepository;
import ba.riboshop.repo.PriceHistoryRepository;
import ba.riboshop.repo.UserAccountRepository;
import ba.riboshop.web.ApiException;
import ba.riboshop.web.dto.AuthDtos.UserResponse;
import ba.riboshop.web.dto.CatalogDtos.PageResponse;
import ba.riboshop.web.dto.ShopDtos.AuditDto;
import ba.riboshop.web.dto.ShopDtos.DiscountLogDto;
import ba.riboshop.web.dto.ShopDtos.PriceLogDto;
import ba.riboshop.web.dto.ShopDtos.StatusLogDto;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminQueryService {
    private final UserAccountRepository users;
    private final AuditLogRepository audits;
    private final PriceHistoryRepository prices;
    private final DiscountHistoryRepository discounts;
    private final OrderStatusLogRepository statuses;
    private final AuditService audit;

    public AdminQueryService(
            UserAccountRepository users,
            AuditLogRepository audits,
            PriceHistoryRepository prices,
            DiscountHistoryRepository discounts,
            OrderStatusLogRepository statuses,
            AuditService audit
    ) {
        this.users = users;
        this.audits = audits;
        this.prices = prices;
        this.discounts = discounts;
        this.statuses = statuses;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> users() {
        return users.findAll().stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse setActive(Long id, boolean active, UserAccount actor) {
        UserAccount user = users.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Korisnik nije pronadjen."));
        if (!active && actor.getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SELF", "Ne mozete deaktivirati sopstveni nalog.");
        }
        if (!active && user.getRole() == Role.ADMIN && users.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LAST_ADMIN", "Zadnji admin nalog mora ostati aktivan.");
        }
        user.setActive(active);
        audit.log(actor, "USER_ACTIVE", "user", user.getId(), user.getUsername() + " active=" + active);
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditDto> audits(int page, int size) {
        var result = audits.findAllByOrderByCreatedAtDesc(page(page, size));
        var items = result.getContent().stream().map(row -> new AuditDto(
                row.getId(),
                row.getActor() == null ? null : row.getActor().getUsername(),
                row.getAction(),
                row.getEntityType(),
                row.getEntityId(),
                row.getDetails(),
                row.getCreatedAt()
        )).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PageResponse<PriceLogDto> prices(int page, int size) {
        var result = prices.findAllByOrderByCreatedAtDesc(page(page, size));
        var items = result.getContent().stream().map(row -> new PriceLogDto(
                row.getId(),
                row.getProduct().getId(),
                row.getProduct().getNameBs(),
                row.getOldPrice(),
                row.getNewPrice(),
                row.getChangedBy() == null ? null : row.getChangedBy().getUsername(),
                row.getReason(),
                row.getCreatedAt()
        )).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PageResponse<DiscountLogDto> discounts(int page, int size) {
        var result = discounts.findAllByOrderByCreatedAtDesc(page(page, size));
        var items = result.getContent().stream().map(row -> new DiscountLogDto(
                row.getId(),
                row.getProduct().getId(),
                row.getProduct().getNameBs(),
                row.getOldPercent(),
                row.getNewPercent(),
                row.getOldAmount(),
                row.getNewAmount(),
                row.getOldStartsAt(),
                row.getNewStartsAt(),
                row.getOldEndsAt(),
                row.getNewEndsAt(),
                row.getChangedBy() == null ? null : row.getChangedBy().getUsername(),
                row.getNote(),
                row.getCreatedAt()
        )).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PageResponse<StatusLogDto> orderLogs(int page, int size) {
        var result = statuses.findAllByOrderByCreatedAtDesc(page(page, size));
        var items = result.getContent().stream().map(row -> new StatusLogDto(
                row.getId(),
                row.getOrder().getOrderNumber(),
                row.getOldStatus() == null ? null : row.getOldStatus().name(),
                row.getNewStatus().name(),
                row.getChangedBy() == null ? null : row.getChangedBy().getUsername(),
                row.getNote(),
                row.getCreatedAt()
        )).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    private PageRequest page(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
    }
}
