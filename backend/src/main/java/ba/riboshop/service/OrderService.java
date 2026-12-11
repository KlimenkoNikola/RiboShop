package ba.riboshop.service;

import ba.riboshop.domain.Cart;
import ba.riboshop.domain.CartItem;
import ba.riboshop.domain.CustomerOrder;
import ba.riboshop.domain.OrderItem;
import ba.riboshop.domain.OrderStatus;
import ba.riboshop.domain.OrderStatusLog;
import ba.riboshop.domain.Product;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.repo.CartRepository;
import ba.riboshop.repo.OrderRepository;
import ba.riboshop.repo.OrderStatusLogRepository;
import ba.riboshop.repo.ProductRepository;
import ba.riboshop.web.ApiException;
import ba.riboshop.web.dto.CatalogDtos.PageResponse;
import ba.riboshop.web.dto.ShopDtos.CheckoutRequest;
import ba.riboshop.web.dto.ShopDtos.OrderDto;
import ba.riboshop.web.dto.ShopDtos.OrderItemDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final OrderStatusLogRepository statusLogs;
    private final CartRepository carts;
    private final ProductRepository products;
    private final AuditService audit;

    public OrderService(
            OrderRepository orders,
            OrderStatusLogRepository statusLogs,
            CartRepository carts,
            ProductRepository products,
            AuditService audit
    ) {
        this.orders = orders;
        this.statusLogs = statusLogs;
        this.carts = carts;
        this.products = products;
        this.audit = audit;
    }

    @Transactional
    public OrderDto checkout(UserAccount user, CheckoutRequest request) {
        Cart cart = carts.findDetailedByUser(user)
                .filter(existing -> !existing.getItems().isEmpty())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "CART_EMPTY", "Korpa je prazna."));
        CustomerOrder order = new CustomerOrder();
        order.setUser(user);
        order.setOrderNumber("RS-" + orders.nextOrderNumber());
        order.setStatus(OrderStatus.NEW);
        order.setCustomerName(request.customerName().trim());
        order.setEmail(request.email().trim());
        order.setPhone(Texts.clean(request.phone()));
        order.setAddress(request.address().trim());
        order.setCity(Texts.clean(request.city()));
        order.setPostalCode(Texts.clean(request.postalCode()));
        order.setNote(Texts.clean(request.note()));

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        Instant now = Instant.now();
        for (CartItem cartItem : List.copyOf(cart.getItems())) {
            Product product = products.lockById(cartItem.getProduct().getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Proizvod nije pronadjen."));
            if (!product.isActive()) {
                throw new ApiException(HttpStatus.CONFLICT, "UNAVAILABLE", "Proizvod vise nije dostupan: " + product.getNameBs());
            }
            if (product.getStock() < cartItem.getQuantity()) {
                throw new ApiException(HttpStatus.CONFLICT, "STOCK", "Nema dovoljno komada: " + product.getNameBs());
            }
            BigDecimal original = PriceCalculator.money(product.getPrice());
            BigDecimal unit = PriceCalculator.effective(product.getPrice(), product.getDiscountPercent(), product.getDiscountAmount(),
                    product.getDiscountStartsAt(), product.getDiscountEndsAt(), now);
            BigDecimal line = unit.multiply(BigDecimal.valueOf(cartItem.getQuantity())).setScale(2, RoundingMode.HALF_UP);
            BigDecimal originalLine = original.multiply(BigDecimal.valueOf(cartItem.getQuantity())).setScale(2, RoundingMode.HALF_UP);
            product.setStock(product.getStock() - cartItem.getQuantity());

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setProductName(product.getNameBs());
            item.setSku(product.getSku());
            item.setUnitPrice(unit);
            item.setOriginalPrice(original);
            item.setDiscountPercent(PriceCalculator.discountActive(product.getDiscountPercent(), product.getDiscountAmount(),
                    product.getDiscountStartsAt(), product.getDiscountEndsAt(), now) ? product.getDiscountPercent() : BigDecimal.ZERO);
            item.setQuantity(cartItem.getQuantity());
            item.setLineTotal(line);
            order.getItems().add(item);
            subtotal = subtotal.add(originalLine);
            total = total.add(line);
        }
        order.setSubtotal(PriceCalculator.money(subtotal));
        order.setTotal(PriceCalculator.money(total));
        order.setDiscountTotal(PriceCalculator.money(subtotal.subtract(total)));
        orders.save(order);
        writeStatus(order, null, OrderStatus.NEW, user, "Narudzba je kreirana.");
        cart.getItems().clear();
        cart.setUpdatedAt(now);
        audit.log(user, "ORDER_CREATE", "order", order.getId(), order.getOrderNumber());
        return toDto(order, true);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderDto> myOrders(UserAccount user, int page, int size) {
        Page<CustomerOrder> result = orders.findByUserOrderByCreatedAtDesc(user, page(page, size));
        return new PageResponse<>(result.getContent().stream().map(order -> toDto(order, false)).toList(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderDto> adminOrders(String status, int page, int size) {
        Page<CustomerOrder> result;
        if (status == null || status.isBlank()) {
            result = orders.findAllByOrderByCreatedAtDesc(page(page, size));
        } else {
            result = orders.findByStatusOrderByCreatedAtDesc(parse(status), page(page, size));
        }
        return new PageResponse<>(result.getContent().stream().map(order -> toDto(order, false)).toList(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public OrderDto get(Long id, UserAccount user, boolean admin) {
        CustomerOrder order = orders.findWithItems(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Narudzba nije pronadjena."));
        if (!admin && (order.getUser() == null || !order.getUser().getId().equals(user.getId()))) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Narudzba nije pronadjena.");
        }
        return toDto(order, true);
    }

    @Transactional
    public OrderDto updateStatus(Long id, String status, String note, UserAccount actor) {
        CustomerOrder order = orders.findWithItems(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Narudzba nije pronadjena."));
        OrderStatus next = parse(status);
        OrderStatus previous = order.getStatus();
        if (previous != next) {
            if (next == OrderStatus.CANCELLED && restoresStock(previous)) {
                adjustStock(order, 1);
            } else if (previous == OrderStatus.CANCELLED && next != OrderStatus.CANCELLED) {
                adjustStock(order, -1);
            }
            order.setStatus(next);
            writeStatus(order, previous, next, actor, Texts.clean(note));
            audit.log(actor, "ORDER_STATUS", "order", order.getId(), previous + " -> " + next);
        }
        return toDto(order, true);
    }

    private void adjustStock(CustomerOrder order, int direction) {
        for (OrderItem item : order.getItems()) {
            if (item.getProduct() == null) {
                continue;
            }
            Product product = products.lockById(item.getProduct().getId()).orElse(null);
            if (product == null) {
                continue;
            }
            int updated = product.getStock() + (direction * item.getQuantity());
            if (updated < 0) {
                throw new ApiException(HttpStatus.CONFLICT, "STOCK", "Nema dovoljno zalihe da se narudzba ponovo otvori.");
            }
            product.setStock(updated);
        }
    }

    private boolean restoresStock(OrderStatus previous) {
        return previous == OrderStatus.NEW || previous == OrderStatus.CONFIRMED || previous == OrderStatus.PROCESSING;
    }

    private void writeStatus(CustomerOrder order, OrderStatus previous, OrderStatus next, UserAccount actor, String note) {
        OrderStatusLog row = new OrderStatusLog();
        row.setOrder(order);
        row.setOldStatus(previous);
        row.setNewStatus(next);
        row.setChangedBy(actor);
        row.setNote(note);
        row.setCreatedAt(Instant.now());
        statusLogs.save(row);
    }

    private OrderStatus parse(String raw) {
        try {
            return OrderStatus.valueOf(raw.trim().toUpperCase());
        } catch (RuntimeException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "STATUS", "Nepoznat status narudzbe.");
        }
    }

    private PageRequest page(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
    }

    private OrderDto toDto(CustomerOrder order, boolean withItems) {
        List<OrderItemDto> items = new ArrayList<>();
        if (withItems) {
            for (OrderItem item : order.getItems()) {
                items.add(new OrderItemDto(
                        item.getId(),
                        item.getProduct() == null ? null : item.getProduct().getId(),
                        item.getProductName(),
                        item.getSku(),
                        item.getUnitPrice(),
                        item.getOriginalPrice(),
                        item.getDiscountPercent(),
                        item.getQuantity(),
                        item.getLineTotal()
                ));
            }
        }
        return new OrderDto(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus().name(),
                order.getCustomerName(),
                order.getEmail(),
                order.getPhone(),
                order.getAddress(),
                order.getCity(),
                order.getPostalCode(),
                order.getNote(),
                order.getSubtotal(),
                order.getDiscountTotal(),
                order.getTotal(),
                order.getCreatedAt(),
                items
        );
    }
}
