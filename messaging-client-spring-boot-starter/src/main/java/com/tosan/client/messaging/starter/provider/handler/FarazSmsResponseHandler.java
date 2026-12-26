package com.tosan.client.messaging.starter.provider.handler;

import com.tosan.client.messaging.starter.exception.MessagingException;
import com.tosan.client.messaging.starter.exception.MessagingRuntimeException;
import com.tosan.client.messaging.starter.exception.business.*;
import com.tosan.client.messaging.starter.provider.farazsms.model.FarazSmsBalanceResponseDto;
import com.tosan.client.messaging.starter.provider.farazsms.model.FarazSmsErrorResponseDto;
import com.tosan.client.messaging.starter.provider.farazsms.model.FarazSmsPeerToPeerResponseDto;
import com.tosan.client.messaging.starter.provider.farazsms.model.FarazSmsSendResponseDto;
import com.tosan.client.messaging.starter.provider.farazsms.model.FarazSmsSendResultDto;
import org.springframework.http.HttpStatusCode;
import org.springframework.util.StringUtils;

/**
 * @since 12/26/2026
 */
public class FarazSmsResponseHandler {

    public void handleSendResponse(FarazSmsSendResponseDto response) throws MessagingException {
        if (response == null) {
            throw new MessagingRuntimeException("Faraz SMS response is null", "0");
        }
        handleStatus(response.getStatus(), stringify(response.getMessage()), null);
        FarazSmsSendResultDto data = response.getData();
        if (data != null && "insufficient-balance".equalsIgnoreCase(data.getStatus())) {
            throw new LowCreditException("Faraz SMS account balance is insufficient", "insufficient-balance");
        }
    }

    public void handlePeerToPeerResponse(FarazSmsPeerToPeerResponseDto response) throws MessagingException {
        if (response == null) {
            throw new MessagingRuntimeException("Faraz SMS response is null", "0");
        }
        handleStatus(response.getStatus(), stringify(response.getMessage()), null);
    }

    public void handleBalanceResponse(FarazSmsBalanceResponseDto response) {
        if (response == null) {
            throw new MessagingRuntimeException("Faraz SMS balance response is null", "0");
        }
        handleRuntimeStatus(response.getStatus(), stringify(response.getMessage()), null);
    }

    public void handleHttpError(HttpStatusCode statusCode, FarazSmsErrorResponseDto errorResponse) {
        String message = errorResponse == null ? null : stringify(errorResponse.getMessage());
        String status = errorResponse == null ? null : errorResponse.getStatus();
        if (statusCode != null && statusCode.value() == 401) {
            throw new AuthenticationException(defaultMessage(message, "Faraz SMS authentication failed"), "401");
        }
        if (statusCode != null && statusCode.value() == 403) {
            throw new AuthenticationException(defaultMessage(message, "Faraz SMS access denied"), "403");
        }
        handleRuntimeStatus(status == null ? "error" : status, message, statusCode);
        throw new MessagingRuntimeException(defaultMessage(message, "Faraz SMS request failed"),
                statusCode == null ? "0" : String.valueOf(statusCode.value()));
    }

    private void handleStatus(String status, String message, HttpStatusCode statusCode) throws MessagingException {
        if ("success".equalsIgnoreCase(status)) {
            return;
        }
        mapBusinessError(message, statusCode);
    }

    private void handleRuntimeStatus(String status, String message, HttpStatusCode statusCode) {
        if ("success".equalsIgnoreCase(status)) {
            return;
        }
        try {
            mapBusinessError(message, statusCode);
        } catch (MessagingException e) {
            throw new MessagingRuntimeException(e.getMessage(), e.getErrorCode());
        }
    }

    private void mapBusinessError(String message, HttpStatusCode statusCode) throws MessagingException {
        String normalized = message == null ? "" : message.toLowerCase();
        String code = statusCode == null ? "error" : String.valueOf(statusCode.value());
        if (containsAny(normalized, "auth", "api-key", "unauthorized", "token")) {
            throw new AuthenticationException(defaultMessage(message, "Faraz SMS authentication failed"), code);
        }
        if (containsAny(normalized, "credit", "balance", "موجودی", "اعتبار")) {
            throw new LowCreditException(defaultMessage(message, "Faraz SMS account balance is insufficient"), code);
        }
        if (containsAny(normalized, "line", "originator", "sender", "خط")) {
            throw new InvalidOriginatorException(defaultMessage(message, "Faraz SMS line number is invalid"), code);
        }
        if (containsAny(normalized, "recipient", "destination", "mobile", "phone", "گیرنده")) {
            throw new InvalidDestinationException(defaultMessage(message, "Faraz SMS recipient is invalid"), code);
        }
        if (containsAny(normalized, "ip")) {
            throw new InvalidIpException(defaultMessage(message, "Faraz SMS IP is not allowed"), code);
        }
        if (statusCode != null && statusCode.value() == 422) {
            throw new MalformedRequestException(defaultMessage(message, "Faraz SMS request is invalid"), code);
        }
        if (StringUtils.hasText(message)) {
            throw new MalformedRequestException(message, code);
        }
        throw new MessagingServiceException(defaultMessage(message, "Faraz SMS request failed"), code);
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String stringify(Object message) {
        if (message == null) {
            return null;
        }
        return message.toString();
    }

    private String defaultMessage(String message, String fallback) {
        return StringUtils.hasText(message) ? message : fallback;
    }
}
