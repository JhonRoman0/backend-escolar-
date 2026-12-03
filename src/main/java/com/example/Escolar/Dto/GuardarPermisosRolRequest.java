package com.example.Escolar.Dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Estado completo de los permisos de un rol: lo que no venga aquí se le quita. */
@Getter
@Setter
public class GuardarPermisosRolRequest {

    @NotNull(message = "La lista de permisos es obligatoria")
    @Valid
    private List<Item> permisos = new ArrayList<>();

    @Getter
    @Setter
    public static class Item {
        @NotNull(message = "El permiso es obligatorio")
        private Integer idPermiso;
        private List<String> acciones = new ArrayList<>();
    }
}
