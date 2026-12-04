package negocio.partida;

import dtos.PartidaDTO;
import dtos.ResultadoDTO;

/** Avisa a la presentación cada vez que la partida cambia y cuando termina para el jugador local. */
public interface ObservadorPartida {

    /** Alguien lanzó, movió o abandonó; llega igual en todas las computadoras. */
    void partidaActualizada(PartidaDTO partida);

    /**
     * CU-05 (o CU-04 para quien abandona): la partida terminó para el jugador de
     * esta computadora y sus estadísticas ya se guardaron.
     */
    default void partidaTerminada(ResultadoDTO resultado) {
    }
}
