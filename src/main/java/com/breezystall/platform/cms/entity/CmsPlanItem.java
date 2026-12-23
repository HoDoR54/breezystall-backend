package com.breezystall.platform.cms.entity;

import com.breezystall.common.infrastructure.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "cms_plan_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CmsPlanItem extends BaseEntity {

    @Column(nullable = false)
    private UUID planId;

    @Column(nullable = false)
    private UUID featureId;

    @Column(columnDefinition = "TEXT")
    private String label;

    @Column(nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean visible;
}
