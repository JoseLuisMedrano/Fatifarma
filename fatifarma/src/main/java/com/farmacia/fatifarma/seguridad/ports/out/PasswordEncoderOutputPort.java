package com.farmacia.fatifarma.seguridad.ports.out;

public interface PasswordEncoderOutputPort {
    String encode(String rawPassword);
    boolean matches(String rawPassword, String encodedPassword);
}
