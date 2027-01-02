package com.filipecode.icompras.faturamento.application.port.in;

import com.filipecode.icompras.faturamento.application.port.out.Arquivo;

public interface ArquivoUseCase {

    void enviar(Arquivo arquivo);

    String obterUrl(String nome);
}
