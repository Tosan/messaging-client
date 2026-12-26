package com.tosan.client.messaging.starter.provider.handler;

import com.tosan.client.messaging.starter.exception.MessagingRuntimeException;
import com.tosan.client.messaging.starter.exception.business.AuthenticationException;
import com.tosan.client.messaging.starter.exception.business.LowCreditException;
import com.tosan.client.messaging.starter.provider.farazsms.model.FarazSmsErrorResponseDto;
import com.tosan.client.messaging.starter.provider.farazsms.model.FarazSmsSendResponseDto;
import com.tosan.client.messaging.starter.provider.farazsms.model.FarazSmsSendResultDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FarazSmsResponseHandlerUTest {

    private FarazSmsResponseHandler handler;

    @BeforeEach
    void setUp() {
        handler = new FarazSmsResponseHandler();
    }

    @Test
    void handleSendResponse_success_doesNotThrow() {
        FarazSmsSendResponseDto response = new FarazSmsSendResponseDto();
        response.setStatus("success");
        FarazSmsSendResultDto data = new FarazSmsSendResultDto();
        data.setId(1L);
        data.setStatus("in-queue");
        response.setData(data);

        assertThatCode(() -> handler.handleSendResponse(response)).doesNotThrowAnyException();
    }

    @Test
    void handleSendResponse_insufficientBalance_throwsLowCredit() {
        FarazSmsSendResponseDto response = new FarazSmsSendResponseDto();
        response.setStatus("success");
        FarazSmsSendResultDto data = new FarazSmsSendResultDto();
        data.setStatus("insufficient-balance");
        response.setData(data);

        assertThatThrownBy(() -> handler.handleSendResponse(response))
                .isInstanceOf(LowCreditException.class);
    }

    @Test
    void handleHttpError_unauthorized_throwsAuthentication() {
        FarazSmsErrorResponseDto error = new FarazSmsErrorResponseDto();
        error.setStatus("error");
        error.setMessage("Api-Key not valid");

        assertThatThrownBy(() -> handler.handleHttpError(HttpStatus.UNAUTHORIZED, error))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("Api-Key not valid");
    }

    @Test
    void handleSendResponse_errorStatusWithCreditMessage_throwsLowCredit() {
        FarazSmsSendResponseDto response = new FarazSmsSendResponseDto();
        response.setStatus("error");
        response.setMessage("account balance is insufficient");

        assertThatThrownBy(() -> handler.handleSendResponse(response))
                .isInstanceOf(LowCreditException.class);
    }

    @Test
    void handleSendResponse_null_throws() {
        assertThatThrownBy(() -> handler.handleSendResponse(null))
                .isInstanceOf(MessagingRuntimeException.class)
                .hasMessageContaining("null");
    }
}
