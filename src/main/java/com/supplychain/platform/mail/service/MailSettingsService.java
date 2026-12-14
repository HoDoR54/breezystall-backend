package com.supplychain.platform.mail.service;

import com.supplychain.platform.mail.dto.req.MailSettingsRequest;
import com.supplychain.platform.mail.dto.res.MailSettingsResponse;

public interface MailSettingsService {

    MailSettingsResponse get();

    MailSettingsResponse update(MailSettingsRequest request);
}
