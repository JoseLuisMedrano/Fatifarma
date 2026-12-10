package com.farmacia.fatifarma.venta.domain.service;

import com.farmacia.fatifarma.seguridad.domain.model.AccesoDenegadoException;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.domain.model.Rol;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.shared.validation.DocumentoPeruano;
import com.farmacia.fatifarma.venta.domain.model.EtapaVenta;
import com.farmacia.fatifarma.venta.domain.model.Receta;
import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.ports.in.VentasInputPort;
import com.farmacia.fatifarma.venta.ports.out.VentasOutputPort;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.Consumer;

public class VentasUseCase implements VentasInputPort {

    private final VentasOutputPort ventasOutputPort;
    private static final Consumer<EtapaVenta> SIN_REGISTRO_DE_ETAPAS = etapa -> { };

    // Inyección por constructor pura (sin anotaciones del framework para mantener el dominio aislado)
    public VentasUseCase(VentasOutputPort ventasOutputPort) {
        this.ventasOutputPort = ventasOutputPort;
    }

    @Override
    public Venta registrarVenta(Venta venta, Actor actor) {
        return registrarVenta(venta, actor, SIN_REGISTRO_DE_ETAPAS);
    }

    @Override
    public Venta registrarVenta(Venta venta, Actor actor, Consumer<EtapaVenta> registrarEtapa) {
        Consumer<EtapaVenta> etapa = registrarEtapa == null ? SIN_REGISTRO_DE_ETAPAS : registrarEtapa;
        exigirActor(actor);
        if (venta == null) {
            throw new IllegalArgumentException("La venta es obligatoria.");
        }
        // La venta se atribuye al usuario autenticado. El id que llegue en el cuerpo de la
        // peticion se descarta: si no, cualquiera podria registrar ventas en nombre de otro.
        venta.setUsuario(Usuario.builder()
                .id(actor.getUsuarioId())
                .email(actor.getEmail())
                .rol(Rol.builder().nombrerol(Actor.normalizarRol(actor.getRol())).build())
                .build());

        if (venta == null || venta.getUsuario() == null || venta.getUsuario().getId() == null
                || venta.getSucursal() == null || venta.getSucursal().getId() == null) {
            throw new IllegalArgumentException("La venta requiere un usuario y una sucursal válidos.");
        }
        if (venta.getCliente() == null || textoVacio(venta.getCliente().getTipoDocumento())
                || textoVacio(venta.getCliente().getNumeroDocumento()) || textoVacio(venta.getCliente().getNombreCompleto())) {
            throw new IllegalArgumentException("Completa el tipo y número de documento y el nombre del cliente.");
        }
        venta.getCliente().setTipoDocumento(venta.getCliente().getTipoDocumento().trim().toUpperCase());
        venta.getCliente().setNumeroDocumento(venta.getCliente().getNumeroDocumento().trim());
        validarDocumentoCliente(
                venta.getCliente().getTipoDocumento(),
                venta.getCliente().getNumeroDocumento());
        if (venta.getComprobante() == null || textoVacio(venta.getComprobante().getTipoComprobante())
                || textoVacio(venta.getComprobante().getSerieNumero())) {
            throw new IllegalArgumentException("La venta requiere un comprobante y una serie válidos.");
        }
        if (!"BOLETA".equalsIgnoreCase(venta.getComprobante().getTipoComprobante())
                && !"FACTURA".equalsIgnoreCase(venta.getComprobante().getTipoComprobante())) {
            throw new IllegalArgumentException("El comprobante debe ser boleta o factura.");
        }
        if (!"SIN_RECETA".equalsIgnoreCase(venta.getTipoVenta())
                && !"CON_RECETA".equalsIgnoreCase(venta.getTipoVenta())) {
            throw new IllegalArgumentException("Selecciona venta libre o venta con receta.");
        }
        // Primero la presencia y luego el valor: sin esto, un metodo de pago nulo exploited
        // toUpperCase() y la peticion terminaba en error 500 en lugar de 400.
        if (textoVacio(venta.getMetodoPago()) || textoVacio(venta.getTipoVenta())) {
            throw new IllegalArgumentException("Selecciona el tipo de venta y el método de pago.");
        }
        if (!List.of("EFECTIVO", "YAPE", "TARJETA", "TRANSFERENCIA").contains(venta.getMetodoPago().toUpperCase())) {
            throw new IllegalArgumentException("Selecciona un método de pago válido.");
        }
        exigirLongitud(venta.getComprobante().getSerieNumero(), 50, "El número de serie del comprobante");
        if ("FACTURA".equalsIgnoreCase(venta.getComprobante().getTipoComprobante())
                && (venta.getComprobante().getRucFactura() == null || !DocumentoPeruano.esRucValido(venta.getComprobante().getRucFactura())
                || textoVacio(venta.getComprobante().getRazonSocialFactura()))) {
            throw new IllegalArgumentException("La factura requiere un RUC válido de 11 dígitos y razón social.");
        }
        if (venta.getComprobante().getRazonSocialFactura() != null) {
            exigirLongitud(venta.getComprobante().getRazonSocialFactura(), 255, "La razón social de la factura");
        }
        exigirLongitud(venta.getCliente().getTipoDocumento(), 20, "El tipo de documento del cliente");
        exigirLongitud(venta.getCliente().getNumeroDocumento(), 20, "El número de documento del cliente");
        exigirLongitud(venta.getCliente().getNombreCompleto(), 255, "El nombre del cliente");

        // 1. Establecer marca de tiempo de la transacción
        venta.setFechaVenta(LocalDateTime.now());

        // 2. Control Regulatorio de Medicamentos (HU15)
        if ("CON_RECETA".equalsIgnoreCase(venta.getTipoVenta())) {
            if (venta.getReceta() == null) {
                throw new IllegalArgumentException("Error: Este tipo de venta exige una receta médica validada.");
            }

            Receta receta = venta.getReceta();
            receta.setFechaRegistroSistema(LocalDateTime.now()); // Sella el registro forense en el sistema
            if (textoVacio(receta.getRecetaNumero()) || textoVacio(receta.getMedicoNombre())
                    || textoVacio(receta.getTipoColegiatura()) || textoVacio(receta.getMedicoColegiatura())
                    || receta.getFechaEmision() == null) {
                throw new IllegalArgumentException("La receta requiere número, médico, colegiatura y fecha de emisión.");
            }
            exigirLongitud(receta.getRecetaNumero(), 100, "El número de receta");
            exigirLongitud(receta.getMedicoNombre(), 150, "El nombre del médico");
            exigirLongitud(receta.getMedicoColegiatura(), 50, "La colegiatura del médico");
            exigirLongitud(receta.getTipoColegiatura(), 10, "El tipo de colegiatura");
            if (!"CMP".equalsIgnoreCase(receta.getTipoColegiatura()) && !"COP".equalsIgnoreCase(receta.getTipoColegiatura())) {
                throw new IllegalArgumentException("La colegiatura médica debe ser CMP o COP.");
            }

            // Flexibilidad 3NF: Si el odontólogo (COP) o médico (CMP) no define vigencia, se omite el control de caducidad
            if (receta.getFechaVigencia() != null && receta.getFechaVigencia().isBefore(LocalDate.now())) {
                throw new IllegalStateException("Error: La receta médica presentada ya se encuentra expirada.");
            }
        } else {
            venta.setReceta(null); // Evita inyectar basura si es una venta regular libre
        }

        // 3. Control Contable e Inmutabilidad de precios
        if (venta.getDetalles() == null || venta.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("No se puede procesar una venta sin productos en el carrito.");
        }

        venta.getDetalles().forEach(detalle -> {
            if (detalle.getLoteId() == null || textoVacio(detalle.getProductoNombre())
                    || detalle.getCantidad() == null || detalle.getCantidad() <= 0
                    || textoVacio(detalle.getPresentacionVenta())
                    || detalle.getUnidadesPorPresentacion() == null || detalle.getUnidadesPorPresentacion() <= 0) {
                throw new IllegalArgumentException("Cada producto requiere lote, presentación, cantidad y precio válidos.");
            }
            exigirLongitud(detalle.getPresentacionVenta(), 20, "La presentación vendida");
            exigirLongitud(detalle.getProductoNombre(), 255, "El nombre del producto");
            String presentacion = detalle.getPresentacionVenta().trim().toUpperCase();
            detalle.setPresentacionVenta(presentacion);
            BigDecimal precioConfigurado = ventasOutputPort.precioPorPresentacion(
                            detalle.getLoteId(), presentacion)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El lote no tiene un precio configurado para la presentación "
                                    + detalle.getPresentacionVenta() + "."));
            if (precioConfigurado.signum() < 0) {
                throw new IllegalStateException("El lote tiene un precio configurado no válido.");
            }
            detalle.setPrecioUnitario(precioConfigurado.setScale(2, RoundingMode.UNNECESSARY));
        });

        BigDecimal sumaTotal = venta.getDetalles().stream()
                .map(d -> d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.UNNECESSARY);
        venta.setTotal(sumaTotal);

        // 4. Sellar la fecha del comprobante emitido (Boleta o Factura)
        if (venta.getComprobante() != null) {
            venta.getComprobante().setFechaEmision(venta.getFechaVenta());
        }

        etapa.accept(EtapaVenta.VALIDACION_NEGOCIO_COMPLETADA);

        // 5. Delegar el almacenamiento persistente al puerto de salida
        if (etapa == SIN_REGISTRO_DE_ETAPAS) {
            return ventasOutputPort.guardar(venta);
        }
        return ventasOutputPort.guardar(venta, etapa);
    }

    @Override
    public Venta buscarVentaPorId(Long id, Actor actor) {
        exigirActor(actor);
        if (id == null) {
            throw new IllegalArgumentException("El ID de búsqueda no puede ser nulo.");
        }
        Venta venta = ventasOutputPort.buscarPorId(id);
        if (venta == null) {
            return null;
        }
        // El propietario ve cualquier venta; el resto, solo la suya. Cuando no le corresponde
        // se devuelve null y el controller responde 404, sin confirmar si el registro existe.
        if (actor.esPropietario() || actor.esDueñoDe(venta.getUsuario() != null ? venta.getUsuario().getId() : null)) {
            return venta;
        }
        return null;
    }

    @Override
    public List<Venta> listarHistorialVentas(Actor actor) {
        exigirActor(actor);
        if (actor.esPropietario()) {
            return ventasOutputPort.obtenerTodas();
        }
        return ventasOutputPort.obtenerPorUsuario(actor.getUsuarioId());
    }

    @Override
    public Venta adjuntarCopiaReceta(Long ventaId, String base64, Actor actor) {
        exigirActor(actor);
        if (ventaId == null) {
            throw new IllegalArgumentException("El ID de la venta no puede ser nulo.");
        }
        if (textoVacio(base64)) {
            throw new IllegalArgumentException("La copia de la receta no puede estar vacía.");
        }
        Venta venta = ventasOutputPort.buscarPorId(ventaId);
        if (venta == null) {
            return null;
        }
        // Control contra IDOR: solo el propietario o quien registro la venta
        // pueden adjuntar la copia. Cualquier otro actor recibe 403.
        if (!(actor.esPropietario() || actor.esDueñoDe(venta.getUsuario() != null ? venta.getUsuario().getId() : null))) {
            throw new AccesoDenegadoException("No puede modificar la receta de una venta ajena.");
        }
        if (venta.getReceta() == null) {
            throw new IllegalArgumentException("La venta seleccionada no tiene receta asociada.");
        }
        return ventasOutputPort.adjuntarCopiaReceta(ventaId, base64);
    }

    private void exigirActor(Actor actor) {
        if (actor == null || actor.getUsuarioId() == null) {
            throw new AccesoDenegadoException("No hay una sesion autenticada para esta operacion.");
        }
    }

    private boolean textoVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private void validarDocumentoCliente(String tipoDocumento, String numeroDocumento) {
        String tipo = tipoDocumento == null ? "" : tipoDocumento.trim().toUpperCase();
        String numero = numeroDocumento == null ? "" : numeroDocumento.trim();
        if ("DNI".equals(tipo)) {
            if (!DocumentoPeruano.esDniValido(numero)) {
                throw new IllegalArgumentException("El DNI debe contener exactamente 8 dígitos.");
            }
        } else if ("RUC".equals(tipo)) {
            if (!DocumentoPeruano.esRucValido(numero)) {
                throw new IllegalArgumentException("El RUC no es válido; revisa sus 11 dígitos.");
            }
        } else if ("CE".equals(tipo)) {
            if (!DocumentoPeruano.esCarnetExtranjeriaValido(numero)) {
                throw new IllegalArgumentException("El carné de extranjería debe tener entre 9 y 12 caracteres alfanuméricos.");
            }
        } else {
            throw new IllegalArgumentException("El tipo de documento debe ser DNI, RUC o CE.");
        }
    }

    /**
     * Las columnas de MySQL tienen ancho fijo: sin este limite, un texto enorme llegaba al
     * INSERT y devolvia un 500 con el mensaje del servidor en lugar de un 400 de validacion.
     */
    private void exigirLongitud(String valor, int maximo, String campo) {
        if (valor != null && valor.length() > maximo) {
            throw new IllegalArgumentException(campo + " no puede superar los " + maximo + " caracteres.");
        }
    }
}
