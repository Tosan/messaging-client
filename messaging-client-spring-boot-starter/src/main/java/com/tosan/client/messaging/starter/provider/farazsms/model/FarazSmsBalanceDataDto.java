package com.tosan.client.messaging.starter.provider.farazsms.model;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * @since 12/26/2026
 */
@Data
public class FarazSmsBalanceDataDto {
    private Long balanceAmount;
    private Long balanceCount;
    private List<Map<String, Object>> details;
}
