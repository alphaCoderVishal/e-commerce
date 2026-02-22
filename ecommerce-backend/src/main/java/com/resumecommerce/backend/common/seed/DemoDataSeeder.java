package com.resumecommerce.backend.common.seed;

import com.resumecommerce.backend.auth.UserEntity;
import com.resumecommerce.backend.auth.UserRepository;
import com.resumecommerce.backend.auth.UserRole;
import com.resumecommerce.backend.catalog.CatalogProduct;
import com.resumecommerce.backend.catalog.CatalogProductRepository;
import com.resumecommerce.backend.inventory.InventoryEntity;
import com.resumecommerce.backend.inventory.InventoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final CatalogProductRepository catalogRepository;
    private final InventoryRepository inventoryRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(UserRepository userRepository,
                          CatalogProductRepository catalogRepository,
                          InventoryRepository inventoryRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.catalogRepository = catalogRepository;
        this.inventoryRepository = inventoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        seedCatalogAndInventory();
    }

    private void seedUsers() {
        if (!userRepository.existsByEmailIgnoreCase("admin@demo.com")) {
            UserEntity admin = new UserEntity();
            admin.setEmail("admin@demo.com");
            admin.setPasswordHash(passwordEncoder.encode("Admin@12345"));
            admin.setRole(UserRole.ADMIN);
            userRepository.save(admin);
            log.info("Seeded admin user: admin@demo.com / Admin@12345");
        }

        if (!userRepository.existsByEmailIgnoreCase("user@demo.com")) {
            UserEntity user = new UserEntity();
            user.setEmail("user@demo.com");
            user.setPasswordHash(passwordEncoder.encode("User@12345"));
            user.setRole(UserRole.USER);
            userRepository.save(user);
            log.info("Seeded user account: user@demo.com / User@12345");
        }
    }

    private void seedCatalogAndInventory() {
        if (catalogRepository.existsBySlug("trail-running-shoe")) {
            return;
        }

        String redVariantId = UUID.randomUUID().toString();
        String blueVariantId = UUID.randomUUID().toString();

        CatalogProduct product = new CatalogProduct();
        product.setSlug("trail-running-shoe");
        product.setName("Trail Running Shoe");
        product.setDescription("Lightweight shoe with all-terrain grip.");
        product.setBrand("NorthRoad");
        product.setCategories(List.of("footwear", "sports"));
        product.setAttributes(Map.of("material", "mesh", "gender", "unisex"));
        product.setActive(true);
        product.setCreatedAt(Instant.now());
        product.setUpdatedAt(Instant.now());

        CatalogProduct.Variant red = new CatalogProduct.Variant();
        red.setVariantId(redVariantId);
        red.setSku("TRAIL-RUN-RED-42");
        red.setName("Red / Size 42");
        red.setPrice(new BigDecimal("89.99"));
        red.setCurrency("USD");
        red.setEnabled(true);
        red.setAttributes(Map.of("color", "red", "size", "42"));

        CatalogProduct.Variant blue = new CatalogProduct.Variant();
        blue.setVariantId(blueVariantId);
        blue.setSku("TRAIL-RUN-BLU-43");
        blue.setName("Blue / Size 43");
        blue.setPrice(new BigDecimal("92.99"));
        blue.setCurrency("USD");
        blue.setEnabled(true);
        blue.setAttributes(Map.of("color", "blue", "size", "43"));

        product.setVariants(List.of(red, blue));
        catalogRepository.save(product);

        InventoryEntity redStock = new InventoryEntity();
        redStock.setVariantId(redVariantId);
        redStock.setAvailableQty(20);
        redStock.setReservedQty(0);
        inventoryRepository.save(redStock);

        InventoryEntity blueStock = new InventoryEntity();
        blueStock.setVariantId(blueVariantId);
        blueStock.setAvailableQty(15);
        blueStock.setReservedQty(0);
        inventoryRepository.save(blueStock);

        log.info("Seeded catalog product and inventory");
    }
}
