package com.breezystall.platform.cms.service.impl;

import com.breezystall.common.infrastructure.storage.FileStorageService;
import com.breezystall.common.infrastructure.storage.file.FileUploadService;
import com.breezystall.common.infrastructure.storage.file.ResolvedFileUrl;
import com.breezystall.common.infrastructure.storage.file.UploadedFile;
import com.breezystall.common.shared.exception.BadRequestException;
import com.breezystall.platform.cms.dto.res.CmsHomeResponse;
import com.breezystall.platform.cms.entity.CmsHome;
import com.breezystall.platform.cms.mapper.CmsMapper;
import com.breezystall.platform.cms.repository.CmsHomeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CmsHomeServiceImplTest {

    @Mock
    private CmsHomeRepository homeRepository;

    @Mock
    private CmsMapper cmsMapper;

    @Mock
    private FileUploadService fileUploadService;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private CmsHomeServiceImpl service;

    private CmsHome home;

    @BeforeEach
    void setUp() {

        home = CmsHome.builder()
                .headline("Old headline")
                .build();
        home.setId(UUID.randomUUID());

        lenient().when(homeRepository.findFirstByOrderByCreatedAtAsc())
                .thenReturn(Optional.of(home));
        lenient().when(homeRepository.save(any(CmsHome.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(cmsMapper.toResponse(any(CmsHome.class))).thenAnswer(inv -> {
            CmsHome h = inv.getArgument(0);
            return new CmsHomeResponse(
                    h.getId(), h.getHeadline(), h.getHeadlineAccent(), h.getSubheadline(),
                    h.getDesktopImageKey(), h.getMobileImageKey(),
                    h.getCreatedAt(), h.getUpdatedAt()
            );
        });
    }


    @Test
    void upsert_textOnly_keepsExistingImages() {

        home.setDesktopImageKey("platform/files/old-desktop.png");

        CmsHomeResponse response = service.upsert(
                "New headline", null, "New sub", null, null, UUID.randomUUID());

        assertThat(response.headline()).isEqualTo("New headline");
        assertThat(response.desktopImageKey()).isEqualTo("platform/files/old-desktop.png");
        verify(fileUploadService, never()).upload(any(), any());
        verify(fileStorageService, never()).delete(any());
    }


    @Test
    void upsert_replacesImage_deletesOldKey() {

        home.setDesktopImageKey("platform/files/old.png");

        MockMultipartFile image = png("desktop.png", 1600, 900);
        when(fileUploadService.upload(any(), any()))
                .thenReturn(new UploadedFile(
                        "platform/files/new.png",
                        new ResolvedFileUrl("https://files.example/new.png", null),
                        "image/png",
                        image.getSize()
                ));

        CmsHomeResponse response = service.upsert(
                "Headline", null, null, image, null, UUID.randomUUID());

        assertThat(response.desktopImageKey()).isEqualTo("platform/files/new.png");
        verify(fileStorageService).delete("platform/files/old.png");
    }


    @Test
    void upsert_wrongAspectRatio_rejected() {

        MockMultipartFile square = png("square.png", 1000, 1000);

        assertThatThrownBy(() -> service.upsert(
                "Headline", null, null, square, null, UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class)
                .extracting(e -> ((BadRequestException) e).getErrorCode())
                .isEqualTo("INVALID_ASPECT_RATIO");

        verify(fileUploadService, never()).upload(any(), any());
    }


    @Test
    void upsert_mobileImage_wrongRatio_rejected() {

        MockMultipartFile landscape = png("landscape.png", 1600, 900);

        assertThatThrownBy(() -> service.upsert(
                "Headline", null, null, null, landscape, UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class)
                .extracting(e -> ((BadRequestException) e).getErrorCode())
                .isEqualTo("INVALID_ASPECT_RATIO");
    }


    @Test
    void upsert_blankHeadline_rejected() {

        assertThatThrownBy(() -> service.upsert(
                "  ", null, null, null, null, UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class)
                .extracting(e -> ((BadRequestException) e).getErrorCode())
                .isEqualTo("HEADLINE_REQUIRED");
    }


    private MockMultipartFile png(String name, int width, int height) {

        try {
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return new MockMultipartFile("file", name, "image/png", out.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
