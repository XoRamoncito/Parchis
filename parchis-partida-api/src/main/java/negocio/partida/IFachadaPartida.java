package negocio.partida;

import dtos.ColorJugador;
import dtos.JugadorDTO;
import dtos.PartidaDTO;

import java.util.List;

/**
 * Fachada del subsistema Partida: la única puerta de entrada para jugar
 * (CU-03), abandonar (CU-04) y terminar la partida con sus estadísticas
 * (CU-05). Solo DTOs en sus firmas; las jugadas no permitidas llegan como
 * PartidaException. Cada computadora tiene su propia fachada y actúa por el
 * jugador que se registró en ella.
 */
public interface IFachadaPartida {

    /**
     * Arranca la copia de la partida de esta computadora con los jugadores en el
     * orden en que les toca (CU-02). Se llama en todas las computadoras cuando la
     * sala avisa que inició la partida; jugadorLocal es quien juega en esta (puede
     * ser null si nadie de esta computadora está en la partida).
     */
    void comenzar(List<JugadorDTO> jugadores, String jugadorLocal);

    /** CU-03: el jugador local lanza el dado. */
    PartidaDTO lanzarDado() throws PartidaException;

    /** CU-03: el jugador local mueve una de sus fichas (0 a 3) lo que marcó el dado. */
    PartidaDTO moverFicha(int numeroFicha) throws PartidaException;

    /** CU-04: el jugador local abandona la partida. */
    PartidaDTO abandonar() throws PartidaException;

    /** La partida como está ahora, o null si no hay ninguna. */
    PartidaDTO consultarPartida();

    /** El color del jugador local en la partida, o null si no juega en ella. */
    ColorJugador getMiColor();

    void agregarObservador(ObservadorPartida observador);
}
