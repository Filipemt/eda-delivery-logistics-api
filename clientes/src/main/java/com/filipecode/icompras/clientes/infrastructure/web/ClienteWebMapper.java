package com.filipecode.icompras.clientes.infrastructure.web;

import com.filipecode.icompras.clientes.domain.Cliente;
import com.filipecode.icompras.clientes.domain.Cpf;
import com.filipecode.icompras.clientes.infrastructure.web.dto.ClienteResponse;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ClienteWebMapper {

    ClienteResponse toResponse(Cliente cliente);

    default String toCpfString(Cpf cpf) {
        return cpf == null ? null : cpf.valor();
    }
}
