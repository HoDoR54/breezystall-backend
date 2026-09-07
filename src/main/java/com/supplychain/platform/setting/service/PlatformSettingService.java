package com.supplychain.platform.setting.service;

import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import com.supplychain.platform.setting.dto.req.UpsertPlatformSettingRequest;
import com.supplychain.platform.setting.dto.res.PlatformSettingResponse;

public interface PlatformSettingService {

    PlatformSettingResponse upsert(
            String key,
            UpsertPlatformSettingRequest request
    );

    PlatformSettingResponse getByKey(String key);

    PageResponseDto<PlatformSettingResponse> getAll(PageRequestDto pageRequest);

    void deleteByKey(String key);
}
