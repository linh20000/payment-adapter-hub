package com.payment.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;


@EnableKafka
@Configuration
public class KafkaConfig {

    @Bean
    public Map<String, Object> devKafkaProps(Environment env) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, env.getProperty("kafka.dev.bootstrap-servers"));
        props.put("security.protocol", env.getProperty("kafka.dev.security.protocol"));
        props.put("sasl.mechanism", env.getProperty("kafka.dev.sasl.mechanism"));
        props.put("sasl.jaas.config", env.getProperty("kafka.dev.sasl.jaas.config"));
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, env.getProperty("kafka.dev.group-id"));
        return props;
    }

    @Bean
    public Map<String, Object> prodKafkaProps(Environment env) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, env.getProperty("kafka.prod.bootstrap-servers"));
        props.put("security.protocol", env.getProperty("kafka.prod.security.protocol"));
        props.put("sasl.mechanism", env.getProperty("kafka.prod.sasl.mechanism"));
        props.put("sasl.jaas.config", env.getProperty("kafka.prod.sasl.jaas.config"));
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, env.getProperty("kafka.prod.group-id"));
        return props;
    }

    @Bean
    public ConsumerFactory<String, String> devConsumerFactory(Environment env) {
        return new DefaultKafkaConsumerFactory<>(devKafkaProps(env));
    }

    @Bean
    public ConsumerFactory<String, String> prodConsumerFactory(Environment env) {
        return new DefaultKafkaConsumerFactory<>(prodKafkaProps(env));
    }

    @Bean(name = "devKafkaListenerContainerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, String> devKafkaListenerContainerFactory(Environment env) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(devConsumerFactory(env));
        return factory;
    }

    @Bean(name = "prodKafkaListenerContainerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, String> prodKafkaListenerContainerFactory(Environment env) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(prodConsumerFactory(env));
        return factory;
    }
}