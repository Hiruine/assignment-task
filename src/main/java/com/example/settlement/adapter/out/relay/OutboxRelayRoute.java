package com.example.settlement.adapter.out.relay;

import com.example.settlement.domain.port.out.SettlementCommandPublisher;
import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class OutboxRelayRoute extends RouteBuilder {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayRoute.class);

    private final SettlementCommandPublisher publisher;

    public OutboxRelayRoute(SettlementCommandPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void configure() {
        onException(Exception.class)
                .handled(true)
                .maximumRedeliveries(3)
                .redeliveryDelay(1000)
                .onRedelivery(this::logRedelivery)
                .process(this::handleDeadLetter)
                .log(LoggingLevel.ERROR, "Outbox entry failed after retries: ${header.outboxId}");

        from("timer:outbox-relay?period=1000")
                .routeId("outbox-relay")
                .to("sql:SELECT id, aggregate_id, payload FROM outbox " +
                        "WHERE status = 'PENDING' AND attempts < 5 " +
                        "ORDER BY created_at ASC " +
                        "FETCH FIRST 10 ROWS ONLY")
                .split(body())
                .process(this::publishEntry)
                .to("sql:UPDATE outbox SET status = 'SENT' WHERE id = :#outboxId");
    }

    @SuppressWarnings("unchecked")
    private void publishEntry(Exchange exchange) {
        Map<String, Object> row = exchange.getIn().getBody(Map.class);
        String id = (String) row.get("ID");
        String payload = (String) row.get("PAYLOAD");
        exchange.getIn().setHeader("outboxId", id);
        publisher.publish(id, payload);
        log.debug("Relayed outbox entry: id={}", id);
    }

    private void handleDeadLetter(Exchange exchange) {
        String id = exchange.getIn().getHeader("outboxId", String.class);
        if (id != null) {
            exchange.getIn().setBody(Map.of("outboxId", id));
        }
    }

    private void logRedelivery(Exchange exchange) {
        String id = exchange.getIn().getHeader("outboxId", String.class);
        int attempt = exchange.getIn().getHeader(Exchange.REDELIVERY_COUNTER, 0, Integer.class);
        log.warn("Retrying outbox entry id={}, attempt={}", id, attempt);
    }
}
