package com.filipecode.icompras.faturamento.application;

import com.filipecode.icompras.faturamento.application.port.in.FaturamentoUseCase;
import com.filipecode.icompras.faturamento.application.port.out.ArmazenamentoArquivos;
import com.filipecode.icompras.faturamento.application.port.out.Arquivo;
import com.filipecode.icompras.faturamento.application.port.out.GeradorPdfNotaFiscal;
import com.filipecode.icompras.faturamento.application.port.out.PublicadorPedidoFaturado;
import com.filipecode.icompras.faturamento.domain.Pedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class FaturamentoService implements FaturamentoUseCase {

    private final GeradorPdfNotaFiscal geradorPdfNotaFiscal;
    private final ArmazenamentoArquivos armazenamentoArquivos;
    private final PublicadorPedidoFaturado publicadorPedidoFaturado;

    @Override
    public void faturar(Pedido pedido) {
        log.info("Gerando nota fiscal para o pedido:{}", pedido.codigo());

        try {
            byte[] pdf = geradorPdfNotaFiscal.gerar(pedido);

            String nomeArquivo = pedido.nomeArquivoNotaFiscal();

            var arquivo = new Arquivo(
                    nomeArquivo, new ByteArrayInputStream(pdf), "application/pdf", pdf.length);

            armazenamentoArquivos.enviar(arquivo);

            publicadorPedidoFaturado.publicar(pedido, armazenamentoArquivos.obterUrl(nomeArquivo));

            log.info("Nota fiscal gerada com sucesso para o pedido: {}", pedido.codigo());
        } catch (Exception e) {
            log.info("Erro ao gerar nota fiscal para o pedido:{}", pedido.codigo(), e);
        }
    }
}
