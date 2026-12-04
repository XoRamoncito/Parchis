package dtos;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Cómo terminó la partida para el jugador de esta computadora (CU-05, y CU-04
 * para quien abandona): quién ganó, cómo quedó cada jugador y las estadísticas
 * de su perfil ya actualizadas.
 */
public class ResultadoDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Por qué terminó la partida para este jugador. */
    public enum Motivo {
        /** Alguien metió sus cuatro fichas a la meta. */
        META,
        /** Todos los rivales abandonaron y quedó un solo jugador. */
        ABANDONO_DE_RIVALES,
        /** Este jugador abandonó la partida. */
        ABANDONASTE
    }

    private final Motivo motivo;
    private final String ganador;
    private final ColorJugador colorGanador;
    private final String miNombre;
    private final List<ResultadoJugadorDTO> jugadores;
    private final PerfilDTO miPerfil;

    public ResultadoDTO(Motivo motivo, String ganador, ColorJugador colorGanador, String miNombre,
                        List<ResultadoJugadorDTO> jugadores, PerfilDTO miPerfil) {
        this.motivo = motivo;
        this.ganador = ganador;
        this.colorGanador = colorGanador;
        this.miNombre = miNombre;
        this.jugadores = new ArrayList<>(jugadores);
        this.miPerfil = miPerfil;
    }

    public Motivo getMotivo() {
        return motivo;
    }

    /** Nombre del ganador; null si este jugador abandonó antes de que hubiera uno. */
    public String getGanador() {
        return ganador;
    }

    public ColorJugador getColorGanador() {
        return colorGanador;
    }

    public String getMiNombre() {
        return miNombre;
    }

    public boolean isGane() {
        return ganador != null && ganador.equalsIgnoreCase(miNombre);
    }

    /** Cómo quedó cada jugador, en orden de turno. */
    public List<ResultadoJugadorDTO> getJugadores() {
        return Collections.unmodifiableList(jugadores);
    }

    /** El perfil de este jugador con la partida ya sumada; null si no se pudo leer de la base de datos. */
    public PerfilDTO getMiPerfil() {
        return miPerfil;
    }
}
