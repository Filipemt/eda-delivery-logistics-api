package com.filipecode.icompras.logistica.infrastructure.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import tools.jackson.core.StreamReadConstraints;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String kafkaServerUrl;

    @Bean
    public ProducerFactory<String, String> producerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaServerUrl);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

        return new DefaultKafkaProducerFactory<>(props);
    }

    @Bean
    public KafkaTemplate<String, String> kafkaTemplate(
            ProducerFactory<String, String> producerFactory) {

        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public JsonMapper jsonMapper() {
        // Padrões do Jackson 2 mantêm o contrato das mensagens que o serviço já consome e publica
        // Dois limites de leitura não vêm nesses padrões: o Jackson 3 usa 500 níveis e 100 milhões de caracteres
        var limitesDeLeitura = StreamReadConstraints.builder()
                .maxNestingDepth(1000)
                .maxStringLength(20_000_000)
                .build();
        var jsonFactory = JsonFactory.builderWithJackson2Defaults()
                .streamReadConstraints(limitesDeLeitura)
                .build();

        return JsonMapper.builder(jsonFactory)
                .configureForJackson2()
                .changeDefaultPropertyInclusion(inclusao -> inclusao.withValueInclusion(JsonInclude.Include.NON_NULL))
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
    }

}