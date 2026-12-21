package com.breezystall.platform.mail.service;

import com.breezystall.platform.mail.dto.req.MailSettingsRequest;
import com.breezystall.platform.mail.dto.res.MailSettingsResponse;

public interface MailSettingsService {

    MailSettingsResponse get();

    MailSettingsResponse update(MailSettingsRequest request);
}
