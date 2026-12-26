package com.tosan.client.messaging.starter.service.impl;

import com.tosan.client.messaging.starter.exception.MessagingException;
import com.tosan.client.messaging.starter.exception.MessagingRuntimeException;
import com.tosan.client.messaging.starter.exception.business.InvalidMediaTypeException;
import com.tosan.client.messaging.starter.exception.business.InvalidOtpTypeException;
import com.tosan.client.messaging.starter.model.*;
import com.tosan.client.messaging.starter.model.enumeration.OtpMediaType;
import com.tosan.client.messaging.starter.model.enumeration.OtpType;
import com.tosan.client.messaging.starter.provider.farazsms.enumeration.FarazSmsUrl;
import com.tosan.client.messaging.starter.provider.farazsms.invoker.FarazSmsInvoker;
import com.tosan.client.messaging.starter.provider.farazsms.model.*;
import com.tosan.client.messaging.starter.provider.handler.FarazSmsResponseHandler;
import com.tosan.client.messaging.starter.service.MessagingService;
import com.tosan.client.messaging.starter.service.assembler.FarazSmsAssembler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static com.tosan.client.messaging.starter.model.enumeration.OtpType.SIMPLE;
import static com.tosan.client.messaging.starter.model.enumeration.OtpType.TEMPLATE;

/**
 * Faraz SMS provider using the official REST API at {@code https://api.farazsms.com}.
 *
 * @since 12/26/2026
 */
@RequiredArgsConstructor
@Slf4j
public class FarazSmsMessagingService implements MessagingService {
    private final FarazSmsInvoker farazSmsInvoker;
    private final FarazSmsAssembler farazSmsAssembler;
    private final FarazSmsResponseHandler farazSmsResponseHandler;

    @Override
    public SendOneToManyResponse sendOneToManyMessage(SendOneToManyRequest request) throws MessagingException {
        FarazSmsSimpleSendRequestDto sendRequestDto =
                farazSmsAssembler.toSimpleSendRequest(request, farazSmsInvoker.getOriginator());
        FarazSmsSendResponseDto responseDto = postSimple(sendRequestDto);
        return farazSmsAssembler.toSendOneToManyResponse(responseDto, request.getDestinations(), request.getContent());
    }

    @Override
    public SendManyToManyResponse sendManyToManyMessage(SendManyToManyRequest request) throws MessagingException {
        FarazSmsPeerToPeerSendRequestDto sendRequestDto =
                farazSmsAssembler.toPeerToPeerSendRequest(request, farazSmsInvoker.getOriginator());
        FarazSmsPeerToPeerResponseDto responseDto = farazSmsInvoker.getClient()
                .post()
                .uri(farazSmsInvoker.generateUrl(FarazSmsUrl.PEER_TO_PEER_SMS.getUrl()))
                .headers(this::applyFarazSmsHeaders)
                .body(sendRequestDto)
                .retrieve()
                .body(FarazSmsPeerToPeerResponseDto.class);
        farazSmsResponseHandler.handlePeerToPeerResponse(responseDto);
        return farazSmsAssembler.toSendManyToManyResponse(responseDto, request);
    }

    @Override
    public SendOneToOneResponse sendOneToOneMessage(SendOneToOneRequest request) throws MessagingException {
        FarazSmsSimpleSendRequestDto sendRequestDto =
                farazSmsAssembler.toSimpleSendRequest(request, farazSmsInvoker.getOriginator());
        FarazSmsSendResponseDto responseDto = postSimple(sendRequestDto);
        return farazSmsAssembler.toSendOneToOneResponse(responseDto, request.getDestination(), request.getContent());
    }

    @Override
    public SendOtpResponse sendOtpMessage(SendOtpRequest request) throws MessagingException {
        if (request.getType() != null && request.getType() == OtpMediaType.CALL) {
            throw new InvalidMediaTypeException("Unsupported media type: " + OtpMediaType.CALL);
        }
        OtpType otpType = request.getOtpType();
        if (TEMPLATE.equals(otpType)) {
            FarazSmsPatternSendRequestDto sendRequestDto =
                    farazSmsAssembler.toPatternSendRequest(request, farazSmsInvoker.getOriginator());
            FarazSmsSendResponseDto responseDto = farazSmsInvoker.getClient()
                    .post()
                    .uri(farazSmsInvoker.generateUrl(FarazSmsUrl.PATTERN_SMS.getUrl()))
                    .headers(this::applyFarazSmsHeaders)
                    .body(sendRequestDto)
                    .retrieve()
                    .body(FarazSmsSendResponseDto.class);
            farazSmsResponseHandler.handleSendResponse(responseDto);
            String content = request.getTemplateOtpDetailInfo() == null ? null
                    : request.getTemplateOtpDetailInfo().getTemplateId();
            return farazSmsAssembler.toSendOtpResponse(responseDto, request.getDestination(), content);
        } else if (SIMPLE.equals(otpType)) {
            FarazSmsSimpleSendRequestDto sendRequestDto =
                    farazSmsAssembler.toSimpleSendRequest(request, farazSmsInvoker.getOriginator());
            FarazSmsSendResponseDto responseDto = postSimple(sendRequestDto);
            String content = request.getSimpleOtpDetailInfo() == null ? null
                    : request.getSimpleOtpDetailInfo().getOtpMessageContent();
            return farazSmsAssembler.toSendOtpResponse(responseDto, request.getDestination(), content);
        }
        throw new InvalidOtpTypeException("Unsupported OTP type: " + request.getOtpType());
    }

    @Override
    public AccountInfoResponse getAccountInfo() {
        FarazSmsBalanceResponseDto responseDto = farazSmsInvoker.getClient()
                .get()
                .uri(farazSmsInvoker.generateUrl(FarazSmsUrl.ACCOUNT_BALANCE.getUrl()))
                .headers(this::applyFarazSmsHeaders)
                .retrieve()
                .body(FarazSmsBalanceResponseDto.class);
        farazSmsResponseHandler.handleBalanceResponse(responseDto);
        AccountInfoResponse accountInfoResponse = farazSmsAssembler.toAccountInfoResponse(responseDto);
        if (accountInfoResponse == null) {
            throw new MessagingRuntimeException("Unable to retrieve Faraz SMS account balance.");
        }
        return accountInfoResponse;
    }

    private FarazSmsSendResponseDto postSimple(FarazSmsSimpleSendRequestDto sendRequestDto) throws MessagingException {
        FarazSmsSendResponseDto responseDto = farazSmsInvoker.getClient()
                .post()
                .uri(farazSmsInvoker.generateUrl(FarazSmsUrl.SIMPLE_SMS.getUrl()))
                .headers(this::applyFarazSmsHeaders)
                .body(sendRequestDto)
                .retrieve()
                .body(FarazSmsSendResponseDto.class);
        farazSmsResponseHandler.handleSendResponse(responseDto);
        return responseDto;
    }

    private void applyFarazSmsHeaders(HttpHeaders headers) {
        headers.set(FarazSmsInvoker.API_KEY_HEADER, farazSmsInvoker.getApiKey());
        headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        headers.set(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
    }
}
