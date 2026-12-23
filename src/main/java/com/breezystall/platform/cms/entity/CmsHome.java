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

@Entity
@Table(name = "cms_home")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CmsHome extends BaseEntity {

    @Column(columnDefinition = "TEXT")
    private String headline;

    @Column(columnDefinition = "TEXT")
    private String headlineAccent;

    @Column(columnDefinition = "TEXT")
    private String subheadline;

    @Column(length = 512)
    private String desktopImageKey;

    @Column(length = 512)
    private String mobileImageKey;
}
