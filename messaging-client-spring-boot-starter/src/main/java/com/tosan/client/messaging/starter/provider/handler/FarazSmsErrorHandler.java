package com.tosan.client.messaging.starter.provider.handler;

import com.tosan.client.http.restclient.starter.impl.interceptor.AbstractErrorHandler;
import com.tosan.client.messaging.starter.exception.MessagingRuntimeException;
import com.tosan.client.messaging.starter.exception.UndeclaredMessagingException;
import com.tosan.client.messaging.starter.provider.farazsms.model.FarazSmsErrorResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.client.HttpStatusCodeException;

/**
 * @since 12/26/2026
 */
@RequiredArgsConstructor
public class FarazSmsErrorHandler extends AbstractErrorHandler {

    private final FarazSmsResponseHandler farazSmsResponseHandler;

    @Override
    public void mappingException(Exception exception) {
        if (exception instanceof HttpStatusCodeException httpStatusCodeException) {
            FarazSmsErrorResponseDto errorResponse = null;
            try {
                errorResponse = httpStatusCodeException.getResponseBodyAs(FarazSmsErrorResponseDto.class);
            } catch (Exception ignored) {
                // Fall through to status-based mapping when the body is not JSON.
            }
            try {
                farazSmsResponseHandler.handleHttpError(httpStatusCodeException.getStatusCode(), errorResponse);
            } catch (Exception e) {
                throw new UndeclaredMessagingException(e.getMessage(), e);
            }
        }
        throw new MessagingRuntimeException(exception.getMessage(), exception);
    }
}
