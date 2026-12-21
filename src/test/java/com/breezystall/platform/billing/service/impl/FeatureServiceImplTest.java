package com.breezystall.platform.billing.service.impl;

import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.DuplicateResourceException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.billing.dto.req.FeatureRequest;
import com.breezystall.platform.billing.dto.res.FeatureResponse;
import com.breezystall.platform.billing.entity.Feature;
import com.breezystall.platform.billing.mapper.FeatureMapper;
import com.breezystall.platform.billing.repository.FeatureRepository;
import com.breezystall.platform.billing.repository.PlanFeatureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeatureServiceImplTest {

    @Mock
    private FeatureRepository featureRepository;

    @Mock
    private PlanFeatureRepository planFeatureRepository;

    @Mock
    private FeatureMapper featureMapper;

    @InjectMocks
    private FeatureServiceImpl featureService;

    private FeatureRequest request;
    private Feature feature;

    @BeforeEach
    void setUp() {

        request = new FeatureRequest();
        request.setCode("analytics");
        request.setName("Analytics");
        request.setCategory("insights");

        feature = Feature.builder()
                .code("ANALYTICS")
                .name("Analytics")
                .category("insights")
                .active(true)
                .build();
        feature.setId(UUID.randomUUID());
    }

    @Test
    void create_normalizesCodeAndSaves() {

        when(featureRepository.existsByCode("ANALYTICS")).thenReturn(false);
        when(featureRepository.save(any(Feature.class))).thenAnswer(i -> i.getArgument(0));
        when(featureMapper.toResponse(any(Feature.class)))
                .thenReturn(new FeatureResponse(
                        feature.getId(), "ANALYTICS", "Analytics", "insights",
                        null, true, null, null));

        FeatureResponse response = featureService.create(request);

        assertThat(response.code()).isEqualTo("ANALYTICS");
        verify(featureRepository).save(any(Feature.class));
    }

    @Test
    void create_duplicateCodeThrows() {

        when(featureRepository.existsByCode("ANALYTICS")).thenReturn(true);

        assertThatThrownBy(() -> featureService.create(request))
                .isInstanceOf(DuplicateResourceException.class);

        verify(featureRepository, never()).save(any());
    }

    @Test
    void getById_missingThrows() {

        UUID id = UUID.randomUUID();
        when(featureRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> featureService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_missingThrows() {

        UUID id = UUID.randomUUID();
        when(featureRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> featureService.update(id, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_inUseThrows() {

        UUID id = UUID.randomUUID();
        when(featureRepository.findById(id)).thenReturn(Optional.of(feature));
        when(planFeatureRepository.existsByFeatureId(id)).thenReturn(true);

        assertThatThrownBy(() -> featureService.delete(id))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("assigned to one or more plans");

        verify(featureRepository, never()).delete(any());
    }

    @Test
    void delete_unusedRemoves() {

        UUID id = feature.getId();
        when(featureRepository.findById(id)).thenReturn(Optional.of(feature));
        when(planFeatureRepository.existsByFeatureId(id)).thenReturn(false);

        featureService.delete(id);

        verify(featureRepository).delete(feature);
    }
}
