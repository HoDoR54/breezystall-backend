package com.scm.platform.setting.service;

import com.scm.common.shared.web.pagination.PageRequestDto;
import com.scm.common.shared.web.pagination.PageResponseDto;
import com.scm.platform.setting.dto.req.UpsertPlatformSettingRequest;
import com.scm.platform.setting.dto.res.PlatformSettingResponse;

public interface PlatformSettingService {

    PlatformSettingResponse upsert(
            String key,
            UpsertPlatformSettingRequest request
    );

    PlatformSettingResponse getByKey(String key);

    PageResponseDto<PlatformSettingResponse> getAll(PageRequestDto pageRequest);

    void deleteByKey(String key);
}
