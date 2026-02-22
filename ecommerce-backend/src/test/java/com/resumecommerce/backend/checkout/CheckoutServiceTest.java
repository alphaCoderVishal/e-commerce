package com.resumecommerce.backend.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.resumecommerce.backend.cart.CartService;
import com.resumecommerce.backend.checkout.dto.CheckoutRequest;
import com.resumecommerce.backend.checkout.dto.CheckoutResponse;
import com.resumecommerce.backend.inventory.InventoryService;
import com.resumecommerce.backend.orders.OrderEntity;
import com.resumecommerce.backend.orders.OrderRepository;
import com.resumecommerce.backend.orders.OrderService;
import com.resumecommerce.backend.orders.OrderStatus;
import com.resumecommerce.backend.orders.dto.OrderResponse;
import com.resumecommerce.backend.payments.PaymentProvider;
import com.resumecommerce.backend.payments.PaymentService;
import com.resumecommerce.backend.payments.PaymentStatus;
import com.resumecommerce.backend.payments.PaymentTransactionEntity;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    @Mock
    private CartService cartService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderService orderService;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private PaymentService paymentService;

    private CheckoutService checkoutService;

    @BeforeEach
    void setUp() {
        checkoutService = new CheckoutService(
                cartService,
                orderRepository,
                orderService,
                inventoryService,
                paymentService,
                new SimpleMeterRegistry());
    }

    @Test
    void shouldReturnIdempotentReplayWhenOrderExists() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        OrderEntity existing = new OrderEntity();
        ReflectionTestUtils.setField(existing, "id", orderId);
        existing.setUserId(userId);
        existing.setStatus(OrderStatus.PENDING_PAYMENT);
        existing.setPaymentProvider(PaymentProvider.STRIPE);
        existing.setPaymentStatus(PaymentStatus.REQUIRES_ACTION);
        existing.setTotalAmount(new BigDecimal("20.00"));
        existing.setCurrency("USD");
        existing.setIdempotencyKey("idem-1");

        PaymentTransactionEntity tx = new PaymentTransactionEntity();
        tx.setOrderId(orderId);
        tx.setProvider(PaymentProvider.STRIPE);
        tx.setProviderPaymentId("pi_123");
        tx.setStatus(PaymentStatus.REQUIRES_ACTION);
        tx.setAmount(new BigDecimal("20.00"));
        tx.setCurrency("USD");

        when(orderRepository.findByUserIdAndIdempotencyKey(userId, "idem-1")).thenReturn(Optional.of(existing));
        when(paymentService.findByOrderId(any())).thenReturn(tx);
        when(orderService.toResponse(existing)).thenReturn(new OrderResponse(
                orderId,
                OrderStatus.PENDING_PAYMENT,
                PaymentStatus.REQUIRES_ACTION,
                PaymentProvider.STRIPE,
                new BigDecimal("20.00"),
                "USD",
                List.of(),
                Instant.now(),
                Instant.now()));

        CheckoutResponse response = checkoutService.checkout(
                userId,
                "idem-1",
                new CheckoutRequest(PaymentProvider.STRIPE)
        );

        assertThat(response.idempotentReplay()).isTrue();
        assertThat(response.paymentProvider()).isEqualTo(PaymentProvider.STRIPE);
        assertThat(response.providerPaymentId()).isEqualTo("pi_123");
    }
}
