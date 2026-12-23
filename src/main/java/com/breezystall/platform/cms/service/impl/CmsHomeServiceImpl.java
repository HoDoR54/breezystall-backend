package com.breezystall.platform.cms.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.storage.FileStorageService;
import com.breezystall.common.infrastructure.storage.file.FileUploadContext;
import com.breezystall.common.infrastructure.storage.file.FileUploadService;
import com.breezystall.common.infrastructure.storage.file.UploadedFile;
import com.breezystall.common.shared.exception.BadRequestException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.cms.dto.res.CmsHomeResponse;
import com.breezystall.platform.cms.entity.CmsHome;
import com.breezystall.platform.cms.mapper.CmsMapper;
import com.breezystall.platform.cms.repository.CmsHomeRepository;
import com.breezystall.platform.cms.service.CmsHomeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CmsHomeServiceImpl implements CmsHomeService {

    private static final double DESKTOP_RATIO = 16.0 / 9.0;
    private static final double MOBILE_RATIO = 9.0 / 19.5;
    private static final double RATIO_TOLERANCE = 0.20;

    private static final String INVALID_IMAGE_TYPE = "INVALID_IMAGE_TYPE";
    private static final String INVALID_IMAGE = "INVALID_IMAGE";
    private static final String INVALID_ASPECT_RATIO = "INVALID_ASPECT_RATIO";
    private static final String HEADLINE_REQUIRED = "HEADLINE_REQUIRED";

    private final CmsHomeRepository homeRepository;
    private final CmsMapper cmsMapper;
    private final FileUploadService fileUploadService;
    private final FileStorageService fileStorageService;


    @Override
    @Transactional(readOnly = true)
    public CmsHomeResponse get() {

        return homeRepository.findFirstByOrderByCreatedAtAsc()
                .map(cmsMapper::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "CMS home content",
                        "home",
                        "CMS_HOME_NOT_FOUND"
                ));
    }


    @Override
    @Audit(
            action = "UPSERT",
            resource = "CMS_HOME",
            description = "Update landing page home content"
    )
    public CmsHomeResponse upsert(String headline, String headlineAccent, String subheadline,
                                  MultipartFile desktopImage, MultipartFile mobileImage,
                                  UUID userId) {

        if (!StringUtils.hasText(headline)) {
            throw new BadRequestException("Headline is required", HEADLINE_REQUIRED);
        }

        CmsHome home = homeRepository.findFirstByOrderByCreatedAtAsc()
                .orElseGet(CmsHome::new);

        String previousDesktopKey = home.getDesktopImageKey();
        String previousMobileKey = home.getMobileImageKey();

        home.setHeadline(headline.trim());
        home.setHeadlineAccent(blankToNull(headlineAccent));
        home.setSubheadline(blankToNull(subheadline));

        if (hasFile(desktopImage)) {
            home.setDesktopImageKey(uploadHeroImage(desktopImage, DESKTOP_RATIO, userId));
        }
        if (hasFile(mobileImage)) {
            home.setMobileImageKey(uploadHeroImage(mobileImage, MOBILE_RATIO, userId));
        }

        CmsHome saved = homeRepository.save(home);

        deleteIfReplaced(previousDesktopKey, saved.getDesktopImageKey());
        deleteIfReplaced(previousMobileKey, saved.getMobileImageKey());

        return cmsMapper.toResponse(saved);
    }


    private boolean hasFile(MultipartFile file) {
        return file != null && !file.isEmpty();
    }


    private void deleteIfReplaced(String previousKey, String currentKey) {
        if (StringUtils.hasText(previousKey) && !previousKey.equals(currentKey)) {
            try {
                fileStorageService.delete(previousKey);
            } catch (RuntimeException e) {
                log.warn("Failed to delete replaced CMS image {}", previousKey, e);
            }
        }
    }


    private String uploadHeroImage(MultipartFile file, double expectedRatio, UUID userId) {

        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw new BadRequestException(
                    "Only image files are allowed",
                    INVALID_IMAGE_TYPE
            );
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read uploaded image", e);
        }

        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IOException e) {
            throw new BadRequestException(
                    "Image could not be decoded",
                    INVALID_IMAGE
            );
        }
        if (image == null) {
            throw new BadRequestException(
                    "Unsupported or unreadable image",
                    INVALID_IMAGE
            );
        }

        double ratio = (double) image.getWidth() / image.getHeight();
        if (Math.abs(ratio - expectedRatio) / expectedRatio > RATIO_TOLERANCE) {
            throw new BadRequestException(
                    "Image aspect ratio must be approximately %.2f:1 (got %.2f)"
                            .formatted(expectedRatio, ratio),
                    INVALID_ASPECT_RATIO
            );
        }

        UploadedFile uploaded = fileUploadService.upload(
                file,
                FileUploadContext.platform(userId)
        );
        return uploaded.key();
    }


    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
