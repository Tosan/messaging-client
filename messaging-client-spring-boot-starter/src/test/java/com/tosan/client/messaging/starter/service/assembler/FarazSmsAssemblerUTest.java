package com.tosan.client.messaging.starter.service.assembler;

import com.tosan.client.messaging.starter.model.*;
import com.tosan.client.messaging.starter.provider.farazsms.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FarazSmsAssemblerUTest {

    private FarazSmsAssembler assembler;

    @BeforeEach
    void setUp() {
        assembler = new FarazSmsAssembler();
    }

    @Test
    void toSimpleSendRequest_oneToOne_setsOfficialPayload() {
        SendOneToOneRequest request = new SendOneToOneRequest("hello", "+989120000000");

        FarazSmsSimpleSendRequestDto dto = assembler.toSimpleSendRequest(request, "90008361");

        assertThat(dto.getText()).isEqualTo("hello");
        assertThat(dto.getRecipients()).containsExactly("09120000000");
        assertThat(dto.getLineNumber()).isEqualTo("90008361");
        assertThat(dto.getNumberFormat()).isEqualTo("english");
    }

    @Test
    void toSimpleSendRequest_oneToMany_normalizesRecipients() {
        SendOneToManyRequest request = new SendOneToManyRequest("bulk", List.of("09120000000", "989120000001"));

        FarazSmsSimpleSendRequestDto dto = assembler.toSimpleSendRequest(request, "90008361");

        assertThat(dto.getRecipients()).containsExactly("09120000000", "09120000001");
        assertThat(dto.getText()).isEqualTo("bulk");
    }

    @Test
    void toPatternSendRequest_mapsTemplateTokensToAttributes() {
        SendOtpRequest request = new SendOtpRequest();
        request.setDestination("09120000000");
        TemplateOtpDetailInfo template = new TemplateOtpDetailInfo();
        template.setTemplateId("otp-pattern");
        template.setToken("12345");
        template.setToken2("Ali");
        request.setTemplateOtpDetailInfo(template);

        FarazSmsPatternSendRequestDto dto = assembler.toPatternSendRequest(request, "50002178584000");

        assertThat(dto.getCode()).isEqualTo("otp-pattern");
        assertThat(dto.getRecipient()).isEqualTo("09120000000");
        assertThat(dto.getLineNumber()).isEqualTo("50002178584000");
        assertThat(dto.getNumberFormat()).isEqualTo("english");
        assertThat(dto.getAttributes()).containsEntry("token", "12345")
                .containsEntry("code", "12345")
                .containsEntry("token2", "Ali");
    }

    @Test
    void toPeerToPeerSendRequest_mapsEachMessage() {
        SendManyToManyRequest request = new SendManyToManyRequest(List.of(
                new MessageRequest("09120000000", "first"),
                new MessageRequest("09120000002", "second")
        ));

        FarazSmsPeerToPeerSendRequestDto dto = assembler.toPeerToPeerSendRequest(request, "90008361");

        assertThat(dto.getLineNumber()).isEqualTo("90008361");
        assertThat(dto.getNumberFormat()).isEqualTo("english");
        assertThat(dto.getPeers()).hasSize(2);
        assertThat(dto.getPeers().get(0).getText()).isEqualTo("first");
        assertThat(dto.getPeers().get(0).getRecipients()).containsExactly("09120000000");
        assertThat(dto.getPeers().get(1).getText()).isEqualTo("second");
    }

    @Test
    void toSendOneToOneResponse_mapsReferenceAndSuccess() {
        FarazSmsSendResponseDto responseDto = successSendResponse(6976329L);

        SendOneToOneResponse response = assembler.toSendOneToOneResponse(responseDto, "09120000000", "hello");

        assertThat(response.getResponseModel().isSuccess()).isTrue();
        assertThat(response.getResponseModel().getReference()).isEqualTo("6976329");
        assertThat(response.getResponseModel().getDestination()).isEqualTo("09120000000");
        assertThat(response.getResponseModel().getMessage()).isEqualTo("hello");
    }

    @Test
    void toAccountInfoResponse_convertsTomanBalanceToRial() {
        FarazSmsBalanceDataDto data = new FarazSmsBalanceDataDto();
        data.setBalanceAmount(5000L);
        data.setBalanceCount(25L);
        data.setDetails(List.of(Map.of("amount", 5000)));
        FarazSmsBalanceResponseDto responseDto = new FarazSmsBalanceResponseDto();
        responseDto.setStatus("success");
        responseDto.setData(data);

        AccountInfoResponse response = assembler.toAccountInfoResponse(responseDto);

        assertThat(response.getRemainCreditRial()).isEqualTo(50000L);
    }

    @Test
    void toSendManyToManyResponse_mapsPeerResults() {
        JsonMapper mapper = JsonMapper.builder().build();
        ArrayNode data = mapper.createArrayNode();
        ObjectNode first = mapper.createObjectNode();
        first.put("id", 11);
        first.put("status", "in-queue");
        data.add(first);
        data.add("invalid recipient");

        FarazSmsPeerToPeerResponseDto responseDto = new FarazSmsPeerToPeerResponseDto();
        responseDto.setStatus("success");
        responseDto.setData(data);

        SendManyToManyRequest request = new SendManyToManyRequest(List.of(
                new MessageRequest("09120000000", "first"),
                new MessageRequest("09120000002", "second")
        ));

        SendManyToManyResponse response = assembler.toSendManyToManyResponse(responseDto, request);

        assertThat(response.getResponseModels()).hasSize(2);
        assertThat(response.getResponseModels().get(0).isSuccess()).isTrue();
        assertThat(response.getResponseModels().get(0).getReference()).isEqualTo("11");
        assertThat(response.getResponseModels().get(1).isSuccess()).isFalse();
        assertThat(response.getResponseModels().get(1).getMessage()).isEqualTo("invalid recipient");
    }

    private FarazSmsSendResponseDto successSendResponse(long id) {
        FarazSmsSendResultDto data = new FarazSmsSendResultDto();
        data.setId(id);
        data.setType("simple");
        data.setStatus("in-queue");
        FarazSmsSendResponseDto responseDto = new FarazSmsSendResponseDto();
        responseDto.setStatus("success");
        responseDto.setMessage("");
        responseDto.setData(data);
        return responseDto;
    }
}
