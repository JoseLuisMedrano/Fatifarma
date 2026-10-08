package com.farmacia.fatifarma.seguridad.adapters.out.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Matriz de permisos por rol sobre las rutas reales. Existía una regresión: la técnica
 * recibía 403 al leer catálogo y existencias, que necesita para despachar en caja, y el
 * panel se quedaba en blanco. Estas pruebas fijan qué puede leer y qué no escribir.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PermisosInventarioPorRolTest {

    @Autowired
    private MockMvc mockMvc;
    @Value("${fatifarma.jwt.secret}")
    private String secret;

    @Test
    void laTecnicaPuedeLeerCatalogoYExistencias() throws Exception {
        for (String ruta : new String[]{
                "/api/v1/inventario/consultar",
                "/api/v1/inventario/categorias",
                "/api/v1/inventario/sucursales",
                "/api/v1/inventario/proveedores",
                "/api/v1/inventario/lotes/1"}) {
            mockMvc.perform(get(ruta).cookie(new jakarta.servlet.http.Cookie(
                            JwtAuthenticationFilter.COOKIE_TOKEN, token("ROLE_TECNICA"))))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void laTecnicaNoPuedeModificarElInventario() throws Exception {
        mockMvc.perform(post("/api/v1/inventario/lotes")
                        .cookie(new jakarta.servlet.http.Cookie(
                                JwtAuthenticationFilter.COOKIE_TOKEN, token("ROLE_TECNICA")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/inventario/categorias")
                        .cookie(new jakarta.servlet.http.Cookie(
                                JwtAuthenticationFilter.COOKIE_TOKEN, token("ROLE_TECNICA")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreCategoria\":\"Analgesicos\"}"))
.andExpect(status().isForbidden());
    }

    @Test
    void laTecnicaNoPuedeRegistrarUnaCategoria() throws Exception {
        mockMvc.perform(post("/api/v1/inventario/categorias")
                        .cookie(new jakarta.servlet.http.Cookie(
                                JwtAuthenticationFilter.COOKIE_TOKEN, token("ROLE_TECNICA")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreCategoria\":\"CategoriaTecnica" + UUID.randomUUID().toString().substring(0, 8) + "\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinTokenNoSeLeeElInventario() throws Exception {
        mockMvc.perform(get("/api/v1/inventario/consultar"))
                .andExpect(status().is4xxClientError());
    }

    private String token(String rol) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject("tecnica@fatifarma.pe")
                .claim("rol", rol)
                .claim("uid", 1L)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
}