package com.example.unla.grupo7.controllers.api;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.unla.grupo7.dtos.CredencialesGeneradasDTO;
import com.example.unla.grupo7.dtos.RegistroUnidadDTO;
import com.example.unla.grupo7.dtos.UnidadDeVentaResponseDTO;
import com.example.unla.grupo7.entities.FoodTruck;
import com.example.unla.grupo7.entities.PuestoDesarmable;
import com.example.unla.grupo7.entities.UnidadDeVenta;
import com.example.unla.grupo7.repositories.IUnidadDeVentaRepository;
import com.example.unla.grupo7.services.IRegistroService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/unidades")
@Tag(
    name = "Unidades de Venta",
    description = "Operaciones REST para consultar y registrar unidades de venta"
)
public class UnidadDeVentaRestController {

    private final IUnidadDeVentaRepository unidadDeVentaRepository;
    private final IRegistroService registroService;

    public UnidadDeVentaRestController(
            IUnidadDeVentaRepository unidadDeVentaRepository,
            IRegistroService registroService) {

        this.unidadDeVentaRepository = unidadDeVentaRepository;
        this.registroService = registroService;
    }

    // GET: consultar unidades de venta con filtros opcionales
    @GetMapping
    @Operation(
        summary = "Consultar unidades de venta",
        description = "Permite consultar unidades utilizando filtros opcionales por festival, tipo y estado."
    )
    public List<UnidadDeVentaResponseDTO> listarUnidades(

            @Parameter(description = "ID del festival")
            @RequestParam(required = false) Long festivalId,

            @Parameter(description = "Tipo: FOOD_TRUCK o PUESTO")
            @RequestParam(required = false) String tipo,

            @Parameter(description = "Estado activo de la unidad")
            @RequestParam(required = false) Boolean activo) {

        if (tipo != null) {
            tipo = tipo.trim().toUpperCase(Locale.ROOT);

            if (!tipo.equals("FOOD_TRUCK") && !tipo.equals("PUESTO")) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El tipo debe ser FOOD_TRUCK o PUESTO"
                );
            }
        }

        return unidadDeVentaRepository
                .buscarConFiltros(festivalId, tipo, activo)
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // POST: registrar una unidad de venta
    @PostMapping
    @Operation(
        summary = "Registrar una unidad de venta",
        description = "Registra una nueva unidad de venta y genera las credenciales de su responsable."
    )
    public ResponseEntity<CredencialesGeneradasDTO> registrarUnidad(
            @Valid @RequestBody RegistroUnidadDTO dto) {

        CredencialesGeneradasDTO credenciales =
                registroService.registrar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(credenciales);
    }

    // Convierte una entidad en un DTO de respuesta
    private UnidadDeVentaResponseDTO convertirADTO(UnidadDeVenta unidad) {

        UnidadDeVentaResponseDTO dto = new UnidadDeVentaResponseDTO();

        dto.setIdUnidadDeVenta(unidad.getIdUnidadDeVenta());
        dto.setNombreComercial(unidad.getNombreComercial());
        dto.setSuperficie(unidad.getSuperficie());
        dto.setCodigo(unidad.getCodigo());
        dto.setActivo(unidad.isActivo());
        dto.setRecaudacion(unidad.getRecaudacion());

        if (unidad.getFestival() != null) {
            dto.setFestivalId(
                unidad.getFestival().getIdFestival()
            );
        }

        if (unidad instanceof FoodTruck foodTruck) {

            dto.setTipo("FOOD_TRUCK");
            dto.setPatente(foodTruck.getPatente());
            dto.setRequiereElectricidad(
                foodTruck.isRequiereElectricidad()
            );

        } else if (unidad instanceof PuestoDesarmable puesto) {

            dto.setTipo("PUESTO");
            dto.setCantidadCarpas(puesto.getCantidadCarpas());
            dto.setTiempoMontaje(puesto.getTiempoMontaje());
        }

        return dto;
    }
}
