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

    // Inyección obligatoria por constructor del filtro interceptor real
    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, AuthRateLimitFilter authRateLimitFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authRateLimitFilter = authRateLimitFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   @Value("${fatifarma.cors.allowed-origins}") List<String> origenesPermitidos)
            throws Exception {
        http
                // Spring Security intercepta POST /logout por defecto y responde 403 al no existir
                // handlers de logout de Spring. El cierre de sesion lo maneja AuthController.
                .logout(logout -> logout.disable())
                // La credencial viaja en cookie SameSite=Strict: ningun sitio externo puede provocar
                // una peticion autenticada, asi que CSRF queda bloqueado estructuralmente.
                // Si se cambia a SameSite=Lax/None, hay que activar CSRF aqui.
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource(origenesPermitidos))) // Integrar la política CORS unificada
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS) // Autenticación sin estado para API REST
                )
                .authorizeHttpRequests(auth -> auth
                        // Permitir todas las peticiones de verificación OPTIONS de los navegadores
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // El cierre de sesion se declara primero para que ninguna regla posterior
                        // lo sombree: debe funcionar incluso con un token ya revocado, para que el
                        // cliente siempre reciba la cookie de limpieza.
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/logout", "/api/auth/logout").permitAll()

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

                        // Frontend React servido desde /static (debe ser publico para mostrar el login).
                        // Solo entrega archivos estaticos; la API sigue protegida.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/", "/index.html", "/assets/**", "/favicon.ico", "/vite.svg",
                                "/*.png", "/*.svg", "/*.ico", "/*.jpg", "/*.webp",
                                "/{path:[^\\.]*}"
                        ).permitAll()

                        // REGLAS DEL MÓDULO DE INVENTARIO
                        // Lectura: la técnica también necesita catálogo y existencias para
                        // despachar en caja. Lo que no puede es modificar el inventario.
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
                        ).hasAnyAuthority("ROLE_PROPIETARIO", "ROLE_FARMACEUTICO")
                        .requestMatchers(
                                "/api/v1/inventario/modificar/**",
                                "/api/v1/inventario/proveedores/**"
                        ).hasAnyAuthority("ROLE_PROPIETARIO", "ROLE_FARMACEUTICO")

                        // REGLAS DEL MÓDULO DE VENTAS
                        .requestMatchers(HttpMethod.POST, "/api/v1/ventas").hasAnyRole("PROPIETARIO", "TECNICA")
                        .requestMatchers(HttpMethod.GET, "/api/v1/ventas/**").hasAnyRole("PROPIETARIO", "FARMACEUTICO", "TECNICA")
                        // Adjuntar copia de receta: lo autoriza el caso de uso (propietario o creador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/ventas/**").hasAnyRole("PROPIETARIO", "FARMACEUTICO", "TECNICA")

                        // REGLAS DEL MÓDULO DE REPORTES Y ALERTAS (HU11, HU12)
                        .requestMatchers("/api/v1/reportes/financieros/**").hasRole("PROPIETARIO")
                        .requestMatchers("/api/v1/reportes/diarios/**").hasAnyRole("PROPIETARIO", "FARMACEUTICO")

                        // Una tecnica solo puede operar en ventas; las demas rutas requieren un rol administrativo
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
        // Allowlist explicita: nunca comodin. En produccion se define via FATIFARMA_CORS_ALLOWED_ORIGINS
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

    /**
     * Evita que el contenedor de servlets registre el filtro ademas de la cadena de
     * seguridad: debe quedar ejecutandose una sola vez, dentro de springSecurityFilterChain.
     */
    @Bean
    public FilterRegistrationBean<AuthRateLimitFilter> authRateLimitFilterRegistration(AuthRateLimitFilter filtro) {
        FilterRegistrationBean<AuthRateLimitFilter> registro = new FilterRegistrationBean<>(filtro);
        registro.setEnabled(false);
        return registro;
    }
}