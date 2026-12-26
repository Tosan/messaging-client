package com.tosan.client.messaging.starter.provider.farazsms.model;

import lombok.Data;

/**
 * @since 12/26/2026
 */
@Data
public class FarazSmsErrorResponseDto {
    private String status;
    private Object message;
    private Object data;
}
