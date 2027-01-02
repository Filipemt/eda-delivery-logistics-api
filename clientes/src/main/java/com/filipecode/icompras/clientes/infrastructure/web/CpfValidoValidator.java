package com.filipecode.icompras.clientes.infrastructure.web;

import com.filipecode.icompras.clientes.domain.Cpf;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfValidoValidator implements ConstraintValidator<CpfValido, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        // Nulo é válido: quem exige o preenchimento é o @NotBlank.
        return valor == null || Cpf.isValido(valor);
    }
}
