package com.abudhar.foundry.app.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface FoundryRunRepository extends JpaRepository<FoundryRunEntity, UUID> {
    Optional<FoundryRunEntity> findByRequestHash(String requestHash);
}
