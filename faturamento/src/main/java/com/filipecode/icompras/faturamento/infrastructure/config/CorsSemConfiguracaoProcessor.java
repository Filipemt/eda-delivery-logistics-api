package com.filipecode.icompras.faturamento.infrastructure.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.cors.DefaultCorsProcessor;

import java.io.IOException;
import java.util.List;

/**
 * Sem configuração de CORS, o Spring 7 aceita o preflight e deixa de enviar os headers Vary.
 * Mantém o comportamento do Spring 6.2: envia os Vary e recusa o preflight e a origem malformada.
 */
class CorsSemConfiguracaoProcessor extends DefaultCorsProcessor {

    private static final List<String> VARY = List.of(
            HttpHeaders.ORIGIN,
            HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
            HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS);

    @Override
    public boolean processRequest(CorsConfiguration config, HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        if (config != null) {
            return super.processRequest(config, request, response);
        }

        var existentes = response.getHeaders(HttpHeaders.VARY);
        VARY.stream()
                .filter(header -> !existentes.contains(header))
                .toList()
                .forEach(header -> response.addHeader(HttpHeaders.VARY, header));

        if (!deveRecusar(request, response)) {
            return true;
        }
        rejectRequest(new ServletServerHttpResponse(response));
        return false;
    }

    private boolean deveRecusar(HttpServletRequest request, HttpServletResponse response) {
        try {
            return CorsUtils.isCorsRequest(request)
                    && response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN) == null
                    && CorsUtils.isPreFlightRequest(request);
        } catch (IllegalArgumentException origemMalformada) {
            return true;
        }
    }
}
