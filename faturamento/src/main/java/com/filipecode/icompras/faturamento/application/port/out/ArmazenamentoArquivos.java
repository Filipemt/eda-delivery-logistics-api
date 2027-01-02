package com.filipecode.icompras.faturamento.application.port.out;

public interface ArmazenamentoArquivos {

    void enviar(Arquivo arquivo);

    String obterUrl(String nome);
}
