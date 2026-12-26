package com.tosan.client.messaging.starter.service.impl;

import com.tosan.client.http.restclient.starter.impl.ClientService;
import com.tosan.client.messaging.starter.config.FarazSmsClientConfig;
import com.tosan.client.messaging.starter.config.MessagingClientConfig;
import com.tosan.client.messaging.starter.exception.business.AuthenticationException;
import com.tosan.client.messaging.starter.exception.business.InvalidMediaTypeException;
import com.tosan.client.messaging.starter.model.*;
import com.tosan.client.messaging.starter.model.enumeration.OtpMediaType;
import com.tosan.client.messaging.starter.model.enumeration.OtpType;
import com.tosan.client.messaging.starter.provider.farazsms.invoker.FarazSmsInvoker;
import com.tosan.client.messaging.starter.provider.handler.FarazSmsErrorHandler;
import com.tosan.client.messaging.starter.provider.handler.FarazSmsResponseHandler;
import com.tosan.client.messaging.starter.service.assembler.FarazSmsAssembler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FarazSmsMessagingServiceUTest {

    private static final String BASE_URL = "https://api.farazsms.com";
    private static final String API_KEY = "test-api-key";
    private static final String LINE_NUMBER = "90008361";

    private MockRestServiceServer server;
    private FarazSmsMessagingService messagingService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();

        MessagingClientConfig config = new MessagingClientConfig();
        config.setBaseServiceUrl(BASE_URL);
        FarazSmsClientConfig farazSms = new FarazSmsClientConfig();
        farazSms.setApiKey(API_KEY);
        farazSms.setOriginator(LINE_NUMBER);
        config.setFarazSms(farazSms);

        FarazSmsResponseHandler responseHandler = new FarazSmsResponseHandler();
        ClientService clientService = new ClientService(restClient, null);
        FarazSmsInvoker invoker = new FarazSmsInvoker(clientService, config);
        messagingService = new FarazSmsMessagingService(invoker, new FarazSmsAssembler(), responseHandler);
    }

    @AfterEach
    void tearDown() {
        server.verify();
    }

    @Test
    void sendOneToOneMessage_postsSimpleSms() throws Exception {
        server.expect(requestTo(BASE_URL + "/ws/v1/sms/simple"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Api-Key", API_KEY))
                .andExpect(header("Accept", MediaType.APPLICATION_JSON_VALUE))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.text").value("hello"))
                .andExpect(jsonPath("$.recipients[0]").value("09120000000"))
                .andExpect(jsonPath("$.line_number").value(LINE_NUMBER))
                .andExpect(jsonPath("$.number_format").value("english"))
                .andRespond(withSuccess(successSendBody(101), MediaType.APPLICATION_JSON));

        SendOneToOneResponse response = messagingService.sendOneToOneMessage(
                new SendOneToOneRequest("hello", "09120000000"));

        assertThat(response.getResponseModel().isSuccess()).isTrue();
        assertThat(response.getResponseModel().getReference()).isEqualTo("101");
    }

    @Test
    void sendOneToManyMessage_postsSimpleSmsWithAllRecipients() throws Exception {
        server.expect(requestTo(BASE_URL + "/ws/v1/sms/simple"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Api-Key", API_KEY))
                .andExpect(jsonPath("$.text").value("bulk"))
                .andExpect(jsonPath("$.recipients[0]").value("09120000000"))
                .andExpect(jsonPath("$.recipients[1]").value("09120000002"))
                .andExpect(jsonPath("$.line_number").value(LINE_NUMBER))
                .andExpect(jsonPath("$.number_format").value("english"))
                .andRespond(withSuccess(successSendBody(202), MediaType.APPLICATION_JSON));

        SendOneToManyResponse response = messagingService.sendOneToManyMessage(
                new SendOneToManyRequest("bulk", List.of("09120000000", "09120000002")));

        assertThat(response.getResponseModels()).hasSize(2);
        assertThat(response.getResponseModels().get(0).getReference()).isEqualTo("202");
    }

    @Test
    void sendManyToManyMessage_postsPeerToPeerSms() throws Exception {
        server.expect(requestTo(BASE_URL + "/ws/v1/sms/peer-to-peer"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Api-Key", API_KEY))
                .andExpect(jsonPath("$.peers[0].text").value("first"))
                .andExpect(jsonPath("$.peers[0].recipients[0]").value("09120000000"))
                .andExpect(jsonPath("$.line_number").value(LINE_NUMBER))
                .andExpect(jsonPath("$.number_format").value("english"))
                .andRespond(withSuccess("""
                        {"status":"success","message":"","data":[{"id":11,"status":"in-queue"}]}
                        """, MediaType.APPLICATION_JSON));

        SendManyToManyResponse response = messagingService.sendManyToManyMessage(
                new SendManyToManyRequest(List.of(new MessageRequest("09120000000", "first"))));

        assertThat(response.getResponseModels()).hasSize(1);
        assertThat(response.getResponseModels().get(0).isSuccess()).isTrue();
        assertThat(response.getResponseModels().get(0).getReference()).isEqualTo("11");
    }

    @Test
    void sendOtpMessage_template_postsPatternSms() throws Exception {
        server.expect(requestTo(BASE_URL + "/ws/v1/sms/pattern"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Api-Key", API_KEY))
                .andExpect(header("Accept", MediaType.APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.code").value("otp-pattern"))
                .andExpect(jsonPath("$.recipient").value("09120000000"))
                .andExpect(jsonPath("$.attributes.code").value("12345"))
                .andExpect(jsonPath("$.line_number").value(LINE_NUMBER))
                .andExpect(jsonPath("$.number_format").value("english"))
                .andRespond(withSuccess(successSendBody(303), MediaType.APPLICATION_JSON));

        SendOtpRequest request = new SendOtpRequest();
        request.setDestination("09120000000");
        request.setOtpType(OtpType.TEMPLATE);
        request.setType(OtpMediaType.SMS);
        TemplateOtpDetailInfo template = new TemplateOtpDetailInfo();
        template.setTemplateId("otp-pattern");
        template.setToken("12345");
        request.setTemplateOtpDetailInfo(template);

        SendOtpResponse response = messagingService.sendOtpMessage(request);

        assertThat(response.getResponseModel().isSuccess()).isTrue();
        assertThat(response.getResponseModel().getReference()).isEqualTo("303");
    }

    @Test
    void sendOtpMessage_simple_postsSimpleSms() throws Exception {
        server.expect(requestTo(BASE_URL + "/ws/v1/sms/simple"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.text").value("code 1234"))
                .andExpect(jsonPath("$.recipients[0]").value("09120000000"))
                .andRespond(withSuccess(successSendBody(304), MediaType.APPLICATION_JSON));

        SendOtpRequest request = new SendOtpRequest();
        request.setDestination("09120000000");
        request.setOtpType(OtpType.SIMPLE);
        SimpleOtpDetailInfo simple = new SimpleOtpDetailInfo();
        simple.setOtpMessageContent("code 1234");
        request.setSimpleOtpDetailInfo(simple);

        SendOtpResponse response = messagingService.sendOtpMessage(request);

        assertThat(response.getResponseModel().getReference()).isEqualTo("304");
    }

    @Test
    void sendOtpMessage_callMedia_throwsInvalidMediaType() {
        SendOtpRequest request = new SendOtpRequest();
        request.setDestination("09120000000");
        request.setOtpType(OtpType.SIMPLE);
        request.setType(OtpMediaType.CALL);

        assertThatThrownBy(() -> messagingService.sendOtpMessage(request))
                .isInstanceOf(InvalidMediaTypeException.class);
    }

    @Test
    void getAccountInfo_getsBalance() {
        server.expect(requestTo(BASE_URL + "/ws/v1/account/balance"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Api-Key", API_KEY))
                .andExpect(header("Accept", MediaType.APPLICATION_JSON_VALUE))
                .andRespond(withSuccess("""
                        {"status":"success","message":null,"data":{"balanceAmount":5000,"balanceCount":25,"details":[]}}
                        """, MediaType.APPLICATION_JSON));

        AccountInfoResponse response = messagingService.getAccountInfo();

        assertThat(response.getRemainCreditRial()).isEqualTo(50000L);
    }

    @Test
    void sendOneToOneMessage_unauthorized_mapsAuthenticationError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer errorServer = MockRestServiceServer.bindTo(builder).build();
        RestClient errorClient = builder
                .defaultStatusHandler(new FarazSmsErrorHandler(new FarazSmsResponseHandler()))
                .build();

        MessagingClientConfig config = new MessagingClientConfig();
        config.setBaseServiceUrl(BASE_URL);
        FarazSmsClientConfig farazSms = new FarazSmsClientConfig();
        farazSms.setApiKey("bad-key");
        farazSms.setOriginator(LINE_NUMBER);
        config.setFarazSms(farazSms);

        FarazSmsMessagingService service = new FarazSmsMessagingService(
                new FarazSmsInvoker(new ClientService(errorClient, null), config),
                new FarazSmsAssembler(),
                new FarazSmsResponseHandler());

        errorServer.expect(requestTo(BASE_URL + "/ws/v1/sms/simple"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(org.springframework.http.HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":\"error\",\"message\":\"Api-Key not valid\",\"data\":null}"));

        assertThatThrownBy(() -> service.sendOneToOneMessage(new SendOneToOneRequest("hello", "09120000000")))
                .isInstanceOfAny(AuthenticationException.class,
                        com.tosan.client.messaging.starter.exception.UndeclaredMessagingException.class);

        errorServer.verify();
    }

    private String successSendBody(long id) {
        return """
                {"status":"success","message":"","data":{"id":%d,"type":"simple","status":"in-queue","metadata":{},"schedule":null}}
                """.formatted(id);
    }
}
