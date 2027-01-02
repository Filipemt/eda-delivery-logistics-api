package com.filipecode.icompras.clientes.infrastructure.web;

import com.filipecode.icompras.clientes.application.port.in.ClienteUseCase;
import com.filipecode.icompras.clientes.infrastructure.web.dto.ClientePatchRequest;
import com.filipecode.icompras.clientes.infrastructure.web.dto.ClienteRequest;
import com.filipecode.icompras.clientes.infrastructure.web.dto.ClienteResponse;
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
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteUseCase clienteUseCase;
    private final ClienteWebMapper clienteMapper;

    @PostMapping
    public ResponseEntity<ClienteResponse> salvar(@Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(clienteMapper.toResponse(clienteUseCase.salvar(request.nome(), request.cpf(), request.logradouro(),
                        request.numero(), request.bairro(), request.email(), request.telefone())));
    }

    @GetMapping
    public ResponseEntity<Page<ClienteResponse>> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String cpf,
            @RequestParam(required = false) String email,
            @PageableDefault(size = 20, sort = "nome", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(clienteUseCase.listar(nome, cpf, email, pageable).map(clienteMapper::toResponse));
    }

    @GetMapping("{codigo}")
    public ResponseEntity<ClienteResponse> obterDados(@PathVariable("codigo") Long codigo) {
        return ResponseEntity.ok(clienteMapper.toResponse(clienteUseCase.obterPorCodigo(codigo)));
    }

    @PutMapping("{codigo}")
    public ResponseEntity<ClienteResponse> atualizar(@PathVariable("codigo") Long codigo, @Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(clienteMapper.toResponse(clienteUseCase.atualizar(codigo, request.nome(), request.cpf(),
                request.logradouro(), request.numero(), request.bairro(), request.email(), request.telefone())));
    }

    @PatchMapping("{codigo}")
    public ResponseEntity<ClienteResponse> atualizarParcial(@PathVariable("codigo") Long codigo, @Valid @RequestBody ClientePatchRequest request) {
        return ResponseEntity.ok(clienteMapper.toResponse(clienteUseCase.atualizarParcial(codigo, request.nome(), request.cpf(),
                request.logradouro(), request.numero(), request.bairro(), request.email(), request.telefone())));
    }

    @DeleteMapping("{codigo}")
    public ResponseEntity<Void> deletar(@PathVariable("codigo") Long codigo) {
        clienteUseCase.deletar(codigo);
        return ResponseEntity.noContent().build();
    }
}
