package com.breezystall.platform.demo.repository;

import com.breezystall.platform.demo.entity.DemoRequest;
import com.breezystall.platform.demo.enums.DemoRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DemoRequestRepository extends JpaRepository<DemoRequest, UUID> {

    long countByStatus(DemoRequestStatus status);
}
