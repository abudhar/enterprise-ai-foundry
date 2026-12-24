package com.abudhar.foundry.app.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface FoundryOutboxRepository extends JpaRepository<FoundryOutboxEntity, UUID> {
}
