package dtos;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Foto de la partida: quién juega, dónde está cada ficha, de quién es el turno y qué salió en el dado. */
public class PartidaDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int version;
    private final Map<ColorJugador, String> jugadores;
    private final List<ColorJugador> abandonaron;
    private final List<EstadoFicha> fichas;
    private final ColorJugador turno;
    private final int valorDado;
    private final boolean dadoLanzado;
    private final boolean tiroExtra;
    private final List<Integer> fichasMovibles;
    private final ColorJugador ganador;
    private final String mensaje;

    public PartidaDTO(int version, Map<ColorJugador, String> jugadores, List<ColorJugador> abandonaron,
                      List<EstadoFicha> fichas, ColorJugador turno, int valorDado, boolean dadoLanzado,
                      boolean tiroExtra, List<Integer> fichasMovibles, ColorJugador ganador, String mensaje) {
        this.version = version;
        this.jugadores = new LinkedHashMap<>(jugadores);
        this.abandonaron = new ArrayList<>(abandonaron);
        this.fichas = new ArrayList<>(fichas);
        this.turno = turno;
        this.valorDado = valorDado;
        this.dadoLanzado = dadoLanzado;
        this.tiroExtra = tiroExtra;
        this.fichasMovibles = new ArrayList<>(fichasMovibles);
        this.ganador = ganador;
        this.mensaje = mensaje;
    }

    /** Crece en 1 con cada cambio; sirve para distinguir un estado del anterior. */
    public int getVersion() {
        return version;
    }

    /** Todos los que empezaron la partida, en el orden en que les toca, con su nombre. */
    public Map<ColorJugador, String> getJugadores() {
        return Collections.unmodifiableMap(jugadores);
    }

    public String getNombre(ColorJugador color) {
        return jugadores.get(color);
    }

    /** Los que abandonaron (CU-04): ya no juegan y sus fichas salieron del tablero. */
    public List<ColorJugador> getAbandonaron() {
        return Collections.unmodifiableList(abandonaron);
    }

    /** Fichas de los que siguen jugando. */
    public List<EstadoFicha> getFichas() {
        return Collections.unmodifiableList(fichas);
    }

    public ColorJugador getTurno() {
        return turno;
    }

    /** Último valor que salió en el dado; 0 si todavía no se lanza. */
    public int getValorDado() {
        return valorDado;
    }

    /** true cuando el jugador en turno ya lanzó y le falta elegir ficha. */
    public boolean isDadoLanzado() {
        return dadoLanzado;
    }

    /** true cuando el jugador en turno ganó otro lanzamiento (6, captura o meta). */
    public boolean isTiroExtra() {
        return tiroExtra;
    }

    /** Números de las fichas que el jugador en turno puede mover con el dado actual. */
    public List<Integer> getFichasMovibles() {
        return Collections.unmodifiableList(fichasMovibles);
    }

    /** Color del ganador, o null si la partida sigue. */
    public ColorJugador getGanador() {
        return ganador;
    }

    public boolean isTerminada() {
        return ganador != null;
    }

    public String getMensaje() {
        return mensaje;
    }
}
