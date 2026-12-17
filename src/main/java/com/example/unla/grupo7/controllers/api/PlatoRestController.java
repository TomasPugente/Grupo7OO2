package com.example.unla.grupo7.controllers.api;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import com.example.unla.grupo7.dtos.PlatoDTO;
import com.example.unla.grupo7.entities.Plato;
import com.example.unla.grupo7.entities.UnidadDeVenta;
import com.example.unla.grupo7.repositories.IUnidadDeVentaRepository;
import com.example.unla.grupo7.repositories.IplatoRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/platos")
@Tag(
    name = "Platos",
    description = "Operaciones REST para consultar y registrar platos"
)
public class PlatoRestController {

    private final IplatoRepository platoRepository;
    private final IUnidadDeVentaRepository unidadDeVentaRepository;

    public PlatoRestController(
            IplatoRepository platoRepository,
            IUnidadDeVentaRepository unidadDeVentaRepository) {

        this.platoRepository = platoRepository;
        this.unidadDeVentaRepository = unidadDeVentaRepository;
    }

    // GET: consultar platos con filtros opcionales
    @GetMapping
    @Operation(
        summary = "Consultar platos",
        description = "Devuelve los platos que cumplen todos los filtros cargados. "
                + "Los filtros vacíos no se aplican. Por defecto no se devuelven los platos eliminados lógicamente."
    )
    public List<PlatoDTO> listarPlatos(

            @Parameter(description = "ID de la unidad de venta")
            @RequestParam(required = false) Long unidadDeVentaId,

            @Parameter(description = "Texto contenido en el nombre (sin distinguir mayúsculas)")
            @RequestParam(required = false) String nombre,

            @Parameter(description = "Precio de venta mínimo")
            @RequestParam(required = false) BigDecimal precioMin,

            @Parameter(description = "Precio de venta máximo")
            @RequestParam(required = false) BigDecimal precioMax,

            @Parameter(description = "true: platos vigentes, false: eliminados, vacío: todos")
            @RequestParam(required = false, defaultValue = "true") Boolean activo) {

        if (precioMin != null && precioMax != null && precioMin.compareTo(precioMax) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El precio mínimo no puede ser mayor al precio máximo"
            );
        }

        String nombreNormalizado = (nombre == null || nombre.isBlank()) ? null : nombre.trim();

        return platoRepository
                .buscarConFiltros(unidadDeVentaId, nombreNormalizado, precioMin, precioMax, activo)
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // POST: registrar un plato
    @PostMapping
    @Operation(
        summary = "Registrar un plato",
        description = "Crea un plato vigente en la unidad de venta indicada. "
                + "No permite repetir el nombre dentro de la misma unidad."
    )
    public ResponseEntity<PlatoDTO> registrarPlato(

            @Parameter(description = "ID de la unidad de venta a la que pertenece el plato", required = true)
            @RequestParam Long unidadDeVentaId,

            @Valid @RequestBody PlatoDTO dto) {

        UnidadDeVenta unidad = unidadDeVentaRepository.findById(unidadDeVentaId)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No existe la unidad de venta con id " + unidadDeVentaId
                ));

        String nombre = dto.getNombre().trim();

        if (!platoRepository
                .findByUnidadDeVenta_IdUnidadDeVentaAndNombreIgnoreCase(
                        unidad.getIdUnidadDeVenta(), nombre)
                .isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe un plato con el nombre '" + nombre + "' en esa unidad"
            );
        }

        Plato plato = new Plato();
        plato.setNombre(nombre);
        plato.setPrecioVenta(dto.getPrecioVenta());
        plato.setCostoProduccion(dto.getCostoProduccion());
        plato.setActivo(true);
        plato.setUnidadDeVenta(unidad);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirADTO(platoRepository.save(plato)));
    }

    // Convierte una entidad en un DTO de respuesta (reutiliza PlatoDTO)
    private PlatoDTO convertirADTO(Plato plato) {
        return new PlatoDTO(
                plato.getId(),
                plato.getNombre(),
                plato.getPrecioVenta(),
                plato.getCostoProduccion());
    }

    // Manejo de errores propio de la API: responde JSON sin pasar por /error
    // (que está protegido por Spring Security y devolvería 401/403 a un cliente anónimo).
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> manejarEstado(ResponseStatusException e) {
        return cuerpoError(HttpStatus.valueOf(e.getStatusCode().value()), e.getReason());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarValidacion(MethodArgumentNotValidException e) {
        String detalle = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Datos inválidos");
        return cuerpoError(HttpStatus.BAD_REQUEST, detalle);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> manejarTipo(MethodArgumentTypeMismatchException e) {
        return cuerpoError(HttpStatus.BAD_REQUEST,
                "El parámetro '" + e.getName() + "' tiene un valor inválido");
    }

    private ResponseEntity<Map<String, Object>> cuerpoError(HttpStatus status, String mensaje) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("status", status.value());
        cuerpo.put("error", status.getReasonPhrase());
        cuerpo.put("mensaje", mensaje);
        return ResponseEntity.status(status).body(cuerpo);
    }
}