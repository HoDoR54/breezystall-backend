package com.breezystall.platform.cms.controller;

import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.cms.dto.res.CmsFaqResponse;
import com.breezystall.platform.cms.dto.res.CmsFeatureResponse;
import com.breezystall.platform.cms.dto.res.CmsHomeResponse;
import com.breezystall.platform.cms.dto.res.CmsStepResponse;
import com.breezystall.platform.cms.dto.res.PublicPlanResponse;
import com.breezystall.platform.cms.service.PublicCmsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPath.API_V1 + "/public")
@RequiredArgsConstructor
@Tag(
        name = "Public CMS",
        description = "Unauthenticated landing page content"
)
public class PublicCmsController {

    private final PublicCmsService publicCmsService;


    @Operation(summary = "get home content", description = "returns the hero copy and screenshot URLs.")
    @GetMapping("/home")
    public CmsHomeResponse getHome() {
        return publicCmsService.getHome();
    }


    @Operation(summary = "list features", description = "returns feature cards ordered by sort order.")
    @GetMapping("/features")
    public List<CmsFeatureResponse> listFeatures() {
        return publicCmsService.listFeatures();
    }


    @Operation(summary = "list how-it-works steps")
    @GetMapping("/how-it-works")
    public List<CmsStepResponse> listSteps() {
        return publicCmsService.listSteps();
    }


    @Operation(summary = "list plans", description = "returns active plans with their visible website bullets.")
    @GetMapping("/plans")
    public List<PublicPlanResponse> listPlans() {
        return publicCmsService.listPlans();
    }


    @Operation(summary = "list FAQs")
    @GetMapping("/faqs")
    public List<CmsFaqResponse> listFaqs() {
        return publicCmsService.listFaqs();
    }
}
