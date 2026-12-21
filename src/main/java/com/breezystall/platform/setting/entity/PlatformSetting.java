package com.breezystall.platform.setting.entity;

import com.breezystall.common.infrastructure.persistence.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "platform_settings",
        indexes = {
                @Index(name = "idx_platform_settings_key", columnList = "key")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformSetting extends AuditableEntity {

    @Column(nullable = false, unique = true, length = 150)
    private String key;

    @Column(nullable = false, columnDefinition = "text")
    private String value;

    @Column(length = 255)
    private String description;
}
