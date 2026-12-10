package com.farmacia.fatifarma.seguridad.adapters.out.security;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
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
    private final AuthRateLimitFilter authRateLimitFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, AuthRateLimitFilter authRateLimitFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authRateLimitFilter = authRateLimitFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   @Value("${fatifarma.cors.allowed-origins}") List<String> origenesPermitidos)
            throws Exception {
        http
                .logout(logout -> logout.disable())
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource(origenesPermitidos)))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Health check de Render - debe ser publico para pasar a Live
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/logout", "/api/auth/logout").permitAll()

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

                        .requestMatchers(
                                HttpMethod.GET,
                                "/", "/index.html", "/assets/**", "/favicon.ico", "/vite.svg",
                                "/*.png", "/*.svg", "/*.ico", "/*.jpg", "/*.webp",
                                "/{path:[^\\.]*}"
                        ).permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/v1/inventario/consultar", "/api/v1/inventario/consultar/**")
                        .hasAnyRole("PROPIETARIO", "FARMACEUTICO", "TECNICA")
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventario/categorias", "/api/v1/inventario/sucursales", "/api/v1/inventario/proveedores")
                        .hasAnyRole("PROPIETARIO", "FARMACEUTICO", "TECNICA")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/inventario/lotes/**"
                        ).hasAnyRole("PROPIETARIO", "FARMACEUTICO", "TECNICA")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/inventario/categorias",
                                "/api/v1/inventario/lotes"
                        ).hasRole("PROPIETARIO")
                        .requestMatchers(HttpMethod.POST, "/api/v1/inventario/sucursales").hasRole("PROPIETARIO")
                        .requestMatchers(
                                "/api/v1/inventario/modificar/**",
                                "/api/v1/inventario/proveedores/**"
                        ).hasRole("PROPIETARIO")

                        .requestMatchers(HttpMethod.POST, "/api/v1/ventas").hasAnyRole("PROPIETARIO", "FARMACEUTICO", "TECNICA")
                        .requestMatchers(HttpMethod.GET, "/api/v1/ventas/**").hasAnyRole("PROPIETARIO", "FARMACEUTICO", "TECNICA")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/ventas/**").hasAnyRole("PROPIETARIO", "FARMACEUTICO", "TECNICA")

                        .requestMatchers("/api/v1/reportes/financieros/**").hasRole("PROPIETARIO")
                        .requestMatchers("/api/v1/reportes/diarios/**").hasAnyRole("PROPIETARIO", "FARMACEUTICO")

                        .requestMatchers("/api/v1/auditoria", "/api/v1/auditoria/**").hasRole("PROPIETARIO")
                        .requestMatchers("/api/v1/usuarios", "/api/v1/usuarios/**").hasRole("PROPIETARIO")
                        .anyRequest().hasAnyRole("PROPIETARIO", "FARMACEUTICO")
                )
                .addFilterBefore(
                        authRateLimitFilter,
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${fatifarma.cors.allowed-origins}") List<String> origenesPermitidos) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(origenesPermitidos);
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

    @Bean
    public FilterRegistrationBean<AuthRateLimitFilter> authRateLimitFilterRegistration(AuthRateLimitFilter filtro) {
        FilterRegistrationBean<AuthRateLimitFilter> registro = new FilterRegistrationBean<>(filtro);
        registro.setEnabled(false);
        return registro;
    }
}
