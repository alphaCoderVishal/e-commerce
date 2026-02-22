package com.resumecommerce.backend.payments;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ProcessedWebhookRepository extends JpaRepository<ProcessedWebhookEntity, UUID> {

    boolean existsByProviderAndEventId(PaymentProvider provider, String eventId);
}
