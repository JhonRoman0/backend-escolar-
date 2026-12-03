package com.example.Escolar.Security;

/**
 * Por qué se cerraron las sesiones de un usuario (se guarda junto con version_token).
 * El frontend lo muestra en el aviso de cierre de sesión.
 */
public final class MotivoCierreSesion {

    /** Cambiaron los permisos de su rol (pantalla Accesos). */
    public static final String PERMISOS = "PERMISOS";
    /** Un administrador cambió los roles de su cuenta. */
    public static final String ROLES = "ROLES";
    /** El propio usuario cambió de rol en otra ventana o equipo. */
    public static final String CAMBIO_ROL = "CAMBIO_ROL";

    private MotivoCierreSesion() {
    }
}
