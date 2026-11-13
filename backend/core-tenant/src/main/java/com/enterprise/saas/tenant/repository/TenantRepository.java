package com.enterprise.saas.tenant.repository;

import com.enterprise.saas.tenant.model.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    Optional<Tenant> findBySlug(String slug);

    boolean existsBySlug(String slug);

    @Modifying
    @Query("UPDATE Tenant t SET t.currentStorageBytes = t.currentStorageBytes + :bytesDelta WHERE t.id = :tenantId")
    void updateStorageUsage(@Param("tenantId") UUID tenantId, @Param("bytesDelta") long bytesDelta);
}

