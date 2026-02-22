package com.resumecommerce.backend.inventory;

import com.resumecommerce.backend.common.exception.BusinessException;
import com.resumecommerce.backend.inventory.dto.InventoryAdjustRequest;
import com.resumecommerce.backend.inventory.dto.InventoryResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryRepository inventoryRepository;
    private final InventoryReservationRepository reservationRepository;

    @Value("${app.payments.reservation-ttl-minutes:15}")
    private long reservationTtlMinutes;

    public InventoryService(InventoryRepository inventoryRepository,
                            InventoryReservationRepository reservationRepository) {
        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public InventoryResponse adjustInventory(InventoryAdjustRequest request) {
        InventoryEntity inventory = inventoryRepository.findByVariantIdForUpdate(request.variantId())
                .orElseGet(() -> {
                    InventoryEntity entity = new InventoryEntity();
                    entity.setVariantId(request.variantId());
                    entity.setAvailableQty(0);
                    entity.setReservedQty(0);
                    return entity;
                });

        int next = inventory.getAvailableQty() + request.delta();
        if (next < 0) {
            throw new BusinessException("Available inventory cannot be negative", HttpStatus.BAD_REQUEST);
        }

        inventory.setAvailableQty(next);
        InventoryEntity saved = inventoryRepository.save(inventory);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public InventoryResponse getInventory(String variantId) {
        InventoryEntity inventory = inventoryRepository.findByVariantId(variantId)
                .orElseThrow(() -> new BusinessException("Inventory not found", HttpStatus.NOT_FOUND));
        return toResponse(inventory);
    }

    @Transactional
    public List<InventoryReservationEntity> reserve(UUID orderId, List<ReservationRequest> requests) {
        Instant expiresAt = Instant.now().plus(reservationTtlMinutes, ChronoUnit.MINUTES);
        List<InventoryReservationEntity> reservations = new ArrayList<>();

        for (ReservationRequest request : requests) {
            if (request.quantity() <= 0) {
                throw new BusinessException("Quantity must be positive", HttpStatus.BAD_REQUEST);
            }

            InventoryEntity inventory = inventoryRepository.findByVariantIdForUpdate(request.variantId())
                    .orElseThrow(() -> new BusinessException("Inventory missing for variant " + request.variantId(), HttpStatus.BAD_REQUEST));

            if (inventory.getAvailableQty() < request.quantity()) {
                throw new BusinessException(
                        "Insufficient stock for variant " + request.variantId(),
                        HttpStatus.CONFLICT
                );
            }

            inventory.setAvailableQty(inventory.getAvailableQty() - request.quantity());
            inventory.setReservedQty(inventory.getReservedQty() + request.quantity());
            inventoryRepository.save(inventory);

            InventoryReservationEntity reservation = new InventoryReservationEntity();
            reservation.setOrderId(orderId);
            reservation.setVariantId(request.variantId());
            reservation.setQuantity(request.quantity());
            reservation.setStatus(ReservationStatus.ACTIVE);
            reservation.setExpiresAt(expiresAt);
            reservations.add(reservationRepository.save(reservation));
        }

        return reservations;
    }

    @Transactional
    public void commitReservation(UUID orderId) {
        List<InventoryReservationEntity> reservations = reservationRepository.findByOrderIdAndStatus(orderId, ReservationStatus.ACTIVE);
        for (InventoryReservationEntity reservation : reservations) {
            InventoryEntity inventory = inventoryRepository.findByVariantIdForUpdate(reservation.getVariantId())
                    .orElseThrow(() -> new BusinessException("Inventory record missing", HttpStatus.INTERNAL_SERVER_ERROR));
            int reserved = inventory.getReservedQty() - reservation.getQuantity();
            inventory.setReservedQty(Math.max(0, reserved));
            inventoryRepository.save(inventory);

            reservation.setStatus(ReservationStatus.COMMITTED);
            reservationRepository.save(reservation);
        }
    }

    @Transactional
    public void releaseReservation(UUID orderId) {
        List<InventoryReservationEntity> reservations = reservationRepository.findByOrderIdAndStatus(orderId, ReservationStatus.ACTIVE);
        for (InventoryReservationEntity reservation : reservations) {
            InventoryEntity inventory = inventoryRepository.findByVariantIdForUpdate(reservation.getVariantId())
                    .orElseThrow(() -> new BusinessException("Inventory record missing", HttpStatus.INTERNAL_SERVER_ERROR));
            inventory.setReservedQty(Math.max(0, inventory.getReservedQty() - reservation.getQuantity()));
            inventory.setAvailableQty(inventory.getAvailableQty() + reservation.getQuantity());
            inventoryRepository.save(inventory);

            reservation.setStatus(ReservationStatus.RELEASED);
            reservationRepository.save(reservation);
        }
    }

    @Scheduled(fixedDelay = 300_000)
    @Transactional
    public void cleanupExpiredReservations() {
        List<InventoryReservationEntity> expired = reservationRepository
                .findByStatusAndExpiresAtBefore(ReservationStatus.ACTIVE, Instant.now());

        if (expired.isEmpty()) {
            return;
        }

        Map<UUID, List<InventoryReservationEntity>> byOrder = expired.stream()
                .collect(Collectors.groupingBy(InventoryReservationEntity::getOrderId));

        byOrder.forEach((orderId, reservations) -> {
            for (InventoryReservationEntity reservation : reservations) {
                InventoryEntity inventory = inventoryRepository.findByVariantIdForUpdate(reservation.getVariantId())
                        .orElse(null);
                if (inventory == null) {
                    continue;
                }
                inventory.setReservedQty(Math.max(0, inventory.getReservedQty() - reservation.getQuantity()));
                inventory.setAvailableQty(inventory.getAvailableQty() + reservation.getQuantity());
                inventoryRepository.save(inventory);

                reservation.setStatus(ReservationStatus.RELEASED);
                reservationRepository.save(reservation);
            }
            log.warn("Released expired reservations for orderId={}", orderId);
        });
    }

    private InventoryResponse toResponse(InventoryEntity entity) {
        return new InventoryResponse(entity.getVariantId(), entity.getAvailableQty(), entity.getReservedQty(), entity.getUpdatedAt());
    }

    public record ReservationRequest(String variantId, int quantity) {
    }
}
