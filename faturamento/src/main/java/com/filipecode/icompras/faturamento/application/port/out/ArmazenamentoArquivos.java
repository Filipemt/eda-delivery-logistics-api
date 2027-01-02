package com.filipecode.icompras.faturamento.application.port.out;

import com.filipecode.icompras.faturamento.application.Arquivo;

public interface ArmazenamentoArquivos {

    void enviar(Arquivo arquivo);

    String obterUrl(String nome);
}
