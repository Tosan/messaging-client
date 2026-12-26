package com.tosan.client.messaging.starter.provider.farazsms.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * @since 12/26/2026
 */
@Data
public class FarazSmsSimpleSendRequestDto {
    private String text;
    private List<String> recipients;

    @JsonProperty("line_number")
    private String lineNumber;

    @JsonProperty("number_format")
    private String numberFormat;
}
