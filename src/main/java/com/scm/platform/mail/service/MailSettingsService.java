package com.scm.platform.mail.service;

import com.scm.platform.mail.dto.req.MailSettingsRequest;
import com.scm.platform.mail.dto.res.MailSettingsResponse;

public interface MailSettingsService {

    MailSettingsResponse get();

    MailSettingsResponse update(MailSettingsRequest request);
}
