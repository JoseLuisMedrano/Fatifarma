package com.farmacia.fatifarma.seguridad.adapters.out.security;

import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.domain.model.SesionActual;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.ports.out.TokenRevocadoOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.UsuarioOutputPort;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "FatiFarmaTestSecretKeyForJwtValidation2026";
    private static final SecretKey SECRET_KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

    private final TokenRevocadoOutputPort tokenRevocadoOutputPort = mock(TokenRevocadoOutputPort.class);
    private final UsuarioOutputPort usuarioOutputPort = mock(UsuarioOutputPort.class);

    @AfterEach
    void limpiarContextoDeSeguridad() {
        SecurityContextHolder.clearContext();
    }

    private String tokenCon(String jti) {
        return Jwts.builder()
                .id(jti)
                .subject("farmaceutico.demo@example.com")
                .claim("rol", "ROLE_FARMACEUTICO")
                .claim("uid", 42L)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(SECRET_KEY, Jwts.SIG.HS256)
                .compact();
    }

    private JwtAuthenticationFilter filtro() {
        return new JwtAuthenticationFilter(SECRET, tokenRevocadoOutputPort, usuarioOutputPort);
    }

    @Test
    void aceptaTokenFirmadoYConservaRolCuandoElCorreoContienePuntos() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + tokenCon(UUID.randomUUID().toString()));

        filtro().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        assertEquals("farmaceutico.demo@example.com", autenticacion.getPrincipal());
        assertTrue(autenticacion.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_FARMACEUTICO")));
    }

    @Test
    void aceptaTokenQueViajaEnLaCookieDeSesion() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Cookie", "otra=1; " + JwtAuthenticationFilter.COOKIE_TOKEN + "=" + tokenCon("jti-cookie"));

        filtro().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNotNull(SecurityContextHolder.getContext().getAuthentication(),
                "el token debe aceptarse desde la cookie HttpOnly");
    }

    @Test
    void dejaLaSesionActualDisponibleParaElLogout() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Cookie", JwtAuthenticationFilter.COOKIE_TOKEN + "=" + tokenCon("jti-logout"));

        filtro().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        SesionActual sesion = (SesionActual) request.getAttribute(JwtAuthenticationFilter.ATRIBUTO_TOKEN);
        assertNotNull(sesion);
        assertEquals("jti-logout", sesion.getJti());
        assertEquals("farmaceutico.demo@example.com", sesion.getEmailUsuario());
    }

    @Test
    void rechazaTokenRevocadoPorCierreDeSesion() throws Exception {
        when(tokenRevocadoOutputPort.estaRevocado(eq("jti-revocado"), anyString(), anyLong(), anyLong())).thenReturn(true);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Cookie", JwtAuthenticationFilter.COOKIE_TOKEN + "=" + tokenCon("jti-revocado"));

        filtro().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "un token revocado no debe autenticar aunque no haya expirado");
    }

    @Test
    void rechazaTokenInvalidoPorCambioDeContrasena() throws Exception {
        // Ambito USUARIO: cualquier token emitido antes del cambio queda invalido
        when(tokenRevocadoOutputPort.estaRevocado(anyString(), anyString(), anyLong(), anyLong())).thenReturn(true);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + tokenCon(UUID.randomUUID().toString()));

        filtro().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void rechazaTokenFirmadoConOtraClave() throws Exception {
        // Ataque realista: token bien formado pero firmado por un atacante
        String claveDelAtacante = "OtraClaveDelAtacanteParaFalsificarTokens2026";
        String tokenFalso = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject("atacante@example.com")
                .claim("rol", "ROLE_PROPIETARIO")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(claveDelAtacante.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + tokenFalso);

        filtro().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "una firma que no verifica nunca debe autenticar");
    }

    @Test
    void rechazaTokenExpirado() throws Exception {
        String expirado = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject("tecnica@example.com")
                .claim("rol", "ROLE_PROPIETARIO")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(SECRET_KEY, Jwts.SIG.HS256)
                .compact();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + expirado);

        filtro().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void elActorDeLaPeticionSeResuelveConElIdQueViajaEnElToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Cookie", JwtAuthenticationFilter.COOKIE_TOKEN + "=" + tokenCon("jti-actor"));

        filtro().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        Actor actor = (Actor) request.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ACTOR);
        assertNotNull(actor, "Sin actor los controllers no pueden autorizar");
        assertEquals(42L, actor.getUsuarioId());
        assertEquals("FARMACEUTICO", actor.getRol(), "El rol se normaliza sin el prefijo ROLE_");
    }

    @Test
    void unTokenEmitidoAntesDelClaimUidResuelveElIdPorCorreo() throws Exception {
        // Tokens ya emitidos: el id no viaja, se localiza por correo (clave natural de usuarios)
        when(usuarioOutputPort.buscarPorEmail("farmaceutico.demo@example.com"))
                .thenReturn(Optional.of(Usuario.builder().id(99L).email("farmaceutico.demo@example.com").build()));
        String tokenAntiguo = Jwts.builder()
                .id("jti-sin-uid")
                .subject("farmaceutico.demo@example.com")
                .claim("rol", "ROLE_TECNICA")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(SECRET_KEY, Jwts.SIG.HS256)
                .compact();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Cookie", JwtAuthenticationFilter.COOKIE_TOKEN + "=" + tokenAntiguo);

        filtro().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        Actor actor = (Actor) request.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ACTOR);
        assertNotNull(actor);
        assertEquals(99L, actor.getUsuarioId());
        assertEquals("TECNICA", actor.getRol());
    }
}