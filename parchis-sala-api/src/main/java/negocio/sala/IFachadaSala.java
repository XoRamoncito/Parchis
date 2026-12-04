package negocio.sala;

import dtos.JugadorDTO;
import dtos.SalaDTO;

/**
 * Fachada del subsistema Sala: la única puerta de entrada. En sus firmas solo
 * hay DTOs y tipos de Java. Los flujos alternos llegan como SalaException.
 */
public interface IFachadaSala {

    /** Mínimo de jugadores para empezar una partida. */
    int JUGADORES_MINIMOS = 2;

    /**
     * Registra al jugador en la sala (CU-01).
     * @throws SalaException A1 si el nombre no es válido, A2 si el color está ocupado, A3 si la sala está llena
     */
    SalaDTO registrarJugador(JugadorDTO jugador) throws SalaException;

    /** El jugador avisa que está listo para jugar. */
    SalaDTO marcarListo(String nombre) throws SalaException;

    /**
     * Inicia la partida con todos los de la sala (CU-02). A todos los
     * observadores les llega partidaIniciada, en todas las computadoras.
     * Al empezar, los jugadores dejan de estar listos (para la siguiente partida).
     * @throws SalaException A1 si hay menos de 2 jugadores, A2 si alguno no está listo,
     *                       o si quien la inicia no está en la sala
     */
    SalaDTO iniciarPartida(String nombre) throws SalaException;

    /** El jugador sale de la sala (al abandonar una partida, CU-04): su lugar y su color quedan libres. */
    SalaDTO salir(String nombre) throws SalaException;

    SalaDTO consultarSala();

    /** Quien quiera enterarse cuando alguien llega, cambia de estado o inicia la partida. */
    void agregarObservador(ObservadorSala observador);
}
