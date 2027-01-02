package com.filipecode.icompras.pedidos.infrastructure.web;

import com.filipecode.icompras.pedidos.application.port.in.PedidoUseCase;
import com.filipecode.icompras.pedidos.infrastructure.representation.DetalhePedidoDTO;
import com.filipecode.icompras.pedidos.infrastructure.representation.DetalhePedidoMapper;
import com.filipecode.icompras.pedidos.infrastructure.web.dto.AdicionarNovoPagamentoDTO;
import com.filipecode.icompras.pedidos.infrastructure.web.dto.NovoPedidoDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoUseCase pedidoUseCase;
    private final PedidoWebMapper mapper;
    private final DetalhePedidoMapper detalhePedidoMapper;

    @GetMapping("{codigo}")
    public ResponseEntity<DetalhePedidoDTO> obterDetalhesPedido(
            @PathVariable Long codigo) {

        return pedidoUseCase
                .carregarDadosCompletosPedido(codigo)
                .map(detalhePedidoMapper::map)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }


    @PostMapping
    public ResponseEntity<Object> criarPedido(@RequestBody NovoPedidoDTO requestDTO) {
        var pedido = mapper.toDomain(requestDTO);
        var novoPedido = pedidoUseCase.criarPedido(pedido);

        return ResponseEntity.ok(novoPedido.getCodigo());
    }

    @PostMapping("/pagamentos")
    public ResponseEntity<Object> adicionarNovoPagamento(
            @RequestBody AdicionarNovoPagamentoDTO requestDTO) {

        pedidoUseCase.adicionarNovoPagamento(
                requestDTO.codigoPedido(),
                requestDTO.dadosCartao(),
                requestDTO.tipoPagamento()
        );

        return ResponseEntity.noContent().build();
    }
}
