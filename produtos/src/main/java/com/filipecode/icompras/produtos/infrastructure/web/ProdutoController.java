package com.filipecode.icompras.produtos.infrastructure.web;

import com.filipecode.icompras.produtos.application.port.in.ProdutoUseCase;
import com.filipecode.icompras.produtos.infrastructure.web.dto.ProdutoPatchRequest;
import com.filipecode.icompras.produtos.infrastructure.web.dto.ProdutoRequest;
import com.filipecode.icompras.produtos.infrastructure.web.dto.ProdutoResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/produtos")
@RequiredArgsConstructor
public class ProdutoController {

    private final ProdutoUseCase produtoUseCase;
    private final ProdutoWebMapper produtoMapper;

    @PostMapping
    public ResponseEntity<ProdutoResponse> salvar(@Valid @RequestBody ProdutoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(produtoMapper.toResponse(produtoUseCase.salvar(request.nome(), request.valorUnitario())));
    }

    @GetMapping
    public ResponseEntity<Page<ProdutoResponse>> listar(
            @RequestParam(required = false) String nome,
            @PageableDefault(size = 20, sort = "nome", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(produtoUseCase.listar(nome, pageable).map(produtoMapper::toResponse));
    }

    @GetMapping("{codigo}")
    public ResponseEntity<ProdutoResponse> obterDados(@PathVariable("codigo") Long codigo) {
        return ResponseEntity.ok(produtoMapper.toResponse(produtoUseCase.obterPorCodigo(codigo)));
    }

    @PutMapping("{codigo}")
    public ResponseEntity<ProdutoResponse> atualizar(@PathVariable("codigo") Long codigo, @Valid @RequestBody ProdutoRequest request) {
        return ResponseEntity.ok(produtoMapper.toResponse(
                produtoUseCase.atualizar(codigo, request.nome(), request.valorUnitario())));
    }

    @PatchMapping("{codigo}")
    public ResponseEntity<ProdutoResponse> atualizarParcial(@PathVariable("codigo") Long codigo, @Valid @RequestBody ProdutoPatchRequest request) {
        return ResponseEntity.ok(produtoMapper.toResponse(
                produtoUseCase.atualizarParcial(codigo, request.nome(), request.valorUnitario())));
    }

    @DeleteMapping("{codigo}")
    public ResponseEntity<Void> deletar(@PathVariable("codigo") Long codigo) {
        produtoUseCase.deletar(codigo);
        return ResponseEntity.noContent().build();
    }
}
