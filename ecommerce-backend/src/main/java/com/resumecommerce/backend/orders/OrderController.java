package com.resumecommerce.backend.orders;

import com.resumecommerce.backend.common.security.UserPrincipal;
import com.resumecommerce.backend.common.web.PagedResponse;
import com.resumecommerce.backend.orders.dto.OrderResponse;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    @Operation(summary = "List user orders")
    public PagedResponse<OrderResponse> listOrders(@AuthenticationPrincipal UserPrincipal principal,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return orderService.listOrders(principal.getId(), page, size);
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get single order")
    public OrderResponse getOrder(@AuthenticationPrincipal UserPrincipal principal,
                                  @PathVariable UUID orderId) {
        return orderService.getOrder(principal.getId(), orderId);
    }
}
