package com.farmacia.fatifarma;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class RolesInicializador implements CommandLineRunner {

    private final JdbcTemplate jdbc;

    public RolesInicializador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        for (String rol : new String[]{"PROPIETARIO", "FARMACEUTICO", "TECNICA"}) {
            jdbc.update("INSERT INTO roles (nombre_rol) VALUES (?) ON CONFLICT (nombre_rol) DO NOTHING", rol);
        }
    }
}