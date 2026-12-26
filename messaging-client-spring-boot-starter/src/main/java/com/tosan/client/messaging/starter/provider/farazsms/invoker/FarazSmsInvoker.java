package com.tosan.client.messaging.starter.provider.farazsms.invoker;

import com.tosan.client.http.restclient.starter.impl.ClientService;
import com.tosan.client.http.restclient.starter.impl.ExternalServiceInvoker;
import com.tosan.client.messaging.starter.config.MessagingClientConfig;
import lombok.Getter;
import org.springframework.util.StringUtils;

/**
 * @since 12/26/2026
 */
public class FarazSmsInvoker extends ExternalServiceInvoker {
    public static final String DEFAULT_BASE_URL = "https://api.farazsms.com";
    public static final String API_KEY_HEADER = "Api-Key";

    @Getter
    private final MessagingClientConfig messagingClientConfig;

    public FarazSmsInvoker(ClientService clientService, MessagingClientConfig httpClientProperties) {
        super(clientService, httpClientProperties);
        this.messagingClientConfig = httpClientProperties;
    }

    @Override
    public String generateUrl(String path) {
        String baseUrl = messagingClientConfig.getBaseServiceUrl();
        if (!StringUtils.hasText(baseUrl)) {
            baseUrl = DEFAULT_BASE_URL;
        }
        if (path == null || path.isBlank()) {
            return baseUrl;
        }
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        return normalizedBase + normalizedPath;
    }

    public String getApiKey() {
        if (messagingClientConfig.getFarazSms() == null) {
            return null;
        }
        return messagingClientConfig.getFarazSms().getApiKey();
    }

    public String getOriginator() {
        if (messagingClientConfig.getFarazSms() == null) {
            return null;
        }
        return messagingClientConfig.getFarazSms().getOriginator();
    }
}
