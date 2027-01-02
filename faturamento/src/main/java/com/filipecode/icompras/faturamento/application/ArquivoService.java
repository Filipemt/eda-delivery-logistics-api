package com.filipecode.icompras.faturamento.application;

import com.filipecode.icompras.faturamento.application.port.in.ArquivoUseCase;
import com.filipecode.icompras.faturamento.application.port.out.ArmazenamentoArquivos;
import com.filipecode.icompras.faturamento.application.port.out.Arquivo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ArquivoService implements ArquivoUseCase {

    private final ArmazenamentoArquivos armazenamentoArquivos;

    @Override
    public void enviar(Arquivo arquivo) {
        armazenamentoArquivos.enviar(arquivo);
    }

    @Override
    public String obterUrl(String nome) {
        return armazenamentoArquivos.obterUrl(nome);
    }
}
