package com.breezystall.platform.setting.service;

import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.setting.dto.req.UpsertPlatformSettingRequest;
import com.breezystall.platform.setting.dto.res.PlatformSettingResponse;

public interface PlatformSettingService {

    PlatformSettingResponse upsert(
            String key,
            UpsertPlatformSettingRequest request
    );

    PlatformSettingResponse getByKey(String key);

    PageResponseDto<PlatformSettingResponse> getAll(PageRequestDto pageRequest);

    void deleteByKey(String key);
}
