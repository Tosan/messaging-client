package com.tosan.client.messaging.starter.provider.farazsms.model;

import lombok.Data;

/**
 * @since 12/26/2026
 */
@Data
public class FarazSmsSendResponseDto {
    private String status;
    private String message;
    private FarazSmsSendResultDto data;
}
