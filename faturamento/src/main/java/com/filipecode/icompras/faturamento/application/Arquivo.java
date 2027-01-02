package com.filipecode.icompras.faturamento.application;

import java.io.InputStream;

public record Arquivo(String nome, InputStream conteudo, String tipoConteudo, long tamanho) {
}
