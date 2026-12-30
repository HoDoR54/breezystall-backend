package com.breezystall.platform.demo.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.mail.EmailService;
import com.breezystall.common.infrastructure.mail.EmailTemplateRenderer;
import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.common.shared.util.PageMapper;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.demo.dto.req.SubmitDemoRequest;
import com.breezystall.platform.demo.dto.res.DemoRequestApprovalResponse;
import com.breezystall.platform.demo.dto.res.DemoRequestResponse;
import com.breezystall.platform.demo.entity.DemoRequest;
import com.breezystall.platform.demo.enums.DemoRequestStatus;
import com.breezystall.platform.demo.mapper.DemoRequestMapper;
import com.breezystall.platform.demo.repository.DemoRequestRepository;
import com.breezystall.platform.demo.service.DemoRequestService;
import com.breezystall.platform.tenant.dto.req.TenantSignupRequest;
import com.breezystall.platform.tenant.service.TenantSignupProvisioner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class DemoRequestServiceImpl implements DemoRequestService {

    private static final int TEMPORARY_PASSWORD_BYTES = 18;

    private final DemoRequestRepository demoRequestRepository;
    private final DemoRequestMapper demoRequestMapper;
    private final TenantSignupProvisioner tenantSignupProvisioner;
    private final EmailService emailService;
    private final EmailTemplateRenderer emailTemplateRenderer;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Public web-app URL used to build the sign-in link in the credentials
     * email. Empty in dev — the email then points at the sign-in page
     * without a URL.
     */
    @Value("${APP_FRONTEND_URL:}")
    private String frontendUrl;


    @Override
    public DemoRequestResponse submit(SubmitDemoRequest request) {

        DemoRequest demoRequest = DemoRequest.builder()
                .name(request.getName().trim())
                .shopName(request.getShopName().trim())
                .phone(request.getPhone().trim())
                .email(request.getEmail().trim())
                .message(request.getMessage() == null
                        ? null
                        : request.getMessage().trim())
                .status(DemoRequestStatus.PENDING)
                .build();

        return demoRequestMapper.toResponse(
                demoRequestRepository.save(demoRequest)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<DemoRequestResponse> getAll(
            PageRequestDto request
    ) {

        Sort sort = Sort.by(
                request.getDirection(),
                request.getSortBy()
        );

        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                sort
        );

        return PageMapper.from(
                demoRequestRepository.findAll(pageable)
                        .map(demoRequestMapper::toResponse)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public long pendingCount() {

        return demoRequestRepository.countByStatus(DemoRequestStatus.PENDING);
    }


    @Override
    @Audit(
            action = "APPROVE",
            resource = "DEMO_REQUEST",
            description = "Approve a demo request and provision the tenant",
            entityId = "#id"
    )
    public DemoRequestApprovalResponse approve(UUID id) {

        DemoRequest demoRequest = findPending(id);

        String temporaryPassword = generateTemporaryPassword();

        TenantSignupRequest signup = new TenantSignupRequest();
        signup.setName(demoRequest.getName());
        signup.setShopName(demoRequest.getShopName());
        signup.setEmail(demoRequest.getEmail());
        signup.setPassword(temporaryPassword);
        signup.setPhone(demoRequest.getPhone());

        // Joins this transaction for the master-database work; the tenant
        // database write inside runs REQUIRES_NEW via the root user writer.
        // The password is admin-generated, so the owner must replace it on
        // first login.
        String slug = tenantSignupProvisioner.provision(signup, true);

        demoRequest.setStatus(DemoRequestStatus.APPROVED);
        demoRequest.setTenantSlug(slug);
        demoRequest.setReviewedAt(Instant.now());

        DemoRequest saved = demoRequestRepository.save(demoRequest);

        sendCredentialsEmail(saved, slug, temporaryPassword);

        return new DemoRequestApprovalResponse(
                demoRequestMapper.toResponse(saved),
                slug,
                temporaryPassword
        );
    }


    @Override
    @Audit(
            action = "REJECT",
            resource = "DEMO_REQUEST",
            description = "Reject a demo request",
            entityId = "#id"
    )
    public DemoRequestResponse reject(UUID id) {

        DemoRequest demoRequest = findPending(id);

        demoRequest.setStatus(DemoRequestStatus.REJECTED);
        demoRequest.setReviewedAt(Instant.now());

        DemoRequest saved = demoRequestRepository.save(demoRequest);

        sendRejectionEmail(saved);

        return demoRequestMapper.toResponse(saved);
    }


    private DemoRequest findPending(UUID id) {

        DemoRequest demoRequest = demoRequestRepository.findById(id)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "Demo request",
                                id,
                                "DEMO_REQUEST_NOT_FOUND"
                        )
                );

        if (demoRequest.getStatus() != DemoRequestStatus.PENDING) {
            throw new BusinessException(
                    "Demo request has already been reviewed",
                    "DEMO_REQUEST_NOT_PENDING"
            );
        }

        return demoRequest;
    }


    /**
     * Emails the approved requester their workspace sign-in credentials.
     * Mail failure must not fail the approval — the credentials are still in
     * the response and the logs — so every error is logged and swallowed.
     */
    private void sendCredentialsEmail(
            DemoRequest demoRequest,
            String slug,
            String temporaryPassword
    ) {

        try {
            String loginUrl = frontendUrl == null || frontendUrl.isBlank()
                    ? ""
                    : frontendUrl + "/login";
            String signInCta = loginUrl.isBlank()
                    ? "the BreezyStall sign-in page"
                    : "<a href=\"" + loginUrl + "\" style=\"display:block;"
                            + "background-color:#7e4d3a;color:#ffffff;"
                            + "font-size:14px;font-weight:500;line-height:20px;"
                            + "padding:10px 16px;border-radius:8px;"
                            + "text-align:center;text-decoration:none;"
                            + "font-family:Arial,Helvetica,sans-serif;\">"
                            + "Sign in to BreezyStall</a>";

            Map<String, String> variables = Map.of(
                    "shopName", demoRequest.getShopName(),
                    "workspaceSlug", slug,
                    "email", demoRequest.getEmail(),
                    "password", temporaryPassword,
                    "signInCta", signInCta
            );

            String htmlBody = emailTemplateRenderer.render(
                    "tenant-root-credentials",
                    variables
            );
            String textBody = "Hi " + demoRequest.getName()
                    + ", your BreezyStall workspace \""
                    + demoRequest.getShopName() + "\" has been set up.\n\n"
                    + "Sign in at "
                    + (loginUrl.isBlank()
                            ? "the BreezyStall sign-in page"
                            : loginUrl)
                    + " using the credentials below.\n\n"
                    + "Workspace: " + slug + "\n"
                    + "Email: " + demoRequest.getEmail() + "\n"
                    + "Temporary password: " + temporaryPassword + "\n\n"
                    + "This is a temporary password — please change it after "
                    + "your first sign-in.\n"
                    + "Keep this email safe — it contains your sign-in credentials.\n";

            emailService.sendHtmlEmail(
                    demoRequest.getEmail(),
                    "Your BreezyStall workspace is ready",
                    htmlBody,
                    textBody,
                    Map.of(
                            "logo",
                            new ClassPathResource("mail/images/logo-dark.png")
                    )
            );
        } catch (Exception e) {
            log.warn(
                    "Failed to send demo approval credentials email to={}",
                    demoRequest.getEmail(),
                    e
            );
        }
    }


    private void sendRejectionEmail(DemoRequest demoRequest) {

        try {
            String textBody = "Hi " + demoRequest.getName() + ",\n\n"
                    + "Thank you for your interest in BreezyStall. After "
                    + "reviewing your demo request for \""
                    + demoRequest.getShopName()
                    + "\", we're unable to set up a workspace for you at "
                    + "this time.\n\n"
                    + "If your situation changes, you're welcome to try "
                    + "again or reach out to us directly.\n\n"
                    + "— The BreezyStall team\n";

            emailService.sendEmail(
                    demoRequest.getEmail(),
                    "Your BreezyStall demo request",
                    textBody
            );
        } catch (Exception e) {
            log.warn(
                    "Failed to send demo rejection email to={}",
                    demoRequest.getEmail(),
                    e
            );
        }
    }


    private String generateTemporaryPassword() {

        byte[] bytes = new byte[TEMPORARY_PASSWORD_BYTES];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}
