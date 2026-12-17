package com.example.unla.grupo7.controllers.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.unla.grupo7.dtos.FestivalRequestDTO;
import com.example.unla.grupo7.dtos.FestivalResponseDTO;
import com.example.unla.grupo7.entities.Festival;
import com.example.unla.grupo7.repositories.IFestivalRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/festivales")
@Tag(
    name = "Festivales",
    description = "Operaciones REST para consultar y registrar festivales"
)
public class FestivalRestController {

    private final IFestivalRepository festivalRepository;

    public FestivalRestController(IFestivalRepository festivalRepository) {
        this.festivalRepository = festivalRepository;
    }

    // GET: consultar festivales con filtros opcionales
    @GetMapping
    @Operation(
        summary = "Consultar festivales",
        description = "Permite consultar festivales usando filtros opcionales por nombre, temporada y estado."
    )
    public List<FestivalResponseDTO> listarFestivales(

            @Parameter(description = "Parte del nombre del festival")
            @RequestParam(required = false) String nombre,

            @Parameter(description = "Temporada, por ejemplo Invierno")
            @RequestParam(required = false) String temporada,

            @Parameter(description = "Estado activo del festival")
            @RequestParam(required = false) Boolean activo) {

        return festivalRepository
                .buscarConFiltros(vacioANull(nombre), vacioANull(temporada), activo)
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // POST: registrar un festival
    @PostMapping
    @Operation(
        summary = "Registrar un festival",
        description = "Registra un nuevo festival. La fecha de fin no puede ser anterior a la de inicio."
    )
    public ResponseEntity<FestivalResponseDTO> registrarFestival(
            @Valid @RequestBody FestivalRequestDTO dto) {

        if (dto.getFechaFin().isBefore(dto.getFechaInicio())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fecha de fin no puede ser anterior a la fecha de inicio"
            );
        }

        Festival festival = new Festival();
        festival.setNombre(dto.getNombre().trim());
        festival.setTemporada(dto.getTemporada().trim());
        festival.setFechaInicio(dto.getFechaInicio());
        festival.setFechaFin(dto.getFechaFin());
        festival.setActivo(true);

        Festival guardado = festivalRepository.save(festival);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirADTO(guardado));
    }

    // Convierte un texto vacío en null para que el filtro se ignore
    private String vacioANull(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }

    // Convierte una entidad en un DTO de respuesta
    private FestivalResponseDTO convertirADTO(Festival festival) {

        FestivalResponseDTO dto = new FestivalResponseDTO();

        dto.setIdFestival(festival.getIdFestival());
        dto.setNombre(festival.getNombre());
        dto.setTemporada(festival.getTemporada());
        dto.setFechaInicio(festival.getFechaInicio());
        dto.setFechaFin(festival.getFechaFin());
        dto.setActivo(festival.isActivo());

        return dto;
    }
}