package pe.com.dieselmendoza.campus.usuarios.domain;

import org.junit.jupiter.api.Test;
import pe.com.dieselmendoza.campus.domain.exception.ContrasenaInvalidaException;
import pe.com.dieselmendoza.campus.domain.model.PoliticaPasswordValidator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PoliticaPasswordValidatorTest {

    private final PoliticaPasswordValidator politica = new PoliticaPasswordValidator();

    @Test
    void aceptaOchoCaracteresConLetraYNumero() {
        assertThat(politica.esValida("Taller2026!")).isTrue();
        assertThat(politica.esValida("abc12345")).isTrue();
    }

    @Test
    void rechazaClaveCortaAunqueTengaLetraYNumero() {
        assertThat(politica.esValida("Tall1")).isFalse();
        assertThat(politica.esValida("Ab1")).isFalse();
    }

    @Test
    void rechazaClaveSinNumero() {
        assertThat(politica.esValida("SoloLetras")).isFalse();
    }

    @Test
    void rechazaClaveSinLetra() {
        assertThat(politica.esValida("12345678")).isFalse();
    }

    @Test
    void rechazaNulaOVacia() {
        assertThat(politica.esValida(null)).isFalse();
        assertThat(politica.esValida("")).isFalse();
        assertThat(politica.esValida("       ")).isFalse();
    }

    @Test
    void validarLanzaCuandoNoCumpleRnf10() {
        assertThatThrownBy(() -> politica.validar("12345678"))
                .isInstanceOf(ContrasenaInvalidaException.class)
                .hasMessageContaining("8 caracteres");
    }
}
