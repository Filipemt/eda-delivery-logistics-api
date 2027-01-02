package com.filipecode.icompras.faturamento.infrastructure.config;

import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.xml.MappingJackson2XmlHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Mantém o timestamp dos corpos de erro em XML como texto ISO-8601, como no Spring Boot 3.5.
 * O conversor padrão do Spring 7 passou a escrevê-lo como número.
 */
@Configuration
@SuppressWarnings("removal") // o suporte a Jackson 2 está marcado para remoção no Spring
public class XmlConverterConfig implements WebMvcConfigurer {

    @Override
    public void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
        var xmlMapper = Jackson2ObjectMapperBuilder.xml()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build();
        builder.withXmlConverter(new MappingJackson2XmlHttpMessageConverter(xmlMapper));
    }
}
