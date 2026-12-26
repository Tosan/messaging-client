package com.tosan.client.messaging.starter.provider.farazsms.model;

import lombok.Data;

import java.util.List;

/**
 * @since 12/26/2026
 */
@Data
public class FarazSmsPeerDto {
    private String text;
    private List<String> recipients;
}
