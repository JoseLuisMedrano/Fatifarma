package com.farmacia.fatifarma.seguridad.adapters.out.security;

import com.farmacia.fatifarma.seguridad.ports.out.PasswordEncoderOutputPort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BCryptPasswordEncoderAdapter implements PasswordEncoderOutputPort{
    private final BCryptPasswordEncoder bCryptPasswordEncoder;

    public BCryptPasswordEncoderAdapter() {
        this.bCryptPasswordEncoder = new BCryptPasswordEncoder();
    }
    @Override
    public String encode(String rawPassword){
        return bCryptPasswordEncoder.encode(rawPassword);
    }
    @Override
    public boolean matches(String rawPassword, String encodedPasword){
        return bCryptPasswordEncoder.matches(rawPassword, encodedPasword);
    }
}
