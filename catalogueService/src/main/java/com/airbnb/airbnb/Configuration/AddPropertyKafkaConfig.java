package com.airbnb.airbnb.Configuration;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.common.serialization.StringDeserializer;

import java.util.HashMap;

@Configuration
@EnableKafka
public class AddPropertyKafkaConfig {

    private static final String bootStrapAddress="localhost:9092";

    public static final String ADD_TO_REDIS_GROUP_ID="consume-property-id";

    public static final String ADD_TO_REDIS_TOPIC = "add-property-topic";

    public  static final String DELETE_ROOM_FROM_AVAILABILITY_TOPIC="delete-room-topic";

    public static final String DELETE_ROOM_FROM_AVAILABILITY_GROUP_ID = "room-delete-group";

    public  static final String ADD_ROOM_FROM_AVAILABILITY_TOPIC="add-room-topic";

    public  static final String ADD_ROOM_FROM_AVAILABILITY_GROUP_ID="add-room-group";

    public  static final String CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC="change-status-topic";

    public  static final String CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_GROUP_ID="change-status-group";

    public static  final String DELETE_IMAGE_FROM_CLOUDINARY_TOPIC="delete-image-topic";

    public static final String CLOUDINARY_DELETE_GROUP_ID="delete-image-group";


    @Bean
    public RedisConnectionFactory connectionFactory(){

        return new LettuceConnectionFactory("localhost", 6379);
    }

    @Bean
    public ProducerFactory<String,String> producerFactory(){
        HashMap<String, Object> configMap=new HashMap<>();
        configMap.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,bootStrapAddress);
        configMap.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configMap.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,StringSerializer.class);
        return new DefaultKafkaProducerFactory<>(configMap);
    }

    @Bean
    public KafkaTemplate<String,String> kafkaTemplate(){
        return new KafkaTemplate<>(producerFactory());
    }

    @Bean
    public ConsumerFactory<String,String> addToRedisConsumerFactory(){
        HashMap<String,Object> configMap=new HashMap<>();
        configMap.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,bootStrapAddress);
        configMap.put(ConsumerConfig.GROUP_ID_CONFIG,ADD_TO_REDIS_GROUP_ID);
        configMap.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configMap.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class);
        return new DefaultKafkaConsumerFactory<>(configMap);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String,String> addToRedisKafkaListenerContainerFactory(){
        ConcurrentKafkaListenerContainerFactory<String,String> factory=new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(addToRedisConsumerFactory());
        factory.setConcurrency(3);
        return factory;
    }
    @Bean
    public ConsumerFactory<String,String> deleteRoomFromAvailabilityConsumerFactory(){
        HashMap<String,Object> configMap=new HashMap<>();
        configMap.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,bootStrapAddress);
        configMap.put(ConsumerConfig.GROUP_ID_CONFIG,DELETE_ROOM_FROM_AVAILABILITY_GROUP_ID);
        configMap.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configMap.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class);
        return new DefaultKafkaConsumerFactory<>(configMap);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String,String> deleteRoomFromAvailabilityKafkaListenerContainerFactory(){
        ConcurrentKafkaListenerContainerFactory<String,String> factory=new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(deleteRoomFromAvailabilityConsumerFactory());
        factory.setConcurrency(3);
        return factory;
    }

    @Bean
    public ConsumerFactory<String,String> addRoomsForAvailabilityConsumerFactory(){
        HashMap<String,Object> configMap=new HashMap<>();
        configMap.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,bootStrapAddress);
        configMap.put(ConsumerConfig.GROUP_ID_CONFIG,ADD_ROOM_FROM_AVAILABILITY_GROUP_ID);
        configMap.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configMap.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class);
        return new DefaultKafkaConsumerFactory<>(configMap);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String,String> addRoomsForAvailabilityKafkaListenerContainerFactory(){
        ConcurrentKafkaListenerContainerFactory<String,String> factory=new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(addRoomsForAvailabilityConsumerFactory());
        factory.setConcurrency(3);
        return factory;
    }

    @Bean
    public ConsumerFactory<String,String> changeAvailabilityStatusConsumerFactory(){
        HashMap<String,Object> configMap=new HashMap<>();
        configMap.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,bootStrapAddress);
        configMap.put(ConsumerConfig.GROUP_ID_CONFIG,CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_GROUP_ID);
        configMap.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configMap.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class);
        return new DefaultKafkaConsumerFactory<>(configMap);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String,String> changeAvailabilityStatusKafkaListenerContainerFactory(){
        ConcurrentKafkaListenerContainerFactory<String,String> factory=new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(changeAvailabilityStatusConsumerFactory());
        factory.setConcurrency(3);
        return factory;
    }

    @Bean
    public ConsumerFactory<String,String> deleteImagesConsumerFactory(){
        HashMap<String,Object> configMap=new HashMap<>();
        configMap.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,bootStrapAddress);
        configMap.put(ConsumerConfig.GROUP_ID_CONFIG,CLOUDINARY_DELETE_GROUP_ID);
        configMap.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configMap.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class);
        return new DefaultKafkaConsumerFactory<>(configMap);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String,String> deleteImagesKafkaListenerContainerFactory(){
        ConcurrentKafkaListenerContainerFactory<String,String> factory=new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(deleteImagesConsumerFactory());
        factory.setConcurrency(3);
        return factory;
    }


}
