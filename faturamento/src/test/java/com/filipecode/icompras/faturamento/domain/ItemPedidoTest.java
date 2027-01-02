package com.filipecode.icompras.faturamento.domain;

import org.junit.jupiter.api.Test;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.math.BigDecimal;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class ItemPedidoTest {

    // O relatório nota-fiscal.jrxml lê estes campos por reflexão, pelos getters.
    @Test
    void itemExpoeAsPropriedadesLidasPeloRelatorioDaNota() throws IntrospectionException {
        var propriedades = Arrays.stream(Introspector.getBeanInfo(ItemPedido.class, Object.class)
                .getPropertyDescriptors());

        assertThat(propriedades)
                .filteredOn(propriedade -> propriedade.getReadMethod() != null)
                .extracting(PropertyDescriptor::getName, PropertyDescriptor::getPropertyType)
                .contains(
                        tuple("codigo", Long.class),
                        tuple("nome", String.class),
                        tuple("quantidade", Integer.class),
                        tuple("valorUnitario", BigDecimal.class),
                        tuple("total", BigDecimal.class));
    }
}
