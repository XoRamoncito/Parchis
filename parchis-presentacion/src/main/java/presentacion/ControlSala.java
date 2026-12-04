package presentacion;

import dtos.ColorJugador;
import dtos.JugadorDTO;
import dtos.SalaDTO;
import negocio.sala.IFachadaSala;
import negocio.sala.ObservadorSala;
import negocio.sala.SalaException;

import javax.swing.SwingUtilities;

/**
 * Control del CU-01 Registrarse en la sala y del CU-02 Iniciar partida. Recibe
 * lo que hace el jugador en las pantallas y se lo pide a la fachada de la sala.
 * Solo conoce IFachadaSala: no sabe si detrás está el mock o el subsistema real.
 * Cuando la partida inicia le pasa la estafeta a ControlPartida.
 */
public class ControlSala implements ObservadorSala {

    private final IFachadaSala fachada;
    private final FormRegistro formRegistro;
    private final FormSalaEspera formSala;
    private final ControlPartida controlPartida;
    private volatile String miNombre;

    public ControlSala(IFachadaSala fachada, ControlPartida controlPartida) {
        this.fachada = fachada;
        this.controlPartida = controlPartida;
        this.formRegistro = new FormRegistro(this);
        this.formSala = new FormSalaEspera(this);
        controlPartida.setControlSala(this);
        fachada.agregarObservador(this);
    }

    public void iniciar() {
        formRegistro.setVisible(true);
    }

    /** El jugador presionó "Registrar perfil". */
    public void registrar(String nombre, ColorJugador color, int avatar) {
        try {
            SalaDTO sala = fachada.registrarJugador(new JugadorDTO(nombre, color, avatar));
            miNombre = nombre.trim();
            formRegistro.setVisible(false);
            formSala.mostrar(sala, miNombre);
            formSala.setLocation(formRegistro.getLocation());
            formSala.setVisible(true);
        } catch (SalaException e) {
            formRegistro.mostrarError(e.getMessage(), e.getColoresLibres());
        } catch (IllegalStateException e) {
            formRegistro.mostrarError(e.getMessage(), java.util.Set.of());
        }
    }

    /** El jugador presionó "Confirmar estado". */
    public void confirmarEstado() {
        try {
            fachada.marcarListo(miNombre);
        } catch (SalaException e) {
            formSala.mostrarError(e.getMessage());
        }
    }

    /** CU-02: el jugador presionó "Iniciar partida". */
    public void iniciarPartida() {
        try {
            fachada.iniciarPartida(miNombre);
        } catch (SalaException e) {
            formSala.mostrarError(e.getMessage());
        } catch (IllegalStateException e) {
            formSala.mostrarError(e.getMessage());
        }
    }

    /**
     * CU-02: alguien (en esta u otra computadora) inició la partida. Llega en el
     * hilo del bus: la partida se arranca aquí mismo para que todas las
     * computadoras la tengan antes de la primera jugada.
     */
    @Override
    public void partidaIniciada(SalaDTO sala) {
        if (controlPartida.comenzar(sala, miNombre)) {
            SwingUtilities.invokeLater(() -> formSala.setVisible(false));
        }
    }

    /** CU-04: quien abandona también sale de la sala; deja libre su lugar y su color. */
    void salirDeLaSala() {
        String nombre = miNombre;
        if (nombre == null) {
            return;
        }
        try {
            fachada.salir(nombre);
        } catch (SalaException | IllegalStateException e) {
            System.err.println("No se pudo salir de la sala: " + e.getMessage());
        }
        miNombre = null;
    }

    /** Al terminar la partida: quien abandonó vuelve al registro; los demás, a la sala (sin estar listos). */
    void volverDeLaPartida(boolean abandono, java.awt.Point donde) {
        if (abandono || miNombre == null) {
            formRegistro.setLocation(donde);
            formRegistro.setVisible(true);
        } else {
            formSala.mostrar(fachada.consultarSala(), miNombre);
            formSala.setLocation(donde);
            formSala.setVisible(true);
        }
    }

    /** Cerrar la sala de espera: el jugador sale de la sala y termina el programa. */
    public void cerrarSala() {
        salirDeLaSala();
        System.exit(0);
    }

    /** Aviso de la sala: alguien llegó, salió o se marcó listo. Puede llegar desde otro hilo. */
    @Override
    public void salaActualizada(SalaDTO sala) {
        SwingUtilities.invokeLater(() -> {
            if (miNombre != null) {
                formSala.mostrar(sala, miNombre);
            }
        });
    }
}
