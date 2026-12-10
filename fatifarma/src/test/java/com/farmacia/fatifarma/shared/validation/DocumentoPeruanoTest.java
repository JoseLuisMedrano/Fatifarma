package com.farmacia.fatifarma.shared.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentoPeruanoTest {
    @Test
    void validaFormatoDeDni() {
        assertTrue(DocumentoPeruano.esDniValido("70000001"));
        assertFalse(DocumentoPeruano.esDniValido("7000001A"));
        assertFalse(DocumentoPeruano.esDniValido("7000001"));
    }

    @Test
    void validaRucConDigitoVerificador() {
        assertTrue(DocumentoPeruano.esRucValido("20100070970"));
        assertFalse(DocumentoPeruano.esRucValido("20100070971"));
        assertFalse(DocumentoPeruano.esRucValido("10100070970"));
    }
}
