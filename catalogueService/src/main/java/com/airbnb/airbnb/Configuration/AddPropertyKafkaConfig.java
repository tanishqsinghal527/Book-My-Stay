package com.airbnb.airbnb.Configuration;

import com.airbnb.airbnb.Exceptions.Exception.NonRetryableEventException;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

import java.util.HashMap;

@Configuration
@EnableKafka
public class AddPropertyKafkaConfig {

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapAddress;

    @Value("${spring.data.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

    public static final String ADD_TO_REDIS_GROUP_ID = "consume-property-id";
    public static final String ADD_TO_REDIS_TOPIC = "add-property-topic";

    public static final String DELETE_ROOM_FROM_AVAILABILITY_TOPIC = "delete-room-topic";
    public static final String DELETE_ROOM_FROM_AVAILABILITY_GROUP_ID = "room-delete-group";

    public static final String ADD_ROOM_FROM_AVAILABILITY_TOPIC = "add-room-topic";
    public static final String ADD_ROOM_FROM_AVAILABILITY_GROUP_ID = "add-room-group";

    public static final String CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC = "change-status-topic";
    public static final String CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_GROUP_ID = "change-status-group";

    public static final String DELETE_IMAGE_FROM_CLOUDINARY_TOPIC = "delete-image-topic";
    public static final String CLOUDINARY_DELETE_GROUP_ID = "delete-image-group";

    public static final String SYNC_ELASTICSEARCH_TOPIC = "sync-elasticsearch-topic";
    public static final String SYNC_ELASTICSEARCH_GROUP_ID = "sync-elasticsearch-group";

    public static final String INVALIDATE_REDIS_TOPIC = "invalidate-redis-topic";
    public static final String INVALIDATE_REDIS_GROUP_ID = "invalidate-redis-group";

    @Bean
    public RedisConnectionFactory connectionFactory() {
        return new LettuceConnectionFactory(redisHost, redisPort);
    }

    @Bean
    public ProducerFactory<String, String> producerFactory() {
        HashMap<String, Object> configMap = new HashMap<>();
        configMap.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapAddress);
        configMap.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configMap.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configMap.put(ProducerConfig.ACKS_CONFIG, "all");
        configMap.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        return new DefaultKafkaProducerFactory<>(configMap);
    }

    @Bean
    public KafkaTemplate<String, String> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }

    @Bean
    public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", record.partition())
        );
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(3);
        backOff.setInitialInterval(1000L);
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(10000L);

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(
                NonRetryableEventException.class,
                IllegalArgumentException.class,
                JsonProcessingException.class
        );
        return errorHandler;
    }

    private ConsumerFactory<String, String> buildConsumerFactory(String groupId) {
        HashMap<String, Object> configMap = new HashMap<>();
        configMap.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapAddress);
        configMap.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        configMap.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configMap.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configMap.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        return new DefaultKafkaConsumerFactory<>(configMap);
    }

    private ConcurrentKafkaListenerContainerFactory<String, String> buildContainerFactory(
            String groupId,
            CommonErrorHandler kafkaErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(buildConsumerFactory(groupId));
        factory.setCommonErrorHandler(kafkaErrorHandler);
        factory.setConcurrency(3);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, String> addToRedisConsumerFactory() {
        return buildConsumerFactory(ADD_TO_REDIS_GROUP_ID);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> addToRedisKafkaListenerContainerFactory(CommonErrorHandler kafkaErrorHandler) {
        return buildContainerFactory(ADD_TO_REDIS_GROUP_ID, kafkaErrorHandler);
    }

    @Bean
    public ConsumerFactory<String, String> deleteRoomFromAvailabilityConsumerFactory() {
        return buildConsumerFactory(DELETE_ROOM_FROM_AVAILABILITY_GROUP_ID);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> deleteRoomFromAvailabilityKafkaListenerContainerFactory(CommonErrorHandler kafkaErrorHandler) {
        return buildContainerFactory(DELETE_ROOM_FROM_AVAILABILITY_GROUP_ID, kafkaErrorHandler);
    }

    @Bean
    public ConsumerFactory<String, String> addRoomsForAvailabilityConsumerFactory() {
        return buildConsumerFactory(ADD_ROOM_FROM_AVAILABILITY_GROUP_ID);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> addRoomsForAvailabilityKafkaListenerContainerFactory(CommonErrorHandler kafkaErrorHandler) {
        return buildContainerFactory(ADD_ROOM_FROM_AVAILABILITY_GROUP_ID, kafkaErrorHandler);
    }

    @Bean
    public ConsumerFactory<String, String> changeAvailabilityStatusConsumerFactory() {
        return buildConsumerFactory(CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_GROUP_ID);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> changeAvailabilityStatusKafkaListenerContainerFactory(CommonErrorHandler kafkaErrorHandler) {
        return buildContainerFactory(CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_GROUP_ID, kafkaErrorHandler);
    }

    @Bean
    public ConsumerFactory<String, String> deleteImagesConsumerFactory() {
        return buildConsumerFactory(CLOUDINARY_DELETE_GROUP_ID);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> deleteImagesKafkaListenerContainerFactory(CommonErrorHandler kafkaErrorHandler) {
        return buildContainerFactory(CLOUDINARY_DELETE_GROUP_ID, kafkaErrorHandler);
    }

    @Bean
    public ConsumerFactory<String, String> syncElasticsearchConsumerFactory() {
        return buildConsumerFactory(SYNC_ELASTICSEARCH_GROUP_ID);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> syncElasticsearchKafkaListenerContainerFactory(CommonErrorHandler kafkaErrorHandler) {
        return buildContainerFactory(SYNC_ELASTICSEARCH_GROUP_ID, kafkaErrorHandler);
    }

    @Bean
    public ConsumerFactory<String, String> invalidateRedisConsumerFactory() {
        return buildConsumerFactory(INVALIDATE_REDIS_GROUP_ID);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> invalidateRedisKafkaListenerContainerFactory(CommonErrorHandler kafkaErrorHandler) {
        return buildContainerFactory(INVALIDATE_REDIS_GROUP_ID, kafkaErrorHandler);
    }
}
