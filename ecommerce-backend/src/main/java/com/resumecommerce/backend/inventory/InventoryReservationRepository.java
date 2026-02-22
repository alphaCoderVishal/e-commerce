package com.resumecommerce.backend.inventory;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservationEntity, UUID> {

    List<InventoryReservationEntity> findByOrderIdAndStatus(UUID orderId, ReservationStatus status);

    List<InventoryReservationEntity> findByStatusAndExpiresAtBefore(ReservationStatus status, Instant expiresAt);
}
