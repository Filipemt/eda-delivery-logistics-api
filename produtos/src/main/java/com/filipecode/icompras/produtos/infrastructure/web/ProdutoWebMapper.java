package com.filipecode.icompras.produtos.infrastructure.web;

import com.filipecode.icompras.produtos.domain.Produto;
import com.filipecode.icompras.produtos.infrastructure.web.dto.ProdutoResponse;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ProdutoWebMapper {

    ProdutoResponse toResponse(Produto produto);
}
