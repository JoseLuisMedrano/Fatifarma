package com.farmacia.fatifarma.shared.validation;

public final class DocumentoPeruano {
    private static final int[] PESOS_RUC = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private DocumentoPeruano() {
    }

    public static boolean esDniValido(String numero) {
        return numero != null && numero.matches("[0-9]{8}");
    }

    public static boolean esRucValido(String numero) {
        if (numero == null || !numero.matches("[0-9]{11}")
                || !(numero.startsWith("10") || numero.startsWith("15")
                || numero.startsWith("17") || numero.startsWith("20"))) {
            return false;
        }

        int suma = 0;
        for (int i = 0; i < PESOS_RUC.length; i++) {
            suma += Character.digit(numero.charAt(i), 10) * PESOS_RUC[i];
        }
        int digitoVerificador = (11 - suma % 11) % 11;
        if (digitoVerificador == 10) {
            digitoVerificador = 0;
        }
        return Character.digit(numero.charAt(10), 10) == digitoVerificador;
    }

    public static boolean esCarnetExtranjeriaValido(String numero) {
        return numero != null && numero.matches("[A-Za-z0-9]{9,12}");
    }
}
