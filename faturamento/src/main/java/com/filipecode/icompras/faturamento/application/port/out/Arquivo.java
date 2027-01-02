package com.filipecode.icompras.faturamento.application.port.out;

import java.io.InputStream;

public record Arquivo(String nome, InputStream conteudo, String tipoConteudo, long tamanho) {
}
