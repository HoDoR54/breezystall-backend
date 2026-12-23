package com.breezystall.platform.cms.dto.res;

import java.util.List;

public record PublicPlanResponse(
        String slug,
        String name,
        String description,
        boolean isRecommended,
        List<String> features
) {
}
