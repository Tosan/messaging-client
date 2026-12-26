package com.tosan.client.messaging.starter.provider.farazsms.model;

import lombok.Data;
import tools.jackson.databind.JsonNode;

/**
 * @since 12/26/2026
 */
@Data
public class FarazSmsPeerToPeerResponseDto {
    private String status;
    private String message;
    private JsonNode data;
}
