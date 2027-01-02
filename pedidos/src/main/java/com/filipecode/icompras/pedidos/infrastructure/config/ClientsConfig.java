package com.filipecode.icompras.pedidos.infrastructure.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableFeignClients(basePackages = "com.filipecode.icompras.pedidos.infrastructure.feign")
public class ClientsConfig {

}
