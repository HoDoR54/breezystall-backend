package com.breezystall.platform.cms.service;

import com.breezystall.platform.cms.dto.res.CmsHomeResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface CmsHomeService {

    CmsHomeResponse get();

    CmsHomeResponse upsert(String headline, String headlineAccent, String subheadline,
                           MultipartFile desktopImage, MultipartFile mobileImage, UUID userId);
}
