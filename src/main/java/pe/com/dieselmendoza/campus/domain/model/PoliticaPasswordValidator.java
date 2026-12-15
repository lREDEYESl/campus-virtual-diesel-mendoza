package pe.com.dieselmendoza.campus.domain.model;

import pe.com.dieselmendoza.campus.domain.exception.ContrasenaInvalidaException;

/**
 * RNF10: mínimo 8 caracteres, al menos una letra y al menos un número.
 * Los símbolos se permiten y no sustituyen a la letra ni al número.
 */
public final class PoliticaPasswordValidator {

    public static final int LONGITUD_MINIMA = 8;

    public boolean esValida(String contrasena) {
        if (contrasena == null || contrasena.length() < LONGITUD_MINIMA) {
            return false;
        }
        boolean letra = false;
        boolean numero = false;
        for (int i = 0; i < contrasena.length(); i++) {
            char caracter = contrasena.charAt(i);
            if (Character.isLetter(caracter)) {
                letra = true;
            } else if (Character.isDigit(caracter)) {
                numero = true;
            }
            if (letra && numero) {
                return true;
            }
        }
        return false;
    }

    public void validar(String contrasena) {
        if (!esValida(contrasena)) {
            throw new ContrasenaInvalidaException(
                    "La contraseña debe tener al menos 8 caracteres, una letra y un número.");
        }
    }
}
