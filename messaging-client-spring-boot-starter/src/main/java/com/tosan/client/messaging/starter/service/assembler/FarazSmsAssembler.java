package com.tosan.client.messaging.starter.service.assembler;

import com.tosan.client.messaging.starter.model.*;
import com.tosan.client.messaging.starter.provider.farazsms.model.*;
import lombok.AllArgsConstructor;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @since 12/26/2026
 */
@AllArgsConstructor
public class FarazSmsAssembler {
    public static final String NUMBER_FORMAT_ENGLISH = "english";
    private static final long TOMAN_TO_RIAL = 10L;

    public FarazSmsSimpleSendRequestDto toSimpleSendRequest(SendOneToOneRequest request, String lineNumber) {
        if (request == null) {
            return null;
        }
        FarazSmsSimpleSendRequestDto dto = new FarazSmsSimpleSendRequestDto();
        dto.setText(request.getContent());
        dto.setRecipients(List.of(normalizeRecipient(request.getDestination())));
        dto.setLineNumber(lineNumber);
        dto.setNumberFormat(NUMBER_FORMAT_ENGLISH);
        return dto;
    }

    public FarazSmsSimpleSendRequestDto toSimpleSendRequest(SendOneToManyRequest request, String lineNumber) {
        if (request == null) {
            return null;
        }
        FarazSmsSimpleSendRequestDto dto = new FarazSmsSimpleSendRequestDto();
        dto.setText(request.getContent());
        dto.setRecipients(normalizeRecipients(request.getDestinations()));
        dto.setLineNumber(lineNumber);
        dto.setNumberFormat(NUMBER_FORMAT_ENGLISH);
        return dto;
    }

    public FarazSmsSimpleSendRequestDto toSimpleSendRequest(SendOtpRequest request, String lineNumber) {
        if (request == null) {
            return null;
        }
        FarazSmsSimpleSendRequestDto dto = new FarazSmsSimpleSendRequestDto();
        SimpleOtpDetailInfo simpleOtpDetailInfo = request.getSimpleOtpDetailInfo();
        if (simpleOtpDetailInfo != null) {
            dto.setText(simpleOtpDetailInfo.getOtpMessageContent());
        }
        dto.setRecipients(List.of(normalizeRecipient(request.getDestination())));
        dto.setLineNumber(lineNumber);
        dto.setNumberFormat(NUMBER_FORMAT_ENGLISH);
        return dto;
    }

    public FarazSmsPatternSendRequestDto toPatternSendRequest(SendOtpRequest request, String lineNumber) {
        if (request == null) {
            return null;
        }
        FarazSmsPatternSendRequestDto dto = new FarazSmsPatternSendRequestDto();
        TemplateOtpDetailInfo templateOtpDetailInfo = request.getTemplateOtpDetailInfo();
        if (templateOtpDetailInfo != null) {
            dto.setCode(templateOtpDetailInfo.getTemplateId());
            dto.setAttributes(toPatternAttributes(templateOtpDetailInfo));
        }
        dto.setRecipient(normalizeRecipient(request.getDestination()));
        dto.setLineNumber(lineNumber);
        dto.setNumberFormat(NUMBER_FORMAT_ENGLISH);
        return dto;
    }

    public FarazSmsPeerToPeerSendRequestDto toPeerToPeerSendRequest(SendManyToManyRequest request, String lineNumber) {
        if (request == null) {
            return null;
        }
        FarazSmsPeerToPeerSendRequestDto dto = new FarazSmsPeerToPeerSendRequestDto();
        List<FarazSmsPeerDto> peers = new ArrayList<>();
        if (!CollectionUtils.isEmpty(request.getMessageRequests())) {
            for (MessageRequest messageRequest : request.getMessageRequests()) {
                FarazSmsPeerDto peer = new FarazSmsPeerDto();
                peer.setText(messageRequest.getContent());
                peer.setRecipients(List.of(normalizeRecipient(messageRequest.getDestination())));
                peers.add(peer);
            }
        }
        dto.setPeers(peers);
        dto.setLineNumber(lineNumber);
        dto.setNumberFormat(NUMBER_FORMAT_ENGLISH);
        return dto;
    }

    public SendOneToOneResponse toSendOneToOneResponse(FarazSmsSendResponseDto responseDto, String destination,
                                                       String content) {
        SendOneToOneResponse response = new SendOneToOneResponse();
        response.setResponseModel(toMessageResponseModel(responseDto, destination, content));
        return response;
    }

    public SendOneToManyResponse toSendOneToManyResponse(FarazSmsSendResponseDto responseDto, List<String> destinations,
                                                         String content) {
        SendOneToManyResponse response = new SendOneToManyResponse();
        List<MessageResponseModel> models = new ArrayList<>();
        if (!CollectionUtils.isEmpty(destinations)) {
            for (String destination : destinations) {
                models.add(toMessageResponseModel(responseDto, destination, content));
            }
        }
        response.setResponseModels(models);
        return response;
    }

    public SendOtpResponse toSendOtpResponse(FarazSmsSendResponseDto responseDto, String destination, String content) {
        SendOtpResponse response = new SendOtpResponse();
        response.setResponseModel(toMessageResponseModel(responseDto, destination, content));
        return response;
    }

    public SendManyToManyResponse toSendManyToManyResponse(FarazSmsPeerToPeerResponseDto responseDto,
                                                           SendManyToManyRequest request) {
        SendManyToManyResponse response = new SendManyToManyResponse();
        List<MessageResponseModel> models = new ArrayList<>();
        List<MessageRequest> messageRequests = request == null ? List.of() : request.getMessageRequests();
        JsonNode data = responseDto == null ? null : responseDto.getData();
        if (!CollectionUtils.isEmpty(messageRequests)) {
            for (int i = 0; i < messageRequests.size(); i++) {
                MessageRequest messageRequest = messageRequests.get(i);
                MessageResponseModel model = new MessageResponseModel();
                model.setDestination(messageRequest.getDestination());
                model.setMessage(messageRequest.getContent());
                JsonNode item = data != null && data.isArray() && i < data.size() ? data.get(i) : data;
                applyPeerResult(model, item, responseDto);
                models.add(model);
            }
        }
        response.setResponseModels(models);
        return response;
    }

    public AccountInfoResponse toAccountInfoResponse(FarazSmsBalanceResponseDto responseDto) {
        if (responseDto == null || responseDto.getData() == null) {
            return null;
        }
        AccountInfoResponse response = new AccountInfoResponse();
        Long balanceAmount = responseDto.getData().getBalanceAmount();
        if (balanceAmount != null) {
            response.setRemainCreditRial(balanceAmount * TOMAN_TO_RIAL);
        }
        return response;
    }

    public String normalizeRecipient(String destination) {
        if (!StringUtils.hasText(destination)) {
            return destination;
        }
        String digits = destination.trim();
        if (digits.startsWith("+98")) {
            digits = "0" + digits.substring(3);
        } else if (digits.startsWith("98") && digits.length() == 12) {
            digits = "0" + digits.substring(2);
        } else if (digits.startsWith("9") && digits.length() == 10) {
            digits = "0" + digits;
        }
        return digits;
    }

    private List<String> normalizeRecipients(List<String> destinations) {
        if (CollectionUtils.isEmpty(destinations)) {
            return destinations;
        }
        List<String> normalized = new ArrayList<>();
        for (String destination : destinations) {
            normalized.add(normalizeRecipient(destination));
        }
        return normalized;
    }

    private Map<String, String> toPatternAttributes(TemplateOtpDetailInfo templateOtpDetailInfo) {
        Map<String, String> attributes = new LinkedHashMap<>();
        putIfHasText(attributes, "token", templateOtpDetailInfo.getToken());
        putIfHasText(attributes, "code", templateOtpDetailInfo.getToken());
        putIfHasText(attributes, "token2", templateOtpDetailInfo.getToken2());
        putIfHasText(attributes, "token3", templateOtpDetailInfo.getToken3());
        putIfHasText(attributes, "token10", templateOtpDetailInfo.getToken10());
        putIfHasText(attributes, "token20", templateOtpDetailInfo.getToken20());
        return attributes;
    }

    private void putIfHasText(Map<String, String> attributes, String key, String value) {
        if (StringUtils.hasText(value)) {
            attributes.put(key, value);
        }
    }

    private MessageResponseModel toMessageResponseModel(FarazSmsSendResponseDto responseDto, String destination,
                                                        String content) {
        MessageResponseModel model = new MessageResponseModel();
        model.setDestination(destination);
        model.setMessage(content);
        if (responseDto == null) {
            model.setSuccess(false);
            return model;
        }
        boolean success = "success".equalsIgnoreCase(responseDto.getStatus());
        FarazSmsSendResultDto data = responseDto.getData();
        if (data != null && "insufficient-balance".equalsIgnoreCase(data.getStatus())) {
            success = false;
        }
        model.setSuccess(success);
        if (data != null && data.getId() != null) {
            model.setReference(data.getId().toString());
        }
        if (StringUtils.hasText(responseDto.getMessage())) {
            model.setMessage(responseDto.getMessage());
        }
        if (!success && data != null) {
            model.setErrorCode(data.getStatus());
        }
        return model;
    }

    private void applyPeerResult(MessageResponseModel model, JsonNode item, FarazSmsPeerToPeerResponseDto responseDto) {
        boolean overallSuccess = responseDto != null && "success".equalsIgnoreCase(responseDto.getStatus());
        if (item == null || item.isNull()) {
            model.setSuccess(overallSuccess);
            return;
        }
        if (item.isTextual()) {
            model.setSuccess(false);
            model.setMessage(item.asText());
            return;
        }
        if (item.isObject()) {
            JsonNode idNode = item.get("id");
            if (idNode != null && !idNode.isNull()) {
                model.setReference(idNode.asText());
            }
            JsonNode statusNode = item.get("status");
            String status = statusNode == null || statusNode.isNull() ? null : statusNode.asText();
            boolean itemSuccess = overallSuccess && !"insufficient-balance".equalsIgnoreCase(status);
            model.setSuccess(itemSuccess);
            if (!itemSuccess && status != null) {
                model.setErrorCode(status);
            }
            return;
        }
        model.setSuccess(overallSuccess);
    }
}
