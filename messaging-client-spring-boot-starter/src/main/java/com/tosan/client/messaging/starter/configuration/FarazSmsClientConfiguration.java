package com.tosan.client.messaging.starter.configuration;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tosan.client.http.restclient.starter.configuration.AbstractRestClientConfiguration;
import com.tosan.client.messaging.starter.config.MessagingClientConfig;
import com.tosan.client.messaging.starter.interceptor.FarazSmsUndeclaredExceptionAspect;
import com.tosan.client.messaging.starter.provider.farazsms.invoker.FarazSmsInvoker;
import com.tosan.client.messaging.starter.provider.handler.FarazSmsErrorHandler;
import com.tosan.client.messaging.starter.provider.handler.FarazSmsResponseHandler;
import com.tosan.client.messaging.starter.service.MessagingService;
import com.tosan.client.messaging.starter.service.assembler.FarazSmsAssembler;
import com.tosan.client.messaging.starter.service.impl.FarazSmsMessagingService;
import com.tosan.tools.mask.starter.replace.JsonReplaceHelperDecider;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

import java.text.SimpleDateFormat;
import java.util.List;

/**
 * @since 12/26/2026
 */
@Configuration
@ConditionalOnProperty(name = "messaging-client.provider", havingValue = "FARAZ_SMS")
public class FarazSmsClientConfiguration extends AbstractRestClientConfiguration<MessagingClientConfig> {

    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    private static final String SERVICE_NAME = "faraz-sms-service";

    protected FarazSmsClientConfiguration(RestClient.Builder builder, ObservationRegistry observationRegistry,
                                          @Qualifier("messaging-client-replace-helper")
                                          JsonReplaceHelperDecider jacksonReplaceHelper) {
        super(SERVICE_NAME, MessagingClientConfig.class, builder, observationRegistry, jacksonReplaceHelper);
    }

    @Bean
    public FarazSmsInvoker farazSmsInvokerBean(MessagingClientConfig properties) {
        validateProperties(properties);
        return new FarazSmsInvoker(createClientService(properties), properties);
    }

    @Override
    protected ResponseErrorHandler createResponseErrorHandler() {
        return new FarazSmsErrorHandler(new FarazSmsResponseHandler());
    }

    @Override
    protected void configureMessageConverters(HttpMessageConverters.ClientBuilder converters) {
        super.configureMessageConverters(converters);
        JacksonJsonHttpMessageConverter jacksonConverter = new JacksonJsonHttpMessageConverter();
        jacksonConverter.setSupportedMediaTypes(List.of(MediaType.APPLICATION_JSON));
        converters.addCustomConverter(jacksonConverter);
    }

    @Bean("faraz-sms-objectMapper")
    public ObjectMapper objectMapper() {
        return JsonMapper.builder()
                .findAndAddModules()
                .defaultDateFormat(new SimpleDateFormat(DATE_TIME_PATTERN))
                .changeDefaultPropertyInclusion(incl ->
                        JsonInclude.Value.construct(JsonInclude.Include.NON_NULL, JsonInclude.Include.ALWAYS))
                .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                .build();
    }

    @Bean("faraz-sms-UndeclaredExceptionAspect")
    public FarazSmsUndeclaredExceptionAspect farazSmsUndeclaredExceptionAspect() {
        return new FarazSmsUndeclaredExceptionAspect();
    }

    @Bean
    public FarazSmsAssembler farazSmsAssembler() {
        return new FarazSmsAssembler();
    }

    @Bean
    public FarazSmsResponseHandler farazSmsResponseHandler() {
        return new FarazSmsResponseHandler();
    }

    @Bean("messaging-service-client")
    public MessagingService farazSmsMessagingService(FarazSmsInvoker farazSmsInvoker,
                                                     FarazSmsAssembler farazSmsAssembler,
                                                     FarazSmsResponseHandler farazSmsResponseHandler) {
        return new FarazSmsMessagingService(farazSmsInvoker, farazSmsAssembler, farazSmsResponseHandler);
    }
}
