package com.example.unla.grupo7.controllers.api;

import java.math.BigDecimal;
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

import com.example.unla.grupo7.dtos.StaffDTO;
import com.example.unla.grupo7.dtos.StaffFormDTO;
import com.example.unla.grupo7.entities.Cajero;
import com.example.unla.grupo7.entities.Cocinero;
import com.example.unla.grupo7.entities.Staff;
import com.example.unla.grupo7.services.IStaffService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/staff")
@Tag(
    name = "Empleados (Staff)",
    description = "Operaciones REST para consultar y registrar empleados"
)
public class StaffRestController {

    private final IStaffService staffService;

    public StaffRestController(IStaffService staffService) {
        this.staffService = staffService;
    }

    // GET: consultar empleados con filtros opcionales
    @GetMapping
    @Operation(
        summary = "Consultar empleados",
        description = "Permite consultar empleados aplicando filtros opcionales por estado, "
                    + "unidad de venta, datos personales, rango de sueldo, turno (Cajero) "
                    + "o especialidad (Cocinero)."
    )
    public List<StaffDTO> listarEmpleados(

            @Parameter(description = "Estado activo del empleado (true o false)")
            @RequestParam(required = false) Boolean activo,

            @Parameter(description = "ID de la unidad de venta a la que pertenece el empleado")
            @RequestParam(required = false) Long idUnidadDeVenta,

            @Parameter(description = "Nombre (coincidencia parcial)")
            @RequestParam(required = false) String nombre,

            @Parameter(description = "Apellido (coincidencia parcial)")
            @RequestParam(required = false) String apellido,

            @Parameter(description = "DNI (coincidencia parcial)")
            @RequestParam(required = false) String dni,

            @Parameter(description = "Sueldo mínimo")
            @RequestParam(required = false) BigDecimal sueldoMinimo,

            @Parameter(description = "Sueldo máximo")
            @RequestParam(required = false) BigDecimal sueldoMaximo,

            @Parameter(description = "Turno (solo aplica a Cajero)")
            @RequestParam(required = false) String turno,

            @Parameter(description = "Especialidad (solo aplica a Cocinero)")
            @RequestParam(required = false) String especialidad) {

        if (sueldoMinimo != null && sueldoMaximo != null
                && sueldoMinimo.compareTo(sueldoMaximo) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El sueldo mínimo no puede ser mayor al sueldo máximo."
            );
        }

        return staffService.filtrar(
                activo,
                idUnidadDeVenta,
                nombre,
                apellido,
                dni,
                sueldoMinimo,
                sueldoMaximo,
                turno,
                especialidad)
            .stream()
            .map(this::convertirADTO)
            .toList();
    }

    // POST: registrar un empleado nuevo (Cajero o Cocinero)
    @PostMapping
    @Operation(
        summary = "Registrar un empleado",
        description = "Registra un empleado nuevo (Cajero o Cocinero), genera su cuenta de "
                    + "usuario y envía las credenciales por mail."
    )
    public ResponseEntity<StaffDTO> registrarEmpleado(
            @Valid @RequestBody StaffFormDTO dto) {

        try {
            staffService.alta(dto);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, ex.getMessage()
            );
        }

        Staff creado = staffService.filtrar(
                true, null, null, null,
                String.valueOf(dto.getDni()),
                null, null, null, null)
            .stream()
            .filter(s -> s.getDni() == dto.getDni())
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "El empleado fue dado de alta pero no se pudo recuperar."
            ));

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirADTO(creado));
    }

    // Convierte una entidad Staff en un DTO de respuesta.
    private StaffDTO convertirADTO(Staff staff) {

        StaffDTO dto = new StaffDTO();

        dto.setId(staff.getId());
        dto.setNombre(staff.getNombre());
        dto.setApellido(staff.getApellido());
        dto.setDni(staff.getDni());
        dto.setFechaNacimiento(staff.getFechaNacimiento());
        dto.setFechaIngreso(staff.getFechaIngreso());
        dto.setSueldo(staff.getSueldo());
        dto.setEmail(staff.getEmail());
        dto.setActivo(staff.isActivo());

        if (staff.getUnidadDeVenta() != null) {
            dto.setUnidadDeVentaId(
                staff.getUnidadDeVenta().getIdUnidadDeVenta()
            );
        }

        if (staff instanceof Cajero cajero) {
            dto.setTipo("CAJERO");
            dto.setTurno(cajero.getTurno());
        } else if (staff instanceof Cocinero cocinero) {
            dto.setTipo("COCINERO");
            dto.setEspecialidad(cocinero.getEspecialidad());
        }

        return dto;
    }
}
