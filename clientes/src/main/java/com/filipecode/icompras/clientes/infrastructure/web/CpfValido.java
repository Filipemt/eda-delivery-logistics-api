package com.filipecode.icompras.clientes.infrastructure.web;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Substitui o @CPF do Hibernate Validator, que a partir de pelo menos a 9.1.3 recusa o CPF só com hífen
 * (XXXXXXXXX-XX), aceito pela API.
 */
@Documented
@Constraint(validatedBy = CpfValidoValidator.class)
@Target(FIELD)
@Retention(RUNTIME)
public @interface CpfValido {

    String message() default "CPF inválido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
