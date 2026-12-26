package com.tosan.client.messaging.starter.provider.farazsms.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Map;

/**
 * @since 12/26/2026
 */
@Data
public class FarazSmsPatternSendRequestDto {
    private String code;
    private Map<String, String> attributes;
    private String recipient;

    @JsonProperty("line_number")
    private String lineNumber;

    @JsonProperty("number_format")
    private String numberFormat;
}
