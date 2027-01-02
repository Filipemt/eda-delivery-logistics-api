package com.filipecode.icompras.faturamento.infrastructure.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.handler.AbstractHandlerMapping;

/**
 * Respostas HTTP que mudaram com o Spring Boot 4.1 e são mantidas como no 3.5.
 */
@Configuration
public class CompatibilidadeHttpConfig {

    @Bean
    static BeanPostProcessor corsProcessorDosHandlerMappings() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessBeforeInitialization(Object bean, String beanName) {
                if (bean instanceof AbstractHandlerMapping handlerMapping) {
                    handlerMapping.setCorsProcessor(new CorsSemConfiguracaoProcessor());
                }
                return bean;
            }
        };
    }

    /**
     * O Tomcat recusa TRACE com 405. No Tomcat 11, o despacho de erro vira GET e escreveria um corpo;
     * aqui ele é encerrado sem corpo.
     */
    @Bean
    FilterRegistrationBean<Filter> respostaDeTraceSemCorpo() {
        Filter filter = (request, response, chain) -> {
            var metodoOriginal = ((HttpServletRequest) request).getAttribute(RequestDispatcher.ERROR_METHOD);
            if (!"TRACE".equals(metodoOriginal)) {
                chain.doFilter(request, response);
            }
        };
        var registro = new FilterRegistrationBean<>(filter);
        registro.setDispatcherTypes(DispatcherType.ERROR);
        return registro;
    }
}
