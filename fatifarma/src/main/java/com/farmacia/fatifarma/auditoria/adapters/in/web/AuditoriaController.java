package com.farmacia.fatifarma.auditoria.adapters.in.web;

import com.farmacia.fatifarma.auditoria.adapters.out.persistence.RegistroAuditoriaEntity;
import com.farmacia.fatifarma.auditoria.application.AuditoriaService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auditoria")
public class AuditoriaController {
    private final AuditoriaService auditoriaService;

    public AuditoriaController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @GetMapping
    public ResponseEntity<List<RegistroAuditoriaEntity>> listar(
            @RequestParam(defaultValue = "100") int limite) {
        return ResponseEntity.ok(auditoriaService.listar(limite));
    }
}
