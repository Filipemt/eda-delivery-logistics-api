package com.filipecode.icompras.clientes.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CpfTest {

    @Test
    void removeAMascaraDoCpf() {
        assertThat(Cpf.of("529.982.247-25").valor()).isEqualTo("52998224725");
    }

    @Test
    void naoCriaCpfAPartirDeNulo() {
        assertThat(Cpf.of(null)).isNull();
    }

    @Test
    void criaCpfSemValidarParaValoresJaGravadosEFiltros() {
        assertThat(Cpf.of("12345678900").valor()).isEqualTo("12345678900");
    }

    @ParameterizedTest
    @ValueSource(strings = {"52998224725", "529.982.247-25", "529982247-25", "11144477735", "12345678909", "00000000191"})
    void aceitaCpfValidoComOuSemMascara(String valor) {
        assertThat(Cpf.isValido(valor)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", " ", "abc", "5299822472", "529982247250", "52998224724", "52998224735", "52998224733",
            "529.98224725", "529.982247-25", "529982.247-25", "529.982.24725", "529 982 247 25", " 52998224725", "52998224725\n",
            "00000000000", "000000000-00", "11111111111", "222.222.222-22", "99999999999"
    })
    void recusaCpfComFormatoDigitoOuSequenciaInvalidos(String valor) {
        assertThat(Cpf.isValido(valor)).isFalse();
    }

    @Test
    void recusaCpfNulo() {
        assertThat(Cpf.isValido(null)).isFalse();
    }
}
