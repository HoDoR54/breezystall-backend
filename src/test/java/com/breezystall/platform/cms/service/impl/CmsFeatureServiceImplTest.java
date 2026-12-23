package com.breezystall.platform.cms.service.impl;

import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.cms.dto.req.CmsFeatureRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsFeatureResponse;
import com.breezystall.platform.cms.entity.CmsFeature;
import com.breezystall.platform.cms.mapper.CmsMapper;
import com.breezystall.platform.cms.repository.CmsFeatureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CmsFeatureServiceImplTest {

    @Mock
    private CmsFeatureRepository repository;

    @Mock
    private CmsMapper cmsMapper;

    @InjectMocks
    private CmsFeatureServiceImpl service;

    private CmsFeature feature;

    @BeforeEach
    void setUp() {

        feature = CmsFeature.builder()
                .title("Orders from every chat")
                .description("Every conversation becomes an order.")
                .sortOrder(0)
                .build();
        feature.setId(UUID.randomUUID());

        lenient().when(cmsMapper.toResponse(any(CmsFeature.class))).thenAnswer(invocation -> {
            CmsFeature f = invocation.getArgument(0);
            return new CmsFeatureResponse(
                    f.getId(), f.getTitle(), f.getDescription(),
                    f.getSortOrder(), f.getCreatedAt(), f.getUpdatedAt()
            );
        });
    }


    @Test
    void create_appendsToEndWhenSortOrderMissing() {

        CmsFeature older = CmsFeature.builder().title("Old").sortOrder(4).build();
        when(repository.findAllByOrderBySortOrderAsc()).thenReturn(List.of(older));
        when(repository.save(any(CmsFeature.class))).thenAnswer(inv -> inv.getArgument(0));

        CmsFeatureRequest request = new CmsFeatureRequest();
        request.setTitle("New card");
        request.setDescription("New description");

        CmsFeatureResponse response = service.create(request);

        assertThat(response.title()).isEqualTo("New card");
        assertThat(response.sortOrder()).isEqualTo(5);
    }


    @Test
    void update_notFound_throws() {

        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        CmsFeatureRequest request = new CmsFeatureRequest();
        request.setTitle("X");

        assertThatThrownBy(() -> service.update(id, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }


    @Test
    void reorder_appliesListPositions() {

        CmsFeature first = CmsFeature.builder().title("A").sortOrder(9).build();
        first.setId(UUID.randomUUID());
        CmsFeature second = CmsFeature.builder().title("B").sortOrder(3).build();
        second.setId(UUID.randomUUID());

        when(repository.findAllById(any())).thenReturn(List.of(first, second));
        when(repository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        ReorderRequest request = new ReorderRequest();
        request.setIds(List.of(second.getId(), first.getId()));

        List<CmsFeatureResponse> result = service.reorder(request);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).id()).isEqualTo(second.getId());
        assertThat(result.get(0).sortOrder()).isEqualTo(0);
        assertThat(result.get(1).sortOrder()).isEqualTo(1);
    }


    @Test
    void reorder_unknownId_throws() {

        UUID known = UUID.randomUUID();
        UUID unknown = UUID.randomUUID();
        CmsFeature item = CmsFeature.builder().title("A").sortOrder(0).build();
        item.setId(known);

        when(repository.findAllById(any())).thenReturn(List.of(item));

        ReorderRequest request = new ReorderRequest();
        request.setIds(List.of(known, unknown));

        assertThatThrownBy(() -> service.reorder(request))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).saveAll(any());
    }
}
