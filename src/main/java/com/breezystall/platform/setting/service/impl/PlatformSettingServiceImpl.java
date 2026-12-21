package com.breezystall.platform.setting.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.common.shared.util.PageMapper;
import com.breezystall.common.shared.util.PageableUtils;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.setting.dto.req.UpsertPlatformSettingRequest;
import com.breezystall.platform.setting.dto.res.PlatformSettingResponse;
import com.breezystall.platform.setting.entity.PlatformSetting;
import com.breezystall.platform.setting.mapper.PlatformSettingMapper;
import com.breezystall.platform.setting.repository.PlatformSettingRepository;
import com.breezystall.platform.setting.service.PlatformSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PlatformSettingServiceImpl implements PlatformSettingService {

    private final PlatformSettingRepository settingRepository;
    private final PlatformSettingMapper settingMapper;


    @Override
    @Audit(
            action = "UPSERT",
            resource = "PLATFORM_SETTING",
            description = "Create or update a platform setting",
            entityId = "#result.id"
    )
    public PlatformSettingResponse upsert(
            String key,
            UpsertPlatformSettingRequest request
    ) {

        PlatformSetting setting = settingRepository.findByKey(key)
                .orElseGet(() -> PlatformSetting.builder()
                        .key(key)
                        .build());

        setting.setValue(request.getValue());
        setting.setDescription(request.getDescription());

        return settingMapper.toResponse(
                settingRepository.save(setting)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public PlatformSettingResponse getByKey(String key) {

        return settingMapper.toResponse(
                findSetting(key)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<PlatformSettingResponse> getAll(
            PageRequestDto pageRequest
    ) {

        Pageable pageable = PageableUtils.from(pageRequest);

        return PageMapper.from(
                settingRepository.findAll(pageable)
                        .map(settingMapper::toResponse)
        );
    }


    @Override
    @Audit(
            action = "DELETE",
            resource = "PLATFORM_SETTING",
            description = "Delete a platform setting"
    )
    public void deleteByKey(String key) {

        settingRepository.delete(
                findSetting(key)
        );
    }


    private PlatformSetting findSetting(String key) {

        return settingRepository.findByKey(key)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "Platform setting",
                                key,
                                "PLATFORM_SETTING_NOT_FOUND"
                        )
                );
    }
}
