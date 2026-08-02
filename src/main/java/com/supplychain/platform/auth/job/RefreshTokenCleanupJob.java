package com.supplychain.platform.auth.job;

import com.supplychain.platform.auth.service.PlatformRefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshTokenCleanupJob {

    private final PlatformRefreshTokenService refreshTokenService;

    @Scheduled(cron = "0 0 3 * * *")
    public void cleanup() {

        refreshTokenService.cleanup();
    }
}