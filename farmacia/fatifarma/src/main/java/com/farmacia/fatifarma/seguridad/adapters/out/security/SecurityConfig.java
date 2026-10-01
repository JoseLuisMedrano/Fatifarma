package com.farmacia.fatifarma.seguridad.adapters.out.security;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    // Inyección obligatoria por constructor del filtro interceptor real
    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // Desactivar CSRF para permitir llamadas externas desde Angular
                .cors(cors -> cors.configurationSource(corsConfigurationSource())) // Integrar la política CORS unificada
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS) // Autenticación sin estado para API REST
                )
                .authorizeHttpRequests(auth -> auth
                        // Permitir todas las peticiones de verificación OPTIONS de los navegadores
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Endpoints públicos del Módulo de Seguridad (Rutas unificadas del nuevo monolito v1)
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/login",
                                "/api/v1/auth/register",
                                "/api/v1/auth/reset-password",
                                "/api/v1/auth/recuperar",
                                "/api/v1/auth/restablecer-clave",
                                "/api/auth/login",
                                "/api/auth/registrar",
                                "/api/auth/recuperar",
                                "/api/auth/restablecer-clave"
                        ).permitAll()

                        // REGLAS DEL MÓDULO DE INVENTARIO
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventario/consultar", "/api/v1/inventario/consultar/**")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventario/categorias", "/api/v1/inventario/sucursales", "/api/v1/inventario/proveedores")
                        .authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/inventario/lotes/**"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/inventario/categorias",
                                "/api/v1/inventario/lotes"
                        ).hasAnyAuthority("ROLE_PROPIETARIO", "ROLE_FARMACEUTICO")
                        .requestMatchers(
                                "/api/v1/inventario/modificar/**",
                                "/api/v1/inventario/proveedores/**"
                        ).hasAnyAuthority("ROLE_PROPIETARIO", "ROLE_FARMACEUTICO")

                        // REGLAS DEL MÓDULO DE VENTAS
                        .requestMatchers(HttpMethod.POST, "/api/v1/ventas").hasAnyRole("PROPIETARIO", "TECNICA")
                        .requestMatchers(HttpMethod.GET, "/api/v1/ventas/**").hasAnyRole("PROPIETARIO", "FARMACEUTICO", "TECNICA")

                        // REGLAS DEL MÓDULO DE REPORTES Y ALERTAS (HU11, HU12)
                        .requestMatchers("/api/v1/reportes/financieros/**").hasRole("PROPIETARIO")
                        .requestMatchers("/api/v1/reportes/diarios/**").hasAnyRole("PROPIETARIO", "FARMACEUTICO")

                        // Bloqueo total preventivo por token para cualquier otra ruta del sistema
                        .anyRequest().authenticated()
                )
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Soporta Angular (4200) y tus configuraciones locales previas de desarrollo
        configuration.setAllowedOrigins(List.of(
                "http://localhost:4200",
                "http://localhost:5173",
                "http://127.0.0.1:5173"
        ));
        configuration.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "DELETE", "OPTIONS"
        ));
        configuration.setAllowedHeaders(List.of(
                "Authorization", "Cache-Control", "Content-Type"
        ));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
