package com.richmond.communityconnect.service;

import com.richmond.communityconnect.exception.ModerationUnavailableException;

public interface TextModerationService {
    boolean isSafe(String title, String description)
            throws ModerationUnavailableException;
}
