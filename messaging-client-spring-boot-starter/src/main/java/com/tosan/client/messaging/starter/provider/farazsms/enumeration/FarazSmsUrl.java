package com.tosan.client.messaging.starter.provider.farazsms.enumeration;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Official Faraz SMS REST paths relative to {@code https://api.farazsms.com}.
 *
 * @since 12/26/2026
 */
@RequiredArgsConstructor
@Getter
public enum FarazSmsUrl {
    SIMPLE_SMS("/ws/v1/sms/simple"),
    PATTERN_SMS("/ws/v1/sms/pattern"),
    PEER_TO_PEER_SMS("/ws/v1/sms/peer-to-peer"),
    ACCOUNT_BALANCE("/ws/v1/account/balance");

    private final String url;
}
