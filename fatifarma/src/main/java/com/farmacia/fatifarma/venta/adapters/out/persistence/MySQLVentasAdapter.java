package com.farmacia.fatifarma.venta.adapters.out.persistence;

import com.farmacia.fatifarma.inventario.adapters.persistence.LoteEntity;
import com.farmacia.fatifarma.inventario.adapters.persistence.SpringDataLoteRepository;
import com.farmacia.fatifarma.inventario.adapters.persistence.SpringDataSucursalRepository;
import com.farmacia.fatifarma.inventario.adapters.persistence.SucursalEntity;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.seguridad.adapters.out.persistence.SpringDataUsuarioRepository;
import com.farmacia.fatifarma.seguridad.adapters.out.persistence.UsuarioEntity;
import com.farmacia.fatifarma.seguridad.domain.model.Rol;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.venta.domain.model.Cliente;
import com.farmacia.fatifarma.venta.domain.model.Comprobante;
import com.farmacia.fatifarma.venta.domain.model.DetalleVenta;
import com.farmacia.fatifarma.venta.domain.model.EtapaVenta;
import com.farmacia.fatifarma.venta.domain.model.Receta;
import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.ports.out.VentasOutputPort;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Component
public class MySQLVentasAdapter implements VentasOutputPort{
    private static final String TIPO_BOLETA = "BOLETA";
    private static final String TIPO_FACTURA = "FACTURA";
    private static final String PRESENTACION_UNIDAD = "UNIDAD";
    private static final String PRESENTACION_BLISTER = "BLISTER";
    private static final String PRESENTACION_CAJA = "CAJA";

    private final SpringDataVentaRepository springDataVentaRepository;
    private final SpringDataClienteRepository clienteRepository;
    private final SpringDataLoteRepository loteRepository;
    private final SpringDataMedicoRepository medicoRepository;
    private final SpringDataSucursalRepository sucursalRepository;
    private final SpringDataUsuarioRepository usuarioRepository;
    private final EntityManager entityManager;

    // Inyección de dependencias por constructor obligatoria
    public MySQLVentasAdapter(SpringDataVentaRepository springDataVentaRepository,
                              SpringDataClienteRepository clienteRepository,
                              SpringDataLoteRepository loteRepository,
                              SpringDataMedicoRepository medicoRepository,
                              SpringDataSucursalRepository sucursalRepository,
                              SpringDataUsuarioRepository usuarioRepository,
                              EntityManager entityManager) {
        this.springDataVentaRepository = springDataVentaRepository;
        this.clienteRepository = clienteRepository;
        this.loteRepository = loteRepository;
        this.medicoRepository = medicoRepository;
        this.sucursalRepository = sucursalRepository;
        this.usuarioRepository = usuarioRepository;
        this.entityManager = entityManager;
    }

    /**
     * Cada comprobante se guarda junto a su tabla de detalle: la factura con el RUC y la
     * razon social del emisor, la boleta sin datos propios. El detalle se inserta despues
     * del comprobante porque su clave primaria es el id de ese comprobante, y se usa
     * persist porque el id ya viene asignado en lugar de generarlo la base.
     */
    private void guardarDetalle(ComprobanteEntity comprobante, Comprobante comprobanteDominio) {
        if (TIPO_FACTURA.equalsIgnoreCase(comprobanteDominio.getTipoComprobante())) {
            comprobante.setFactura(FacturaEntity.builder()
                    .comprobanteId(comprobante.getId())
                    .comprobante(comprobante)
                    .ruc(comprobanteDominio.getRucFactura().trim())
                    .razonSocial(comprobanteDominio.getRazonSocialFactura().trim())
                    .build());
            entityManager.persist(comprobante.getFactura());
        } else if (TIPO_BOLETA.equalsIgnoreCase(comprobanteDominio.getTipoComprobante())) {
            comprobante.setBoleta(BoletaEntity.builder()
                    .comprobanteId(comprobante.getId())
                    .comprobante(comprobante)
                    .build());
            entityManager.persist(comprobante.getBoleta());
        }
    }

    /**
     * El medico se identifica por su RNE cuando consta y, si no consta, por su identidad
     * completa (nombre, colegiatura y tipo), que es la clave candidata alternativa.
     */
    private MedicoEntity resolverMedico(Receta receta) {
        if (receta == null || textoVacio(receta.getMedicoNombre())) {
            return null;
        }
        String nombre = receta.getMedicoNombre().trim();
        String colegiatura = receta.getMedicoColegiatura() == null ? "" : receta.getMedicoColegiatura().trim();
        String tipo = receta.getTipoColegiatura() == null ? "" : receta.getTipoColegiatura().trim();
        String rne = textoVacio(receta.getMedicoRne()) ? null : receta.getMedicoRne().trim();
        Optional<MedicoEntity> existente = rne != null
                ? medicoRepository.findByRne(rne)
                : medicoRepository.findByNombreAndColegiaturaAndTipoColegiatura(nombre, colegiatura, tipo);
        return existente.orElseGet(() -> medicoRepository.save(MedicoEntity.builder()
                .rne(rne).nombre(nombre).colegiatura(colegiatura).tipoColegiatura(tipo).build()));
    }

    /**
     * El cliente se identifica por su numero de documento, que es su clave natural. Si ya
     * existe se reutiliza ese registro; si no, se da de alta. Sin esto la cabecera apuntaria
     * a un cliente que nunca se guarda y venta.cliente_id quedaria sin valor.
     */
    private ClienteEntity resolverCliente(Cliente cliente) {
        String numeroDocumento = cliente.getNumeroDocumento().trim();
        Optional<ClienteEntity> existente = clienteRepository.findByNumeroDocumento(numeroDocumento);
        if (existente.isPresent()) {
            return existente.get();
        }
        ClienteEntity nuevo = ClienteEntity.builder()
                .tipoDocumento(cliente.getTipoDocumento().trim())
                .numeroDocumento(numeroDocumento)
                .nombreCompleto(cliente.getNombreCompleto().trim())
                .build();
        entityManager.persist(nuevo);
        return nuevo;
    }

    private static boolean textoVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    /**
     * La cabecera de venta solo guarda sucursal_id, por lo que el nombre de la
     * sucursal se resuelve aqui al devolver la venta: sin esto el historial
     * mostraria la sucursal vacia.
     */
    private Venta conSucursal(Venta venta) {
        if (venta == null || venta.getSucursal() == null || venta.getSucursal().getId() == null) {
            return venta;
        }
        if (!textoVacio(venta.getSucursal().getNombreSucursal())) {
            return venta;
        }
        sucursalRepository.findById(venta.getSucursal().getId())
                .map(SucursalEntity::getNombreSucursal)
                .ifPresent(nombre -> {
                    Sucursal completa = new Sucursal();
                    completa.setId(venta.getSucursal().getId());
                    completa.setNombreSucursal(nombre);
                    venta.setSucursal(completa);
                });
        return venta;
    }

    private Venta conUsuario(Venta venta) {
        if (venta == null || venta.getUsuario() == null || venta.getUsuario().getId() == null) {
            return venta;
        }
        if (venta.getUsuario().getEmail() != null && !venta.getUsuario().getEmail().isBlank()) {
            return venta;
        }
        return usuarioRepository.findById(venta.getUsuario().getId())
                .map(u -> {
                    Usuario completo = new Usuario();
                    completo.setId(u.getId());
                    completo.setEmail(u.getEmail());
                    completo.setNombre(u.getNombre());
                    if (u.getRol() != null) {
                        Rol rol = new Rol();
                        rol.setNombrerol(u.getRol().getNombreRol());
                        completo.setRol(rol);
                    }
                    venta.setUsuario(completo);
                    return venta;
                })
                .orElse(venta);
    }

    @Override
    @Transactional
    public Venta guardar(Venta venta) {
        return guardar(venta, etapa -> { });
    }

    @Override
    @Transactional
    public Venta guardar(Venta venta, Consumer<EtapaVenta> registrarEtapa) {
        for (DetalleVenta detalle : venta.getDetalles()) {
            LoteEntity lote = loteRepository.findByIdForUpdate(detalle.getLoteId())
                    .orElseThrow(() -> new IllegalArgumentException("El lote seleccionado ya no existe."));
            Integer factorConfigurado = switch (detalle.getPresentacionVenta().toUpperCase()) {
                case PRESENTACION_UNIDAD -> 1;
                case PRESENTACION_BLISTER -> lote.getProducto().getUnidadesPorBlister();
                case PRESENTACION_CAJA -> lote.getProducto().getUnidadesPorCaja();
                default -> null;
            };
            if (factorConfigurado == null || !factorConfigurado.equals(detalle.getUnidadesPorPresentacion())) {
                throw new IllegalArgumentException("La equivalencia de la presentación no coincide con la configurada en el medicamento.");
            }
            int unidadesBase = Math.multiplyExact(detalle.getCantidad(), factorConfigurado);
            if (lote.getSucursal() == null || !lote.getSucursal().getId().equals(venta.getSucursal().getId())) {
                throw new IllegalArgumentException("El lote no pertenece a la sucursal seleccionada para la venta.");
            }
            if (lote.getFechaVencimiento() == null || lote.getFechaVencimiento().isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("No se puede vender el lote " + lote.getCodigoLote() + " porque está vencido.");
            }
            if (lote.getCantidad() < unidadesBase) {
                throw new IllegalArgumentException("Stock insuficiente en el lote " + lote.getCodigoLote() + ". Disponible: " + lote.getCantidad() + " unidades.");
            }
            lote.setCantidad(lote.getCantidad() - unidadesBase);
            detalle.setProductoNombre(lote.getProducto().getNombre());
            loteRepository.save(lote);
        }
        registrarEtapa.accept(EtapaVenta.STOCK_VALIDADO_Y_ACTUALIZADO);

        // 1. Traducir el objeto Domain Puro a una Entity de JPA
        VentaEntity entityAGuardar = Ventasmapper.toEntity(venta);

        // 2. Enlazar las referencias normalizadas: cliente y medico viven en sus propias tablas
        ClienteEntity clienteResuelto = resolverCliente(venta.getCliente());
        entityAGuardar.setCliente(clienteResuelto);
        if (entityAGuardar.getReceta() != null) {
            entityAGuardar.getReceta().setMedico(resolverMedico(venta.getReceta()));
            entityAGuardar.getReceta().setCliente(clienteResuelto);
        }

        // 3. Guardar la cabecera (Venta + Comprobante) y despues sus lineas de detalle:
        //    detalle_ventas.venta_id es obligatorio y solo existe cuando la venta ya tiene id
        VentaEntity entityGuardada = springDataVentaRepository.save(entityAGuardar);
        registrarEtapa.accept(EtapaVenta.VENTA_CABECERA_GUARDADA);
        for (DetalleVentaEntity detalle : entityGuardada.getDetalles()) {
            detalle.setVenta(entityGuardada);
            entityManager.persist(detalle);
        }
        registrarEtapa.accept(EtapaVenta.DETALLES_GUARDADOS);

        // 4. Con el id del comprobante ya escrito se guarda su detalle: facturas o boletas
        if (entityGuardada.getComprobante() != null) {
            guardarDetalle(entityGuardada.getComprobante(), venta.getComprobante());
            registrarEtapa.accept(EtapaVenta.COMPROBANTE_GUARDADO);
        }

        // 5. Traducir de vuelta el resultado a un objeto Domain Puro para el UseCase
        return conUsuario(conSucursal(Ventasmapper.toDomain(entityGuardada)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BigDecimal> precioPorPresentacion(Long loteId, String presentacion) {
        return loteRepository.findById(loteId).flatMap(lote -> {
            BigDecimal precio = switch (presentacion.toUpperCase()) {
                case PRESENTACION_UNIDAD -> lote.getPrecioVenta();
                case PRESENTACION_BLISTER -> lote.getPrecioBlister();
                case PRESENTACION_CAJA -> lote.getPrecioCaja();
                default -> null;
            };
            return Optional.ofNullable(precio);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Venta buscarPorId(Long id) {
        return springDataVentaRepository.findById(id)
                .map(v -> conUsuario(conSucursal(Ventasmapper.toDomain(v))))
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Venta> obtenerTodas() {
        return springDataVentaRepository.findAll().stream()
                .map(v -> conUsuario(conSucursal(Ventasmapper.toDomain(v))))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Venta> obtenerPorUsuario(Long usuarioId) {
        return springDataVentaRepository.findByUsuarioId(usuarioId).stream()
                .map(v -> conUsuario(conSucursal(Ventasmapper.toDomain(v))))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Venta adjuntarCopiaReceta(Long ventaId, String base64) {
        return springDataVentaRepository.findById(ventaId).map(entity -> {
            RecetaEntity receta = entity.getReceta();
            if (receta != null) {
                receta.setRecetaFotocopiadaBase64(base64);
            }
            return conUsuario(conSucursal(Ventasmapper.toDomain(springDataVentaRepository.save(entity))));
        }).orElse(null);
    }
}
