package presentacion;

import dtos.JugadorDTO;
import dtos.PartidaDTO;
import dtos.ResultadoDTO;
import dtos.SalaDTO;
import negocio.partida.IFachadaPartida;
import negocio.partida.ObservadorPartida;
import negocio.partida.PartidaException;

import javax.swing.SwingUtilities;

/**
 * Control de la partida: CU-03 Lanzar dado y mover ficha, CU-04 Abandonar
 * partida y CU-05 Terminar partida. Recibe lo que hace el jugador en la
 * pantalla del juego y se lo pide a la fachada; solo conoce IFachadaPartida.
 */
public class ControlPartida implements ObservadorPartida {

    private final IFachadaPartida fachada;
    private final FormPartida formPartida;
    private final FormResultados formResultados;
    private ControlSala controlSala;

    public ControlPartida(IFachadaPartida fachada) {
        this.fachada = fachada;
        this.formPartida = new FormPartida(this);
        this.formResultados = new FormResultados(this);
        fachada.agregarObservador(this);
    }

    void setControlSala(ControlSala controlSala) {
        this.controlSala = controlSala;
    }

    /**
     * CU-02: la sala avisó que inició la partida. Llega en el hilo del bus, en el
     * mismo orden en todas las computadoras, así que la copia de la partida se
     * arranca aquí mismo (antes de que llegue la primera jugada). Devuelve true si
     * el jugador de esta computadora juega en ella.
     */
    boolean comenzar(SalaDTO sala, String miNombre) {
        boolean juego = false;
        for (JugadorDTO jugador : sala.getJugadores()) {
            juego |= jugador.getNombre().equalsIgnoreCase(miNombre);
        }
        fachada.comenzar(sala.getJugadores(), juego ? miNombre : null);
        if (juego) {
            SwingUtilities.invokeLater(() -> {
                formPartida.mostrar(fachada.consultarPartida(), fachada.getMiColor());
                formPartida.setVisible(true);
                formPartida.toFront();
            });
        }
        return juego;
    }

    /** CU-03: el jugador presionó "Lanzar dado". */
    public void lanzarDado() {
        try {
            fachada.lanzarDado();
        } catch (PartidaException e) {
            formPartida.mostrarError(e.getMessage());
        }
    }

    /** Se acabó el tiempo para lanzar: el dado se tira solo. */
    public void tiempoAgotado() {
        PartidaDTO partida = fachada.consultarPartida();
        if (partida != null && partida.getTurno() == fachada.getMiColor() && !partida.isDadoLanzado()) {
            lanzarDado();
        }
    }

    /** CU-03: el jugador eligió una de sus fichas en el tablero. */
    public void moverFicha(int numeroFicha) {
        try {
            fachada.moverFicha(numeroFicha);
        } catch (PartidaException e) {
            formPartida.mostrarError(e.getMessage());
        }
    }

    /** CU-04: el jugador presionó "Abandonar partida". Si confirma, sale de la partida y de la sala. */
    public void abandonar() {
        if (!formPartida.confirmarAbandono()) {
            return;
        }
        formPartida.detenerReloj();
        try {
            fachada.abandonar();
        } catch (PartidaException e) {
            formPartida.mostrarError(e.getMessage());
            return;
        }
        controlSala.salirDeLaSala();
    }

    /** Cerrar la ventana durante la partida cuenta como abandonar. */
    public void cerrarVentana() {
        PartidaDTO partida = fachada.consultarPartida();
        boolean sigoJugando = partida != null && !partida.isTerminada() && fachada.getMiColor() != null
                && !partida.getAbandonaron().contains(fachada.getMiColor());
        if (!sigoJugando) {
            System.exit(0);
        }
        if (formPartida.confirmarAbandono()) {
            try {
                fachada.abandonar();
                controlSala.salirDeLaSala();
            } catch (PartidaException e) {
                // se cierra de todos modos
            }
            System.exit(0);
        }
    }

    /** Aviso de la fachada: alguien jugó. Puede llegar desde el hilo del bus. */
    @Override
    public void partidaActualizada(PartidaDTO partida) {
        SwingUtilities.invokeLater(() -> formPartida.mostrar(partida, fachada.getMiColor()));
    }

    /** CU-05 (o CU-04): la partida terminó para este jugador; sus estadísticas ya se guardaron. */
    @Override
    public void partidaTerminada(ResultadoDTO resultado) {
        SwingUtilities.invokeLater(() -> {
            formPartida.detenerReloj();
            formResultados.mostrar(resultado);
            formResultados.setLocationRelativeTo(formPartida);
            formPartida.setVisible(false);
            formResultados.setVisible(true);
        });
    }

    /** "Volver al inicio": quien abandonó regresa al registro; los demás, a la sala de espera. */
    public void volverAlInicio(ResultadoDTO resultado) {
        formResultados.setVisible(false);
        controlSala.volverDeLaPartida(resultado.getMotivo() == ResultadoDTO.Motivo.ABANDONASTE,
                formResultados.getLocation());
    }
}
