package ba.riboshop.web;

import ba.riboshop.service.CurrentUser;
import ba.riboshop.service.OrderService;
import ba.riboshop.web.dto.CatalogDtos.PageResponse;
import ba.riboshop.web.dto.ShopDtos.CheckoutRequest;
import ba.riboshop.web.dto.ShopDtos.OrderDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;
    private final CurrentUser currentUser;

    public OrderController(OrderService orders, CurrentUser currentUser) {
        this.orders = orders;
        this.currentUser = currentUser;
    }

    @PostMapping
    public OrderDto checkout(@Valid @RequestBody CheckoutRequest request) {
        return orders.checkout(currentUser.require(), request);
    }

    @GetMapping
    public PageResponse<OrderDto> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return orders.myOrders(currentUser.require(), page, size);
    }

    @GetMapping("/{id}")
    public OrderDto one(@PathVariable Long id) {
        return orders.get(id, currentUser.require(), false);
    }
}
