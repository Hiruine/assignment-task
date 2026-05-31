package com.example.settlement.adapter.in.kafka;

import com.example.settlement.domain.model.EventOutcome;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConsumerConfig {

    private static final String DLT_SUFFIX = ".DLT";

    @Bean
    public CommonErrorHandler kafkaErrorHandler(ProducerFactory<?, ?> producerFactory) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
            deadLetterTemplate(producerFactory),
            (record, exception) -> new TopicPartition(record.topic() + DLT_SUFFIX, record.partition()));
        // Deserialization failures are non-retryable in DefaultErrorHandler, so poison pills
        // go straight to the DLT; listener failures retry 3x (1s apart) before dead-lettering.
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
    }

    /**
     * Template used solely for dead-letter publication — kept local (not a bean) so it does not
     * become a second KafkaTemplate candidate and break {@code KafkaTemplate<String,String>}
     * injection elsewhere. The value handed to the recoverer depends on how the record failed:
     * - deserialization failure (poison pill): the original raw bytes (byte[]);
     * - listener failure (deserialized fine, then process() threw): the EventOutcome.
     * A plain StringSerializer handles neither, so the DLT producer delegates by runtime type.
     * It reuses the auto-configured producer config (bootstrap servers etc.) with serializers overridden.
     */
    private KafkaTemplate<Object, Object> deadLetterTemplate(ProducerFactory<?, ?> producerFactory) {
        Map<String, Object> configs = new HashMap<>(
            producerFactory.getConfigurationProperties());
        DelegatingByTypeSerializer serializer = new DelegatingByTypeSerializer(Map.of(
            byte[].class, new ByteArraySerializer(),
            String.class, new StringSerializer(),
            EventOutcome.class, new JsonSerializer<>()));
        DefaultKafkaProducerFactory<Object, Object> dltFactory =
            new DefaultKafkaProducerFactory<>(configs, serializer, serializer);
        return new KafkaTemplate<>(dltFactory);
    }
}
