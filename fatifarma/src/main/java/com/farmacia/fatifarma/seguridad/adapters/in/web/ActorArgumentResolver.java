package com.farmacia.fatifarma.seguridad.adapters.in.web;

import com.farmacia.fatifarma.seguridad.adapters.out.security.JwtAuthenticationFilter;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.server.ResponseStatusException;

/**
 * Inyecta en el controller el Actor de la sesion validada. Los controllers nunca leen el
 * usuario del cuerpo de la peticion: reciben la identidad que el token firmo, que es la
 * unica que se usa para autorizar (control contra IDOR).
 */
@Component
public class ActorArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return Actor.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter,
                                  ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest,
                                  WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        Actor actor = request == null ? null : (Actor) request.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ACTOR);
        if (actor == null || actor.getUsuarioId() == null) {
            // Sin sesion valida no hay actor: la peticion no se procesa
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion no autenticada.");
        }
        return actor;
    }
}