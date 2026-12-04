package dtos;

import java.io.Serializable;

/** Cómo quedó un jugador al terminar: fichas en la meta, casillas que avanzó y si abandonó. */
public class ResultadoJugadorDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Puntos por cada casilla avanzada y por cada ficha en la meta. */
    public static final int PUNTOS_POR_CASILLA = 5;
    public static final int PUNTOS_POR_META = 100;

    private final String nombre;
    private final ColorJugador color;
    private final int fichasEnMeta;
    private final int casillasAvanzadas;
    private final boolean abandono;

    public ResultadoJugadorDTO(String nombre, ColorJugador color, int fichasEnMeta, int casillasAvanzadas, boolean abandono) {
        this.nombre = nombre;
        this.color = color;
        this.fichasEnMeta = fichasEnMeta;
        this.casillasAvanzadas = casillasAvanzadas;
        this.abandono = abandono;
    }

    public String getNombre() {
        return nombre;
    }

    public ColorJugador getColor() {
        return color;
    }

    public int getFichasEnMeta() {
        return fichasEnMeta;
    }

    public int getCasillasAvanzadas() {
        return casillasAvanzadas;
    }

    public boolean isAbandono() {
        return abandono;
    }

    /** Puntos de la partida: casillas avanzadas por 5 más 100 por cada ficha en la meta. */
    public int getPuntos() {
        return casillasAvanzadas * PUNTOS_POR_CASILLA + fichasEnMeta * PUNTOS_POR_META;
    }
}
