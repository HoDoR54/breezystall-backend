package com.breezystall.platform.demo.controller;

import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.demo.dto.req.SubmitDemoRequest;
import com.breezystall.platform.demo.dto.res.DemoRequestResponse;
import com.breezystall.platform.demo.service.DemoRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPath.API_V1 + "/public/demo-requests")
@RequiredArgsConstructor
@Tag(name = "Public Demo Requests", description = "Demo request submissions from the landing page")
public class PublicDemoRequestController {

    private final DemoRequestService demoRequestService;


    @Operation(
            summary = "request a demo",
            description = "submits a demo request for platform admin review."
    )
    @PostMapping
    public DemoRequestResponse submit(
            @Valid @RequestBody SubmitDemoRequest request
    ) {

        return demoRequestService.submit(request);
    }
}
