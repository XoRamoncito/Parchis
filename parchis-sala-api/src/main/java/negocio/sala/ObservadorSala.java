package negocio.sala;

import dtos.SalaDTO;

/** Avisa a la presentación cuando la sala cambia (alguien llega, sale o se marca listo) y cuando inicia la partida. */
public interface ObservadorSala {

    void salaActualizada(SalaDTO sala);

    /**
     * CU-02: alguien inició la partida; la sala trae a los jugadores en el orden
     * en que les toca. Llega en el mismo orden en todas las computadoras.
     */
    default void partidaIniciada(SalaDTO sala) {
    }
}
