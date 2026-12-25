package ai.braineous.motion.api;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Duration;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

final class KafkaMotionEventPublisher implements MotionEventPublisher {

    static final String BOOTSTRAP_SERVERS = "localhost:9092";
    static final String TOPIC = "motion_event";

    private final KafkaProducer<String, String> producer;

    KafkaMotionEventPublisher() {
        Properties properties = new Properties();
        properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP_SERVERS);
        properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        properties.put(ProducerConfig.ACKS_CONFIG, "all");
        properties.put(ProducerConfig.CLIENT_ID_CONFIG, "motion-continuous-intelligence");
        properties.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, "10000");
        properties.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, "10000");
        properties.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, "15000");

        try {
            this.producer = new KafkaProducer<String, String>(properties);
        } catch (RuntimeException exception) {
            throw new SystemException("ingestion system failure", exception);
        }
    }

    @Override
    public void publish(String eventId, String motionEventJson) {
        ProducerRecord<String, String> record =
                new ProducerRecord<String, String>(TOPIC, eventId, motionEventJson);
        try {
            this.producer.send(record).get(15L, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new SystemException("ingestion system failure", exception);
        }
    }

    @Override
    public void close() {
        try {
            this.producer.close(Duration.ofSeconds(5));
        } catch (RuntimeException exception) {
            throw new SystemException("ingestion system failure", exception);
        }
    }
}
