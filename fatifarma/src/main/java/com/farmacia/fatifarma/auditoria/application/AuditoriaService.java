package com.farmacia.fatifarma.auditoria.application;

import com.farmacia.fatifarma.auditoria.adapters.out.persistence.RegistroAuditoriaEntity;
import com.farmacia.fatifarma.auditoria.adapters.out.persistence.RegistroAuditoriaRepository;
import com.farmacia.fatifarma.seguridad.adapters.out.security.JwtAuthenticationFilter;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.venta.domain.model.EtapaVenta;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditoriaService {
    private final RegistroAuditoriaRepository repository;

    public AuditoriaService(RegistroAuditoriaRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(HttpServletRequest request, HttpServletResponse response) {
        Actor actor = (Actor) request.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ACTOR);
        String contextPath = request.getContextPath();
        String recurso = request.getRequestURI().substring(contextPath.length());
        String agenteUsuario = request.getHeader("User-Agent");
        AuditoriaContexto contexto = AuditoriaContexto.obtener(request);
        List<AuditoriaContexto.Evento> eventos = contexto.getEventos();
        if (eventos.isEmpty()) {
            eventos = List.of(new AuditoriaContexto.Evento(
                    EtapaVenta.OPERACION_HTTP.name(),
                    response.getStatus() < 400 ? "COMPLETADO" : "ERROR",
                    LocalDateTime.now()));
        }

        for (AuditoriaContexto.Evento evento : eventos) {
            repository.save(RegistroAuditoriaEntity.builder()
                    .fechaHora(evento.fechaHora())
                    .actorId(actor == null ? null : actor.getUsuarioId())
                    .actorEmail(actor == null ? null : limitar(actor.getEmail(), 255))
                    .actorRol(actor == null ? null : limitar(actor.getRol(), 50))
                    .metodoHttp(request.getMethod())
                    .recurso(limitar(recurso, 500))
                    .etapa(limitar(evento.etapa(), 60))
                    .resultado(limitar(evento.resultado(), 20))
                    .tipoComprobante(limitar(contexto.getTipoComprobante(), 20))
                    .referenciaId(contexto.getReferenciaId())
                    .codigoRespuesta(response.getStatus())
                    .direccionIp(limitar(request.getRemoteAddr(), 45))
                    .agenteUsuario(agenteUsuario == null ? null : limitar(agenteUsuario, 500))
                    .build());
        }
    }

    @Transactional(readOnly = true)
    public List<RegistroAuditoriaEntity> listar(int limite) {
        if (limite < 1 || limite > 500) {
            throw new IllegalArgumentException("El límite debe estar entre 1 y 500.");
        }
        return repository.findAllByOrderByFechaHoraDesc(PageRequest.of(0, limite));
    }

    private String limitar(String valor, int maximo) {
        if (valor == null || valor.length() <= maximo) {
            return valor;
        }
        return valor.substring(0, maximo);
    }
}
