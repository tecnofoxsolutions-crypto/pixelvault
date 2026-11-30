package cl.duoc.pixelvault.service;

import cl.duoc.pixelvault.exception.ApiException;

/** Validaciones compartidas. Son las mismas reglas del front (src/utils/validaciones.js), repetidas en el servidor. */
public final class Validaciones {

    private Validaciones() {
    }

    /** Devuelve el correo en minúsculas o lanza 400 si no tiene formato válido. */
    public static String correo(String correo) {
        String limpio = correo == null ? "" : correo.trim().toLowerCase();
        if (!limpio.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")) throw ApiException.badRequest("Ingresa un correo válido");
        return limpio;
    }

    /** Valida el dígito verificador (módulo 11) y devuelve el RUT como 12345678-5. Vacío se permite (null). */
    public static String rut(String rut) {
        if (rut == null || rut.isBlank()) return null;
        String limpio = rut.replaceAll("[.\\-\\s]", "").toUpperCase();
        if (!limpio.matches("^\\d{7,8}[\\dK]$")) throw ApiException.badRequest("El RUT debe tener el formato 12345678-9");
        String cuerpo = limpio.substring(0, limpio.length() - 1);
        char dv = limpio.charAt(limpio.length() - 1);
        int suma = 0;
        int multiplo = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += (cuerpo.charAt(i) - '0') * multiplo;
            multiplo = multiplo == 7 ? 2 : multiplo + 1;
        }
        int resto = 11 - (suma % 11);
        char esperado = resto == 11 ? '0' : resto == 10 ? 'K' : (char) ('0' + resto);
        if (dv != esperado) throw ApiException.badRequest("El RUT no es válido");
        return cuerpo + "-" + dv;
    }

    public static String clave(String clave) {
        if (clave == null || clave.length() < 4 || clave.length() > 30) {
            throw ApiException.badRequest("La contraseña debe tener entre 4 y 30 caracteres");
        }
        return clave;
    }
}
