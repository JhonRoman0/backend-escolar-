package com.example.Escolar.Service;

import com.example.Escolar.Dto.UsuarioRequest;
import com.example.Escolar.Dto.UsuarioResponse;
import com.example.Escolar.Exception.DocenteConAsignacionesException;
import com.example.Escolar.Exception.UsuarioConDependenciasException;
import com.example.Escolar.Exception.UsuarioReactivacionException;
import com.example.Escolar.Model.Acceso;
import com.example.Escolar.Model.Alumno;
import com.example.Escolar.Model.AlumnoApoderado;
import com.example.Escolar.Model.Apoderado;
import com.example.Escolar.Model.Docente;
import com.example.Escolar.Model.DocenteNivel;
import com.example.Escolar.Model.GradoAcademico;
import com.example.Escolar.Model.Nivel;
import com.example.Escolar.Model.Rol;
import com.example.Escolar.Model.TipoContrato;
import com.example.Escolar.Model.Usuario;
import com.example.Escolar.Model.UsuarioRol;
import com.example.Escolar.Repository.AccesoRepository;
import com.example.Escolar.Repository.AlumnoApoderadoRepository;
import com.example.Escolar.Repository.ApoderadoRepository;
import com.example.Escolar.Repository.DocenteNivelRepository;
import com.example.Escolar.Repository.DocenteRepository;
import com.example.Escolar.Repository.GradoAcademicoRepository;
import com.example.Escolar.Repository.NivelRepository;
import com.example.Escolar.Repository.RolRepository;
import com.example.Escolar.Repository.TipoContratoRepository;
import com.example.Escolar.Repository.UsuarioRepository;
import com.example.Escolar.Repository.UsuarioRolRepository;
import com.example.Escolar.Security.ConcesionesService;
import com.example.Escolar.Service.EmailService.TipoEnvioCredenciales;
import com.example.Escolar.Service.VigenciaService.EstadoVigencia;
import com.example.Escolar.Util.FechaColegio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuarioServiceTest {

    @Mock
    private ExclusividadDniService exclusividadDni;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private AccesoRepository accesoRepository;
    @Mock
    private RolRepository rolRepository;
    @Mock
    private UsuarioRolRepository usuarioRolRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private CloudinaryService cloudinaryService;
    @Mock
    private DocenteRepository docenteRepository;
    @Mock
    private DocenteNivelRepository docenteNivelRepository;
    @Mock
    private NivelRepository nivelRepository;
    @Mock
    private GradoAcademicoRepository gradoAcademicoRepository;
    @Mock
    private TipoContratoRepository tipoContratoRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private DocenteService docenteService;

    @Mock
    private ApoderadoRepository apoderadoRepository;

    @Mock
    private AlumnoApoderadoRepository alumnoApoderadoRepository;
    @Mock
    private VigenciaService vigenciaService;
    @Mock
    private ConcesionesService concesionesService;
    /** Por defecto actúa un ADMIN: los tests de Seguridad lo cambian. */
    @Mock
    private com.example.Escolar.Security.ActorSeguridad actorSeguridad;

    @InjectMocks
    private UsuarioService service;

    @BeforeEach
    void vigenciaPorDefecto() {
        when(actorSeguridad.esAdminOSistema()).thenReturn(true);
        when(vigenciaService.evaluar(any(), any())).thenReturn(EstadoVigencia.INDEFINIDA);
        when(vigenciaService.evaluar(any(), any(), any())).thenReturn(EstadoVigencia.INDEFINIDA);
        when(vigenciaService.esAdministrable(any(Usuario.class))).thenReturn(true);
    }

    private Acceso acceso(Long id) {
        Acceso acceso = new Acceso();
        acceso.setIdAcceso(id);
        return acceso;
    }

    private void stubAccesoRepository() {
        when(accesoRepository.findById(AccesoConstants.ACTIVO)).thenReturn(Optional.of(acceso(AccesoConstants.ACTIVO)));
        when(accesoRepository.findById(AccesoConstants.ELIMINADO)).thenReturn(Optional.of(acceso(AccesoConstants.ELIMINADO)));
    }

    private void stubValidacionesUnicas() {
        when(usuarioRepository.findByDocumentoIdentidadAndAccesoNot(anyString(), any(Acceso.class)))
                .thenReturn(Optional.empty());
        when(usuarioRepository.findByGmailAndAccesoNot(anyString(), any(Acceso.class)))
                .thenReturn(Optional.empty());
    }

    private void stubSaveYRolesActivos(Usuario usuario, Rol rol) {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(usuarioRepository.findByIdUsuarioAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(usuario));
        when(usuarioRolRepository.findByUsuarioIdUsuario(usuario.getIdUsuario()))
                .thenReturn(List.of(usuarioRol(usuario, rol)));
    }

    private Usuario usuario(Integer id, Long accesoId) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNombre("JHONATAN");
        u.setApellidoPat("GUEVARA");
        u.setApellidoMat("VASQUEZ");
        u.setCodigo("A20260001");
        u.setDocumentoIdentidad("76988609");
        u.setContraseña("hashPrevIa");
        u.setGmail("jhoanatanguevaravasquez@gmail.com");
        u.setCelular("999999999");
        u.setFechaNaci(LocalDate.of(2004, 11, 16));
        u.setFechaCreacion(LocalDate.of(2026, 1, 5));
        u.setFechaInicioVigencia(FechaColegio.hoy());
        u.setFechaFinVigencia(null);
        u.setVersionToken(0);
        u.setAcceso(acceso(accesoId));
        u.setIntentosFallidos(0);
        return u;
    }

    private Rol rol(Integer id, String nombre) {
        Rol rol = new Rol();
        rol.setIdRol(id);
        rol.setNombre(nombre);
        rol.setAcceso(acceso(AccesoConstants.ACTIVO));
        return rol;
    }

    private Docente docente(Integer id, Long accesoId) {
        Docente docente = new Docente();
        docente.setIdDocente(id);
        docente.setAcceso(acceso(accesoId));
        return docente;
    }

    private UsuarioRol usuarioRol(Usuario usuario, Rol rol) {
        UsuarioRol ur = new UsuarioRol();
        ur.setUsuario(usuario);
        ur.setRol(rol);
        ur.setFechaAsignacion(LocalDateTime.now());
        return ur;
    }

    private UsuarioRequest requestSinDocente() {
        UsuarioRequest r = new UsuarioRequest();
        r.setNombre("JHONATAN");
        r.setApellidoPat("GUEVARA");
        r.setApellidoMat("VASQUEZ");
        r.setDocumentoIdentidad("76988609");
        r.setGmail("jhoanatanguevaravasquez@gmail.com");
        r.setCelular("999999999");
        r.setFechaNaci(LocalDate.of(2004, 11, 16));
        r.setFechaInicioVigencia(FechaColegio.hoy());
        r.setRolIds(List.of(1));
        return r;
    }

    @Test
    void reactivarUsuariosEliminadosReutilizaFilaYCodigo() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario eliminado = usuario(2, AccesoConstants.ELIMINADO);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(eliminado));
        when(passwordEncoder.encode(anyString())).thenReturn("hashNueva");
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(1, "Administrador")));
        when(docenteRepository.findByUsuarioIdUsuario(2)).thenReturn(Optional.empty());
        stubSaveYRolesActivos(eliminado, rol(1, "Administrador"));

        UsuarioResponse response = service.reactivar(2, requestSinDocente());

        assertEquals(2, response.getIdUsuario());
        assertEquals("A20260001", response.getCodigo());
        assertEquals(AccesoConstants.ACTIVO, response.getAccesoId());
        assertEquals("Administrador", response.getNombreRol());
        assertEquals(AccesoConstants.ACTIVO, eliminado.getAcceso().getIdAcceso());
        assertEquals("hashNueva", eliminado.getContraseña());
    }

    @Test
    void reactivarUsuarioActivoLanzaIllegalArgument() {
        stubAccesoRepository();
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(activo));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.reactivar(1, requestSinDocente()));
        assertEquals("El usuario no esta eliminado y no requiere reactivacion", ex.getMessage());
    }

    @Test
    void crearConDniDeEliminadoLanzaUsuarioReactivacionExceptionConDatos() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario eliminado = usuario(2, AccesoConstants.ELIMINADO);
        when(usuarioRepository.findByDocumentoIdentidad("76988609")).thenReturn(Optional.of(eliminado));

        UsuarioReactivacionException ex = assertThrows(
                UsuarioReactivacionException.class,
                () -> service.create(requestSinDocente()));

        assertEquals(2, ex.getIdUsuario());
        assertEquals("JHONATAN GUEVARA VASQUEZ", ex.getNombre());
        assertEquals("A20260001", ex.getCodigo());
    }

    @Test
    void reactivarConDocenteActivoNoLoToca() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario eliminado = usuario(2, AccesoConstants.ELIMINADO);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(eliminado));
        when(passwordEncoder.encode(anyString())).thenReturn("hashNueva");
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(3, "Docente")));
        Docente docente = docente(1, AccesoConstants.ACTIVO);
        docente.setUsuario(eliminado);
        when(docenteRepository.findByUsuarioIdUsuario(2)).thenReturn(Optional.of(docente));
        stubSaveYRolesActivos(eliminado, rol(3, "Docente"));

        UsuarioRequest request = requestSinDocente();
        request.setRolIds(List.of(3));

        service.reactivar(2, request);

        verify(docenteRepository, never()).save(any(Docente.class));
        assertEquals(AccesoConstants.ACTIVO, docente.getAcceso().getIdAcceso());
    }

    @Test
    void reactivarConDocenteEliminadoLoReaplicaYSincronizaNiveles() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario eliminado = usuario(2, AccesoConstants.ELIMINADO);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(eliminado));
        when(passwordEncoder.encode(anyString())).thenReturn("hashNueva");
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(3, "Docente")));
        Docente docente = docente(1, AccesoConstants.ELIMINADO);
        docente.setUsuario(eliminado);
        when(docenteRepository.findByUsuarioIdUsuario(2)).thenReturn(Optional.of(docente));
        when(docenteRepository.save(any(Docente.class))).thenAnswer(inv -> inv.getArgument(0));
        stubSaveYRolesActivos(eliminado, rol(3, "Docente"));

        GradoAcademico grado = new GradoAcademico();
        grado.setIdGradoAcademico(2);
        TipoContrato tipoContrato = new TipoContrato();
        tipoContrato.setIdTipoContrato(1);
        Nivel nivel = new Nivel();
        nivel.setIdNivel(1);
        when(gradoAcademicoRepository.findByIdGradoAcademicoAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(grado));
        when(tipoContratoRepository.findByIdTipoContratoAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(tipoContrato));
        when(nivelRepository.findByIdNivelAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(nivel));

        UsuarioRequest request = requestSinDocente();
        request.setRolIds(List.of(3));
        request.setGradoAcademicoId(2);
        request.setTipoContratoId(1);
        request.setFechaContratacion(LocalDate.of(2026, 3, 1));
        request.setNiveles(List.of(1, 1));

        service.reactivar(2, request);

        assertEquals(AccesoConstants.ACTIVO, docente.getAcceso().getIdAcceso());
        assertEquals(LocalDate.of(2026, 3, 1), docente.getFechaContratacion());
        ArgumentCaptor<DocenteNivel> captor = ArgumentCaptor.forClass(DocenteNivel.class);
        verify(docenteNivelRepository, times(1)).save(captor.capture());
        assertEquals(nivel, captor.getValue().getNivel());
    }

    @Test
    void reactivarSinRolDocenteDejaDocenteEliminado() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario eliminado = usuario(2, AccesoConstants.ELIMINADO);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(eliminado));
        when(passwordEncoder.encode(anyString())).thenReturn("hashNueva");
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(99, "Administrador")));
        Docente docente = docente(1, AccesoConstants.ELIMINADO);
        docente.setUsuario(eliminado);
        when(docenteRepository.findByUsuarioIdUsuario(2)).thenReturn(Optional.of(docente));
        stubSaveYRolesActivos(eliminado, rol(99, "Administrador"));

        UsuarioRequest request = requestSinDocente();
        request.setRolIds(List.of(99));

        service.reactivar(2, request);

        verify(docenteRepository, never()).save(any(Docente.class));
        assertEquals(AccesoConstants.ELIMINADO, docente.getAcceso().getIdAcceso());
    }

    @Test
    void actualizarConservaFotoCuandoElRequestNoLaEnvia() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        activo.setUrlFoto("http://cloud/usuarios/foto.jpg");
        activo.setPkUrlFoto("pk123");
        stubSaveYRolesActivos(activo, rol(1, "Administrador"));

        UsuarioRequest request = requestSinDocente();
        request.setRolIds(null);

        service.update(1, request);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertEquals("http://cloud/usuarios/foto.jpg", captor.getValue().getUrlFoto());
        assertEquals("pk123", captor.getValue().getPkUrlFoto());
    }

    private void stubCreacionBasica() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        when(passwordEncoder.encode(anyString())).thenReturn("hashNueva");
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(1, "Administrador")));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario saved = inv.getArgument(0);
            saved.setIdUsuario(99);
            return saved;
        });
        when(usuarioRepository.findByIdUsuarioAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(usuario(99, AccesoConstants.ACTIVO)));
        when(usuarioRolRepository.findByUsuarioIdUsuario(99))
                .thenReturn(List.of(usuarioRol(usuario(99, AccesoConstants.ACTIVO), rol(1, "Administrador"))));
    }

    @Test
    void crearConGmailEnviaCredencialesYStampaTrue() {
        stubCreacionBasica();
        when(emailService.enviarCredencialesAcceso(anyString(), anyString(), anyString(), anyString(), any(TipoEnvioCredenciales.class)))
                .thenReturn(true);

        UsuarioResponse response = service.create(requestSinDocente());

        assertEquals("A20260001", response.getCodigo());
        assertEquals(Boolean.TRUE, response.getCredencialesEnviadas());
        verify(emailService).enviarCredencialesAcceso(
                eq("jhoanatanguevaravasquez@gmail.com"), eq("JHONATAN GUEVARA"), eq("A20260001"), anyString(), eq(TipoEnvioCredenciales.CREACION));
    }

    @Test
    void crearConCorreoFallidoNoRompeLaCreacion() {
        stubCreacionBasica();
        when(emailService.enviarCredencialesAcceso(anyString(), anyString(), anyString(), anyString(), any(TipoEnvioCredenciales.class)))
                .thenReturn(false);

        UsuarioResponse response = service.create(requestSinDocente());

        assertEquals(99, response.getIdUsuario());
        assertEquals(Boolean.FALSE, response.getCredencialesEnviadas());
    }

    @Test
    void crearSinGmailNoEnviaCredenciales() {
        stubCreacionBasica();
        UsuarioRequest request = requestSinDocente();
        request.setGmail("   ");

        UsuarioResponse response = service.create(request);

        assertEquals(Boolean.FALSE, response.getCredencialesEnviadas());
        verify(emailService, never())
                .enviarCredencialesAcceso(anyString(), anyString(), anyString(), anyString(), any(TipoEnvioCredenciales.class));
    }

    @Test
    void reactivarEnviaCredencialesYStampaTrue() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario eliminado = usuario(2, AccesoConstants.ELIMINADO);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(eliminado));
        when(passwordEncoder.encode(anyString())).thenReturn("hashNueva");
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(1, "Administrador")));
        when(docenteRepository.findByUsuarioIdUsuario(2)).thenReturn(Optional.empty());
        stubSaveYRolesActivos(eliminado, rol(1, "Administrador"));
        when(emailService.enviarCredencialesAcceso(anyString(), anyString(), anyString(), anyString(), any(TipoEnvioCredenciales.class)))
                .thenReturn(true);

        UsuarioResponse response = service.reactivar(2, requestSinDocente());

        assertEquals(Boolean.TRUE, response.getCredencialesEnviadas());
        verify(emailService).enviarCredencialesAcceso(
                eq("jhoanatanguevaravasquez@gmail.com"), eq("JHONATAN GUEVARA"), eq("A20260001"), anyString(), eq(TipoEnvioCredenciales.REACTIVACION));
    }

    @Test
    void crearMarcaCambioDeContrasenaObligatorio() {
        stubCreacionBasica();

        UsuarioResponse response = service.create(requestSinDocente());

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertEquals(Boolean.TRUE, captor.getValue().getDebeCambiarContrasena());
        assertEquals(Boolean.TRUE, response.getDebeCambiarContrasena());
    }

    @Test
    void reactivarMarcaCambioDeContrasenaObligatorio() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario eliminado = usuario(2, AccesoConstants.ELIMINADO);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(eliminado));
        when(passwordEncoder.encode(anyString())).thenReturn("hashNueva");
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(1, "Administrador")));
        when(docenteRepository.findByUsuarioIdUsuario(2)).thenReturn(Optional.empty());
        stubSaveYRolesActivos(eliminado, rol(1, "Administrador"));

        service.reactivar(2, requestSinDocente());

        assertEquals(Boolean.TRUE, eliminado.getDebeCambiarContrasena());
    }

    @Test
    void crearGeneraLaContrasenaYLaEnviaPorCorreo() {
        stubCreacionBasica();
        when(passwordEncoder.encode(anyString())).thenReturn("hashGenerada");

        service.create(requestSinDocente());

        ArgumentCaptor<String> enviada = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> cifrada = ArgumentCaptor.forClass(String.class);
        verify(passwordEncoder).encode(cifrada.capture());
        verify(emailService).enviarCredencialesAcceso(anyString(), anyString(), anyString(), enviada.capture(), any(TipoEnvioCredenciales.class));
        // Lo que recibe la persona es exactamente lo que se guardó, y cumple la política.
        assertEquals(cifrada.getValue(), enviada.getValue());
        assertTrue(enviada.getValue().matches("^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$"));
    }

    @Test
    void editarNoTocaLaContrasenaNiEnviaCorreo() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        stubSaveYRolesActivos(activo, rol(1, "Administrador"));
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(null);

        UsuarioResponse response = service.update(1, request);

        assertEquals(null, response.getCredencialesEnviadas());
        assertEquals("hashPrevIa", activo.getContraseña());
        assertEquals(Boolean.FALSE, activo.getDebeCambiarContrasena());
        verify(emailService, never())
                .enviarCredencialesAcceso(anyString(), anyString(), anyString(), anyString(), any(TipoEnvioCredenciales.class));
    }

    @Test
    void restablecerGeneraContrasenaEnviaCorreoYObligaACambiarla() {
        stubAccesoRepository();
        when(passwordEncoder.encode(anyString())).thenReturn("hashNueva");
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        activo.setGmail("ana@mail.com");
        stubSaveYRolesActivos(activo, rol(1, "Administrador"));
        when(emailService.enviarCredencialesAcceso(anyString(), anyString(), anyString(), anyString(), any(TipoEnvioCredenciales.class)))
                .thenReturn(true);

        assertTrue(service.restablecerContrasena(1));

        assertEquals("hashNueva", activo.getContraseña());
        assertEquals(Boolean.TRUE, activo.getDebeCambiarContrasena());
        verify(emailService).enviarCredencialesAcceso(eq("ana@mail.com"), anyString(), anyString(), anyString(),
                eq(TipoEnvioCredenciales.RESTABLECIMIENTO));
    }

    @Test
    void siElCorreoNoSaleLaContrasenaNoCambia() {
        stubAccesoRepository();
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        activo.setGmail("ana@mail.com");
        stubSaveYRolesActivos(activo, rol(1, "Administrador"));
        when(emailService.enviarCredencialesAcceso(anyString(), anyString(), anyString(), anyString(), any(TipoEnvioCredenciales.class)))
                .thenReturn(false);

        assertEquals(false, service.restablecerContrasena(1));

        assertEquals("hashPrevIa", activo.getContraseña());
        assertEquals(Boolean.FALSE, activo.getDebeCambiarContrasena());
    }

    // Usuario 1 con rol Docente y un docente activo con asignaciones en un año no cerrado.
    private Docente docenteConAsignaciones(String accion) {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        stubSaveYRolesActivos(activo, rol(3, "Docente"));
        Docente docente = new Docente();
        docente.setUsuario(activo);
        docente.setAcceso(acceso(AccesoConstants.ACTIVO));
        when(docenteRepository.findByUsuarioIdUsuario(1)).thenReturn(Optional.of(docente));
        doThrow(new DocenteConAsignacionesException("tiene asignaciones"))
                .when(docenteService).validarSinAsignacionesVigentes(docente, accion);
        return docente;
    }

    @Test
    void noLeQuitaElRolDocenteSiTieneAsignacionesVigentes() {
        Docente docente = docenteConAsignaciones("quitar el rol Docente a");

        // El rol 1 no es Docente: se le estaría cambiando a otro rol.
        assertThrows(DocenteConAsignacionesException.class, () -> service.update(1, requestSinDocente()));

        verify(usuarioRolRepository, never()).deleteByUsuarioIdUsuario(1);
        assertEquals(AccesoConstants.ACTIVO, docente.getAcceso().getIdAcceso());
    }

    @Test
    void noEliminaElUsuarioDeUnDocenteConAsignacionesVigentes() {
        Docente docente = docenteConAsignaciones("eliminar el usuario de");

        assertThrows(DocenteConAsignacionesException.class, () -> service.delete(1, 99));

        verify(usuarioRepository, never()).save(any(Usuario.class));
        assertEquals(AccesoConstants.ACTIVO, docente.getAcceso().getIdAcceso());
    }

    // ── Dependencias al eliminar o quitar un rol ──

    private Apoderado apoderadoCon(Usuario usuario, Long... accesoAlumnos) {
        Apoderado apoderado = new Apoderado();
        apoderado.setUsuario(usuario);
        apoderado.setAcceso(acceso(AccesoConstants.ACTIVO));
        when(apoderadoRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())).thenReturn(Optional.of(apoderado));
        List<AlumnoApoderado> vinculos = new java.util.ArrayList<>();
        for (Long accesoAlumno : accesoAlumnos) {
            Alumno alumno = new Alumno();
            alumno.setNombre("ANA");
            alumno.setApellidoPat("PEREZ");
            alumno.setApellidoMat("RUIZ" + vinculos.size());
            alumno.setAcceso(acceso(accesoAlumno));
            AlumnoApoderado vinculo = new AlumnoApoderado();
            vinculo.setAlumno(alumno);
            vinculos.add(vinculo);
        }
        when(alumnoApoderadoRepository.findByApoderado(apoderado)).thenReturn(vinculos);
        return apoderado;
    }

    private Usuario usuarioConRol(String nombreRol) {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        stubSaveYRolesActivos(activo, rol(4, nombreRol));
        return activo;
    }

    @Test
    void noEliminaAlApoderadoConAlumnosYLosNombra() {
        Usuario activo = usuarioConRol("Apoderado");
        Apoderado apoderado = apoderadoCon(activo, AccesoConstants.ACTIVO, AccesoConstants.ACTIVO);

        var error = assertThrows(UsuarioConDependenciasException.class, () -> service.delete(1, 99));

        assertTrue(error.getMessage().contains("ANA PEREZ RUIZ0, ANA PEREZ RUIZ1"), error.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
        assertEquals(AccesoConstants.ACTIVO, apoderado.getAcceso().getIdAcceso());
        assertEquals(AccesoConstants.ACTIVO, activo.getAcceso().getIdAcceso());
    }

    @Test
    void eliminaAlApoderadoSinAlumnosYLoDaDeBaja() {
        Usuario activo = usuarioConRol("Apoderado");
        Apoderado apoderado = apoderadoCon(activo);

        service.delete(1, 99);

        assertEquals(AccesoConstants.ELIMINADO, activo.getAcceso().getIdAcceso());
        assertEquals(AccesoConstants.ELIMINADO, apoderado.getAcceso().getIdAcceso());
    }

    @Test
    void unAlumnoEliminadoNoImpideEliminarAlApoderado() {
        Usuario activo = usuarioConRol("Apoderado");
        apoderadoCon(activo, AccesoConstants.ELIMINADO);

        service.delete(1, 99);

        assertEquals(AccesoConstants.ELIMINADO, activo.getAcceso().getIdAcceso());
    }

    @Test
    void unDocenteQueTambienEsApoderadoDebeCumplirAmbasReglas() {
        Usuario activo = usuarioConRol("Docente");
        Docente docente = new Docente();
        docente.setUsuario(activo);
        docente.setAcceso(acceso(AccesoConstants.ACTIVO));
        when(docenteRepository.findByUsuarioIdUsuario(1)).thenReturn(Optional.of(docente));
        apoderadoCon(activo, AccesoConstants.ACTIVO);

        assertThrows(UsuarioConDependenciasException.class, () -> service.delete(1, 99));

        assertEquals(AccesoConstants.ACTIVO, docente.getAcceso().getIdAcceso());
    }

    @Test
    void noPermiteEliminarLaPropiaCuenta() {
        var error = assertThrows(UsuarioConDependenciasException.class, () -> service.delete(1, 1));

        assertEquals("No puedes eliminar tu propia cuenta", error.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void noEliminaAlUltimoAdmin() {
        Usuario activo = usuarioConRol("ADMIN");
        when(usuarioRolRepository.findByRolIdRol(4)).thenReturn(List.of(usuarioRol(activo, rol(4, "ADMIN"))));

        assertThrows(UsuarioConDependenciasException.class, () -> service.delete(1, 99));

        assertEquals(AccesoConstants.ACTIVO, activo.getAcceso().getIdAcceso());
    }

    @Test
    void unAdminInactivoNoCuentaComoOtroAdmin() {
        Usuario activo = usuarioConRol("ADMIN");
        when(usuarioRolRepository.findByRolIdRol(4)).thenReturn(List.of(
                usuarioRol(activo, rol(4, "ADMIN")),
                usuarioRol(usuario(2, AccesoConstants.INACTIVO), rol(4, "ADMIN"))));

        assertThrows(UsuarioConDependenciasException.class, () -> service.delete(1, 99));
    }

    @Test
    void eliminaAUnAdminSiQuedaOtroActivo() {
        Usuario activo = usuarioConRol("ADMIN");
        when(usuarioRolRepository.findByRolIdRol(4)).thenReturn(List.of(
                usuarioRol(activo, rol(4, "ADMIN")),
                usuarioRol(usuario(2, AccesoConstants.ACTIVO), rol(4, "ADMIN"))));

        service.delete(1, 99);

        assertEquals(AccesoConstants.ELIMINADO, activo.getAcceso().getIdAcceso());
    }

    @Test
    void noQuitaElRolApoderadoSiTieneAlumnos() {
        Usuario activo = usuarioConRol("Apoderado");
        Apoderado apoderado = apoderadoCon(activo, AccesoConstants.ACTIVO);

        var error = assertThrows(UsuarioConDependenciasException.class, () -> service.update(1, requestSinDocente()));

        assertTrue(error.getMessage().startsWith("No se puede quitar el rol Apoderado a"), error.getMessage());
        verify(usuarioRolRepository, never()).deleteByUsuarioIdUsuario(1);
        assertEquals(AccesoConstants.ACTIVO, apoderado.getAcceso().getIdAcceso());
    }

    @Test
    void quitaElRolApoderadoSinAlumnosYLoDaDeBaja() {
        Usuario activo = usuarioConRol("Apoderado");
        Apoderado apoderado = apoderadoCon(activo);
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(1, "Portero")));

        service.update(1, requestSinDocente());

        verify(usuarioRolRepository).deleteByUsuarioIdUsuario(1);
        assertEquals(AccesoConstants.ELIMINADO, apoderado.getAcceso().getIdAcceso());
    }

    @Test
    void noLeQuitaElRolAdminAlUltimo() {
        Usuario activo = usuarioConRol("ADMIN");
        when(usuarioRolRepository.findByRolIdRol(4)).thenReturn(List.of(usuarioRol(activo, rol(4, "ADMIN"))));

        var error = assertThrows(UsuarioConDependenciasException.class, () -> service.update(1, requestSinDocente()));

        assertTrue(error.getMessage().startsWith("No se puede quitar el rol ADMIN a"), error.getMessage());
        verify(usuarioRolRepository, never()).deleteByUsuarioIdUsuario(1);
    }

    @Test
    void altaYEdicionRechazanMenoresAntesDeModificarLaPersona() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        UsuarioRequest request = requestSinDocente();
        request.setFechaNaci(FechaNacimiento.hoy());
        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        Usuario original = usuario(1, AccesoConstants.ACTIVO);
        when(usuarioRepository.findByIdUsuarioAndAccesoNot(eq(1), any())).thenReturn(Optional.of(original));
        assertThrows(IllegalArgumentException.class, () -> service.update(1, request));
        assertEquals(LocalDate.of(2004, 11, 16), original.getFechaNaci());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void reactivacionInvalidaNoCambiaEstadoNiContrasena() {
        stubAccesoRepository();
        Usuario original = usuario(2, AccesoConstants.ELIMINADO);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(original));
        UsuarioRequest request = requestSinDocente();
        request.setFechaNaci(FechaNacimiento.hoy());
        assertThrows(IllegalArgumentException.class, () -> service.reactivar(2, request));
        assertEquals(AccesoConstants.ELIMINADO, original.getAcceso().getIdAcceso());
        assertEquals("hashPrevIa", original.getContraseña());
        verify(usuarioRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void edicionPermiteConservarFechaHistoricaSinCambiarLosOtrosControles() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario original = usuario(1, AccesoConstants.ACTIVO);
        original.setFechaNaci(FechaNacimiento.hoy());
        stubSaveYRolesActivos(original, rol(1, "Administrador"));
        UsuarioRequest request = requestSinDocente();
        request.setFechaNaci(original.getFechaNaci());
        request.setRolIds(null);
        service.update(1, request);
        assertEquals(request.getFechaNaci(), original.getFechaNaci());
        verify(usuarioRepository).save(original);
    }

    @Test
    void dniDeAlumnoBloqueaAltaAntesDeCredenciales() {
        doThrow(new IllegalArgumentException("DNI de alumno")).when(exclusividadDni).validarUsuario("76988609");
        assertThrows(IllegalArgumentException.class, () -> service.create(requestSinDocente()));
        verify(usuarioRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void dniDeAlumnoBloqueaReactivacionAntesDeCambiarElAcceso() {
        Usuario eliminado = usuario(2, AccesoConstants.ELIMINADO);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(eliminado));
        doThrow(new IllegalArgumentException("DNI de alumno")).when(exclusividadDni).validarUsuario("76988609");
        assertThrows(IllegalArgumentException.class, () -> service.reactivar(2, requestSinDocente()));
        assertEquals(AccesoConstants.ELIMINADO, eliminado.getAcceso().getIdAcceso());
        verify(usuarioRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void activarInactivoCompruebaExclusividadInclusoSinCambiarDni() {
        stubAccesoRepository();
        Usuario inactivo = usuario(1, AccesoConstants.INACTIVO);
        when(usuarioRepository.findByIdUsuarioAndAccesoNot(eq(1), any())).thenReturn(Optional.of(inactivo));
        UsuarioRequest request = requestSinDocente();
        request.setAccesoId(AccesoConstants.ACTIVO);
        doThrow(new IllegalArgumentException("DNI de alumno")).when(exclusividadDni)
                .validarCambioUsuario("76988609", "76988609", true);
        assertThrows(IllegalArgumentException.class, () -> service.update(1, request));
        assertEquals(AccesoConstants.INACTIVO, inactivo.getAcceso().getIdAcceso());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void crearGuardaFechasDeVigenciaYVersionCero() {
        stubCreacionBasica();
        UsuarioRequest request = requestSinDocente();
        request.setFechaInicioVigencia(FechaColegio.hoy());
        request.setFechaFinVigencia(FechaColegio.hoy().plusDays(10));

        service.create(request);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertEquals(request.getFechaInicioVigencia(), captor.getValue().getFechaInicioVigencia());
        assertEquals(request.getFechaFinVigencia(), captor.getValue().getFechaFinVigencia());
        assertEquals(0, captor.getValue().getVersionToken());
        assertEquals(FechaColegio.hoy(), captor.getValue().getFechaCreacion());
    }

    @Test
    void renovarVigenciaRefrescaSinCerrarSesion() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        LocalDate inicioVencido = FechaColegio.hoy().minusDays(10);
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        activo.setFechaInicioVigencia(inicioVencido);
        activo.setFechaFinVigencia(FechaColegio.hoy().minusDays(1));
        activo.setVersionToken(3);
        when(vigenciaService.evaluar(eq(inicioVencido), eq(FechaColegio.hoy().minusDays(1)), any()))
                .thenReturn(EstadoVigencia.VENCIDA);
        stubSaveYRolesActivos(activo, rol(1, "Docente"));
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(null);
        request.setFechaInicioVigencia(inicioVencido);
        request.setFechaFinVigencia(FechaColegio.hoy().plusDays(30));

        service.update(1, request);

        verify(concesionesService).refrescarVinculoDespuesDeCommit(java.util.Set.of(1));
        verify(concesionesService, org.mockito.Mockito.never()).invalidarCambioRoles(1);
        assertEquals(inicioVencido, activo.getFechaInicioVigencia());
        assertEquals(FechaColegio.hoy().plusDays(30), activo.getFechaFinVigencia());
    }

    @Test
    void noEliminaAlUltimoAdminSiElOtroAdminEstaVencido() {
        Usuario activo = usuarioConRol("ADMIN");
        Usuario otro = usuario(2, AccesoConstants.ACTIVO);
        otro.setFechaFinVigencia(FechaColegio.hoy().minusDays(1));
        when(usuarioRolRepository.findByRolIdRol(4)).thenReturn(List.of(
                usuarioRol(activo, rol(4, "ADMIN")),
                usuarioRol(otro, rol(4, "ADMIN"))));
        when(vigenciaService.esAdministrable(otro)).thenReturn(false);

        assertThrows(UsuarioConDependenciasException.class, () -> service.delete(1, 99));

        assertEquals(AccesoConstants.ACTIVO, activo.getAcceso().getIdAcceso());
    }

    @Test
    void eliminaAUnAdminSiQuedaOtroIndefinido() {
        Usuario activo = usuarioConRol("ADMIN");
        Usuario otro = usuario(2, AccesoConstants.ACTIVO);
        when(usuarioRolRepository.findByRolIdRol(4)).thenReturn(List.of(
                usuarioRol(activo, rol(4, "ADMIN")),
                usuarioRol(otro, rol(4, "ADMIN"))));

        service.delete(1, 99);

        assertEquals(AccesoConstants.ELIMINADO, activo.getAcceso().getIdAcceso());
    }

    @Test
    void noDejaAlUltimoAdminConVigenciaVencida() {
        Usuario activo = usuarioConRol("ADMIN");
        activo.setFechaInicioVigencia(FechaColegio.hoy().minusDays(10));
        when(usuarioRolRepository.findByRolIdRol(4)).thenReturn(List.of(usuarioRol(activo, rol(4, "ADMIN"))));
        when(vigenciaService.esAdministrable(activo)).thenReturn(false);
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(null);
        request.setFechaInicioVigencia(activo.getFechaInicioVigencia());
        request.setFechaFinVigencia(FechaColegio.hoy().minusDays(1));

        assertThrows(UsuarioConDependenciasException.class, () -> service.update(1, request));

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void altaRechazaInicioAnteriorYFinInvertido() {
        UsuarioRequest anterior = requestSinDocente();
        anterior.setFechaInicioVigencia(FechaColegio.hoy().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.create(anterior));

        UsuarioRequest invertido = requestSinDocente();
        invertido.setFechaFinVigencia(FechaColegio.hoy().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.create(invertido));

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void edicionNoPermiteMoverElInicioCuandoLaVigenciaYaComenzo() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        stubSaveYRolesActivos(activo, rol(1, "Administrador"));
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(null);
        request.setFechaInicioVigencia(FechaColegio.hoy().plusDays(1));

        assertThrows(IllegalArgumentException.class, () -> service.update(1, request));
        assertEquals(FechaColegio.hoy(), activo.getFechaInicioVigencia());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void edicionPermiteAdelantarElInicioDeUnaVigenciaNoIniciada() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        LocalDate inicioOriginal = FechaColegio.hoy().plusDays(3);
        LocalDate inicioNuevo = FechaColegio.hoy().plusDays(5);
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        activo.setFechaInicioVigencia(inicioOriginal);
        activo.setFechaFinVigencia(null);
        when(vigenciaService.evaluar(eq(inicioOriginal), isNull(), any()))
                .thenReturn(EstadoVigencia.NO_INICIADA);
        stubSaveYRolesActivos(activo, rol(1, "Administrador"));
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(null);
        request.setFechaInicioVigencia(inicioNuevo);

        service.update(1, request);

        assertEquals(inicioNuevo, activo.getFechaInicioVigencia());
        verify(concesionesService).refrescarVinculoDespuesDeCommit(java.util.Set.of(1));
        verify(concesionesService, org.mockito.Mockito.never()).invalidarCambioRoles(1);
    }

    @Test
    void editarDatosPersonalesDeUnUsuarioVencidoNoExigeRenovacionNiGuardiaAdmin() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        LocalDate inicio = FechaColegio.hoy().minusDays(10);
        LocalDate fin = FechaColegio.hoy().minusDays(1);
        Usuario activo = usuario(1, AccesoConstants.ACTIVO);
        activo.setFechaInicioVigencia(inicio);
        activo.setFechaFinVigencia(fin);
        when(vigenciaService.evaluar(eq(inicio), eq(fin), any())).thenReturn(EstadoVigencia.VENCIDA);
        stubSaveYRolesActivos(activo, rol(1, "Administrador"));
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(null);
        request.setFechaInicioVigencia(inicio);
        request.setFechaFinVigencia(fin);
        request.setCelular("988888888");

        service.update(1, request);

        assertEquals("988888888", activo.getCelular());
        assertEquals(0, activo.getVersionToken());
        verify(usuarioRepository).save(activo);
        verify(vigenciaService, never()).esAdministrable(any(Usuario.class));
    }

    // ───────────── Rol ADMIN protegido (actor sin ADMIN) ─────────────

    private void actorSinAdmin(Integer idActor) {
        when(actorSeguridad.esAdminOSistema()).thenReturn(false);
        when(actorSeguridad.idActual()).thenReturn(Optional.of(idActor));
    }

    @Test
    void sinSerAdminNoSeCreaUnUsuarioConRolAdmin() {
        stubCreacionBasica();
        actorSinAdmin(50);
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(5, "ADMIN")));
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(List.of(5));

        var e = assertThrows(com.example.Escolar.Exception.AccesoDenegadoException.class, () -> service.create(request));
        assertEquals("Solo un administrador puede asignar el rol ADMIN", e.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void sinSerAdminNoSeTocaAUnUsuarioAdmin() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario admin = usuario(1, AccesoConstants.ACTIVO);
        stubSaveYRolesActivos(admin, rol(9, "ADMIN"));
        actorSinAdmin(50);
        when(actorSeguridad.esAdmin(1)).thenReturn(true);
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(null);
        request.setGmail("otro@correo.com");

        // Ni editarlo (p. ej. cambiarle el correo), ni restablecer su contraseña, ni eliminarlo.
        assertThrows(com.example.Escolar.Exception.AccesoDenegadoException.class, () -> service.update(1, request));
        assertThrows(com.example.Escolar.Exception.AccesoDenegadoException.class, () -> service.restablecerContrasena(1));
        assertThrows(com.example.Escolar.Exception.AccesoDenegadoException.class, () -> service.delete(1, 50));
        assertThrows(com.example.Escolar.Exception.AccesoDenegadoException.class, () -> service.desbloquear(1));
        assertEquals("jhoanatanguevaravasquez@gmail.com", admin.getGmail());
        verify(emailService, never())
                .enviarCredencialesAcceso(anyString(), anyString(), anyString(), anyString(), any(TipoEnvioCredenciales.class));
    }

    @Test
    void nadieSinAdminCambiaSusPropiosRoles() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario propio = usuario(1, AccesoConstants.ACTIVO);
        stubSaveYRolesActivos(propio, rol(3, "Secretaria"));
        actorSinAdmin(1);
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(4, "Auxiliar")));
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(List.of(3, 4));

        var e = assertThrows(com.example.Escolar.Exception.AccesoDenegadoException.class, () -> service.update(1, request));
        assertEquals("No puedes cambiar tus propios roles", e.getMessage());

        // Sus demás datos sí los puede editar (sin tocar roles).
        request.setRolIds(null);
        assertEquals(1, service.update(1, request).getIdUsuario());
    }

    @Test
    void sinSerAdminNoSeDaElRolAdminAlEditarAOtro() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario otro = usuario(1, AccesoConstants.ACTIVO);
        stubSaveYRolesActivos(otro, rol(3, "Secretaria"));
        actorSinAdmin(50);
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(5, "ADMIN")));
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(List.of(5));

        var e = assertThrows(com.example.Escolar.Exception.AccesoDenegadoException.class, () -> service.update(1, request));
        assertEquals("Solo un administrador puede asignar el rol ADMIN", e.getMessage());
    }

    @Test
    void cambiarLosRolesCierraSusSesiones() {
        stubAccesoRepository();
        stubValidacionesUnicas();
        Usuario usuario = usuario(1, AccesoConstants.ACTIVO);
        stubSaveYRolesActivos(usuario, rol(3, "Secretaria"));
        when(rolRepository.findByIdRolAndAccesoNot(any(Integer.class), any(Acceso.class)))
                .thenReturn(Optional.of(rol(4, "Auxiliar")));
        UsuarioRequest request = requestSinDocente();
        request.setRolIds(List.of(4));

        service.update(1, request);

        assertEquals(1, usuario.getVersionToken());
    }
}
