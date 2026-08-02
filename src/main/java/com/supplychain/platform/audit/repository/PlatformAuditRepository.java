package com.supplychain.platform.audit.repository;

import com.supplychain.platform.audit.entity.PlatformAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PlatformAuditRepository
        extends JpaRepository<PlatformAuditLog, UUID> {

    Page<PlatformAuditLog> findAllByRequestId(
            String requestId,
            Pageable pageable
    );
}