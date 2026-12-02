package com.example.Escolar.Dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MotivoCambioDocenteRequest(
        @NotBlank String nombre,
        // Ya no se usan (el cambio no tiene tipo): opcionales; se guardan en "sí".
        Boolean aplicaTemporal,
        Boolean aplicaDefinitivo
) {
}
