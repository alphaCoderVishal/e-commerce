package com.resumecommerce.backend.orders;

import com.resumecommerce.backend.common.exception.BusinessException;
import com.resumecommerce.backend.common.web.PagedResponse;
import com.resumecommerce.backend.orders.dto.OrderItemResponse;
import com.resumecommerce.backend.orders.dto.OrderResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> listOrders(UUID userId, int page, int size) {
        Page<OrderEntity> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
        List<OrderResponse> items = orders.getContent().stream().map(this::toResponse).toList();
        return new PagedResponse<>(items, orders.getNumber(), orders.getSize(), orders.getTotalElements(), orders.getTotalPages());
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID userId, UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Order not found", HttpStatus.NOT_FOUND));

        if (!order.getUserId().equals(userId)) {
            throw new BusinessException("Order not found", HttpStatus.NOT_FOUND);
        }

        return toResponse(order);
    }

    public OrderResponse toResponse(OrderEntity order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getVariantId(),
                        item.getSku(),
                        item.getName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getLineTotal()))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getPaymentStatus(),
                order.getPaymentProvider(),
                order.getTotalAmount(),
                order.getCurrency(),
                items,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
