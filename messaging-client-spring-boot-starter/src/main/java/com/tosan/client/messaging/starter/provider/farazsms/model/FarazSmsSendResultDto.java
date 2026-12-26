package com.tosan.client.messaging.starter.provider.farazsms.model;

import lombok.Data;

/**
 * @since 12/26/2026
 */
@Data
public class FarazSmsSendResultDto {
    private Long id;
    private String type;
    private String status;
    private Object metadata;
    private String schedule;
}
