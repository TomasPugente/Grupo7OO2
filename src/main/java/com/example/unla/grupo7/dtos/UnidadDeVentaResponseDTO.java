
package com.example.unla.grupo7.dtos;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UnidadDeVentaResponseDTO {

    private long idUnidadDeVenta;
    private String nombreComercial;
    private double superficie;
    private String codigo;
    private boolean activo;
    private double recaudacion;

    private Long festivalId;
    private String tipo;

    // Datos específicos de FoodTruck
    private String patente;
    private Boolean requiereElectricidad;

    // Datos específicos de PuestoDesarmable
    private Integer cantidadCarpas;
    private Integer tiempoMontaje;
}
