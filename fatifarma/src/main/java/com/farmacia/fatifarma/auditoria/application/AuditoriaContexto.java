package com.farmacia.fatifarma.auditoria.application;

import com.farmacia.fatifarma.venta.domain.model.EtapaVenta;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class AuditoriaContexto {
    private static final String ATRIBUTO_CONTEXTO = "fatifarma.auditoria.contexto";

    private String tipoComprobante;
    private Long referenciaId;
    private final List<Evento> eventos = new ArrayList<>();

    private AuditoriaContexto() {
    }

    public static void tipoComprobante(HttpServletRequest request, String tipo) {
        contexto(request).tipoComprobante = tipo;
    }

    public static void referenciaId(HttpServletRequest request, Long referenciaId) {
        contexto(request).referenciaId = referenciaId;
    }

    public static void registrarEtapa(HttpServletRequest request, EtapaVenta etapa, String resultado) {
        contexto(request).eventos.add(new Evento(etapa.name(), resultado, LocalDateTime.now()));
    }

    public static AuditoriaContexto obtener(HttpServletRequest request) {
        return contexto(request);
    }

    public String getTipoComprobante() {
        return tipoComprobante;
    }

    public Long getReferenciaId() {
        return referenciaId;
    }

    public List<Evento> getEventos() {
        return List.copyOf(eventos);
    }

    private static AuditoriaContexto contexto(HttpServletRequest request) {
        Object valor = request.getAttribute(ATRIBUTO_CONTEXTO);
        if (valor instanceof AuditoriaContexto contexto) {
            return contexto;
        }
        AuditoriaContexto contexto = new AuditoriaContexto();
        request.setAttribute(ATRIBUTO_CONTEXTO, contexto);
        return contexto;
    }

    public record Evento(String etapa, String resultado, LocalDateTime fechaHora) {
    }
}
