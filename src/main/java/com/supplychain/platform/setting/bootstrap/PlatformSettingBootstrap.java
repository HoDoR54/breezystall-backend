package com.supplychain.platform.setting.bootstrap;

import com.supplychain.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.supplychain.platform.setting.entity.PlatformSetting;
import com.supplychain.platform.setting.repository.PlatformSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(4)
@RequiredArgsConstructor
public class PlatformSettingBootstrap implements BootstrapTask {

    private final PlatformSettingRepository settingRepository;


    @Override
    public void execute() {

        if (!settingRepository.existsByKey("platform.name")) {

            settingRepository.save(
                    PlatformSetting.builder()
                            .key("platform.name")
                            .value("Wyne Supply Chain")
                            .description("Display name of the platform")
                            .build()
            );
        }
    }
}
