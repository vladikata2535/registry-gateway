package com.vdobrev.registrygateway.registry;

import com.vdobrev.registrygateway.config.RequestId;
import jakarta.xml.ws.handler.LogicalHandler;
import jakarta.xml.ws.handler.LogicalMessageContext;
import jakarta.xml.ws.handler.MessageContext;
import java.util.List;
import java.util.Map;
import org.slf4j.MDC;

final class RequestIdPropagationHandler implements LogicalHandler<LogicalMessageContext> {

    @Override
    public boolean handleMessage(LogicalMessageContext context) {
        var outbound = Boolean.TRUE.equals(context.get(MessageContext.MESSAGE_OUTBOUND_PROPERTY));
        var requestId = MDC.get(RequestId.MDC_KEY);
        if (outbound && requestId != null) {
            context.put(MessageContext.HTTP_REQUEST_HEADERS, Map.of(RequestId.HEADER, List.of(requestId)));
        }
        return true;
    }

    @Override
    public boolean handleFault(LogicalMessageContext context) {
        return true;
    }

    @Override
    public void close(MessageContext context) {
    }
}
