package com.resumecommerce.backend.payments;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransactionEntity, UUID> {

    Optional<PaymentTransactionEntity> findByProviderAndProviderPaymentId(PaymentProvider provider, String providerPaymentId);

    Optional<PaymentTransactionEntity> findByProviderAndIdempotencyKey(PaymentProvider provider, String idempotencyKey);

    Optional<PaymentTransactionEntity> findByOrderId(UUID orderId);
}
