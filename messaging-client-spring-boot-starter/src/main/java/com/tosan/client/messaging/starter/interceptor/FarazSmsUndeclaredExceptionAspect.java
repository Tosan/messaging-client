package com.tosan.client.messaging.starter.interceptor;

import com.tosan.client.http.restclient.starter.exception.HttpClientRequestExecuteException;
import com.tosan.client.messaging.starter.exception.MessagingException;
import com.tosan.client.messaging.starter.exception.MessagingRuntimeException;
import com.tosan.client.messaging.starter.exception.business.MessagingServiceException;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;

/**
 * @since 12/26/2026
 */
@Aspect
public class FarazSmsUndeclaredExceptionAspect {

    @AfterThrowing(pointcut = "execution(* com.tosan.client.messaging.starter.service.impl.FarazSmsMessagingService.*(..))",
            throwing = "exception")
    public void processException(Exception exception) throws Throwable {
        Throwable cause = exception.getCause();
        if (cause instanceof MessagingException messagingException) {
            throw messagingException;
        } else if (cause instanceof MessagingRuntimeException messagingRuntimeException) {
            throw messagingRuntimeException;
        } else if (cause instanceof HttpClientRequestExecuteException httpClientRequestExecuteException) {
            throw httpClientRequestExecuteException;
        } else if (exception instanceof MessagingException || exception instanceof MessagingRuntimeException) {
            throw exception;
        } else {
            throw new MessagingServiceException("Unknown exception occurred in Faraz SMS service", exception);
        }
    }
}
