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
        jdbc.update("""
                UPDATE usuarios
                SET rol_id = (SELECT id FROM roles WHERE nombre_rol = 'PROPIETARIO')
                WHERE id = (SELECT MIN(id) FROM usuarios)
                  AND NOT EXISTS (
                      SELECT 1 FROM usuarios u
                      JOIN roles r ON r.id = u.rol_id
                      WHERE r.nombre_rol = 'PROPIETARIO'
                  )
                """);
    }
}