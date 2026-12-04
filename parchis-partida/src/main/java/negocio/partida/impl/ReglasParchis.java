package negocio.partida.impl;

import dtos.ColorJugador;
import dtos.EstadoFicha;
import dtos.PartidaDTO;
import negocio.partida.PartidaException;
import negocio.partida.PartidaException.Motivo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Las reglas del Parchís sobre la copia de la partida de una computadora. No
 * tira el dado ni conoce la red: recibe el valor que salió, así todas las
 * computadoras que aplican la misma jugada llegan al mismo estado.
 * <ul>
 *   <li>Todas las fichas empiezan en la base y se sale con un 5.</li>
 *   <li>La ficha avanza lo que marca el dado y entra a la meta con el número exacto.</li>
 *   <li>Caer sobre una ficha rival la regresa a su base, salvo en casilla segura
 *       (salidas y grises) o si son dos del mismo color (barrera).</li>
 *   <li>Dan otro tiro: sacar 6, capturar y meter una ficha a la meta; el tercer 6 seguido pierde el turno.</li>
 *   <li>Si no hay ficha que se pueda mover el turno pasa solo; si solo hay una opción, se mueve sola.</li>
 *   <li>Quien abandona deja el tablero; si queda un solo jugador, él gana (CU-04).</li>
 *   <li>Gana quien mete sus cuatro fichas a la meta (CU-05).</li>
 * </ul>
 */
public class ReglasParchis {

    public static final int FICHAS_POR_JUGADOR = 4;
    private static final int MAXIMO_SEISES = 3;

    private final List<ColorJugador> orden;
    private final Map<ColorJugador, String> nombres = new LinkedHashMap<>();
    private final Map<ColorJugador, int[]> pasos = new EnumMap<>(ColorJugador.class);
    private final List<ColorJugador> abandonaron = new ArrayList<>();

    private int indiceTurno;
    private int valorDado;
    private boolean dadoLanzado;
    private boolean tiroExtra;
    private int seisesSeguidos;
    private ColorJugador ganador;
    private String mensaje;
    private int version;

    public ReglasParchis(Map<ColorJugador, String> jugadoresEnOrden) {
        this.orden = new ArrayList<>(jugadoresEnOrden.keySet());
        nombres.putAll(jugadoresEnOrden);
        for (ColorJugador color : orden) {
            int[] fichas = new int[FICHAS_POR_JUGADOR];
            Arrays.fill(fichas, EstadoFicha.BASE);
            pasos.put(color, fichas);
        }
        mensaje = "Empieza " + nombres.get(orden.get(0)) + ". Lanza el dado.";
    }

    public String getNombre(ColorJugador color) {
        return nombres.get(color);
    }

    /** El color de ese jugador en la partida, o null si no está. */
    public ColorJugador colorDe(String nombre) {
        for (Map.Entry<ColorJugador, String> entrada : nombres.entrySet()) {
            if (entrada.getValue().equalsIgnoreCase(nombre)) {
                return entrada.getKey();
            }
        }
        return null;
    }

    public boolean abandono(ColorJugador color) {
        return abandonaron.contains(color);
    }

    public ColorJugador getGanador() {
        return ganador;
    }

    /** Revisa, sin cambiar nada, que el jugador pueda lanzar ahora. */
    public void comprobarLanzar(ColorJugador jugador) throws PartidaException {
        comprobarTurno(jugador);
        if (dadoLanzado) {
            throw new PartidaException(Motivo.YA_LANZASTE, "Ya lanzaste el dado: mueve una ficha.");
        }
    }

    /** Revisa, sin cambiar nada, que el jugador pueda mover esa ficha ahora. */
    public void comprobarMover(ColorJugador jugador, int numeroFicha) throws PartidaException {
        comprobarTurno(jugador);
        if (!dadoLanzado) {
            throw new PartidaException(Motivo.FALTA_LANZAR, "Primero lanza el dado.");
        }
        if (!fichasMovibles(jugador).contains(numeroFicha)) {
            throw new PartidaException(Motivo.FICHA_NO_MOVIBLE, "Esa ficha no se puede mover con un " + valorDado + ".");
        }
    }

    /** CU-03: aplica el lanzamiento del jugador en turno con el valor que salió. */
    public void lanzarDado(ColorJugador jugador, int valor) throws PartidaException {
        comprobarLanzar(jugador);
        if (valor < 1 || valor > 6) {
            throw new PartidaException(Motivo.DADO_INVALIDO, "El dado solo tiene valores del 1 al 6.");
        }
        tiroExtra = false;
        valorDado = valor;
        seisesSeguidos = valor == 6 ? seisesSeguidos + 1 : 0;
        String nombre = nombres.get(jugador);
        List<Integer> movibles = fichasMovibles(jugador);

        if (seisesSeguidos == MAXIMO_SEISES) {
            mensaje = nombre + " sacó tres 6 seguidos y pierde el turno.";
            pasarTurno();
        } else if (movibles.isEmpty()) {
            if (valor == 6) {
                tiroExtra = true;
                mensaje = nombre + " sacó 6: no puede mover, pero tiene otro tiro.";
            } else {
                mensaje = nombre + " sacó " + valor + " y no puede mover. Pasa el turno.";
                pasarTurno();
            }
        } else if (esUnicaOpcion(jugador, movibles)) {
            aplicarMovimiento(jugador, movibles.get(0), nombre + " sacó " + valor + " y ");
        } else {
            dadoLanzado = true;
            mensaje = nombre + " sacó " + valor + ". Elige una ficha.";
        }
        version++;
    }

    /** CU-03: mueve la ficha elegida lo que marcó el dado. */
    public void moverFicha(ColorJugador jugador, int numeroFicha) throws PartidaException {
        comprobarMover(jugador, numeroFicha);
        aplicarMovimiento(jugador, numeroFicha, nombres.get(jugador) + " ");
        version++;
    }

    /** CU-04: el jugador deja la partida; si era su turno pasa al siguiente y si queda uno solo, ese gana. */
    public void abandonar(ColorJugador jugador) throws PartidaException {
        if (jugador == null || !nombres.containsKey(jugador) || abandonaron.contains(jugador)) {
            throw new PartidaException(Motivo.NO_ESTAS_EN_LA_PARTIDA, "No estás en esta partida.");
        }
        if (ganador != null) {
            throw new PartidaException(Motivo.PARTIDA_TERMINADA, "La partida ya terminó.");
        }
        boolean eraSuTurno = orden.get(indiceTurno) == jugador;
        abandonaron.add(jugador);
        List<ColorJugador> activos = activos();
        if (activos.size() == 1) {
            ganador = activos.get(0);
            dadoLanzado = false;
            tiroExtra = false;
            mensaje = nombres.get(jugador) + " abandonó. " + nombres.get(ganador) + " gana la partida.";
        } else {
            mensaje = nombres.get(jugador) + " abandonó la partida.";
            if (eraSuTurno) {
                pasarTurno();
                mensaje += " Turno de " + nombres.get(orden.get(indiceTurno)) + ".";
            }
        }
        version++;
    }

    /** Mueve la ficha y decide si el jugador repite (6, captura o meta) o si pasa el turno. */
    private void aplicarMovimiento(ColorJugador jugador, int numeroFicha, String inicio) {
        int[] fichas = pasos.get(jugador);
        String detalle;
        boolean premio = false;

        if (fichas[numeroFicha] == EstadoFicha.BASE) {
            fichas[numeroFicha] = 0;
            detalle = "sacó una ficha de su base";
        } else {
            fichas[numeroFicha] += valorDado;
            detalle = "avanzó " + valorDado + (valorDado == 1 ? " casilla" : " casillas");
        }
        if (fichas[numeroFicha] == EstadoFicha.META) {
            detalle = "metió una ficha a la meta";
            premio = true;
        } else if (capturar(jugador, fichas[numeroFicha])) {
            detalle += " y capturó una ficha rival";
            premio = true;
        }
        dadoLanzado = false;

        if (todasEnMeta(fichas)) {
            ganador = jugador;
            tiroExtra = false;
            mensaje = nombres.get(jugador) + " metió sus cuatro fichas y ganó la partida.";
        } else if (valorDado == 6 || premio) {
            tiroExtra = true;
            mensaje = inicio + detalle + ". Tiene otro tiro.";
        } else {
            mensaje = inicio + detalle + ".";
            pasarTurno();
        }
    }

    /** true si no hay nada que elegir: una sola ficha movible, o todas las movibles están en la base. */
    private boolean esUnicaOpcion(ColorJugador jugador, List<Integer> movibles) {
        if (movibles.size() == 1) {
            return true;
        }
        int[] fichas = pasos.get(jugador);
        for (int numero : movibles) {
            if (fichas[numero] != EstadoFicha.BASE) {
                return false;
            }
        }
        return true;
    }

    public PartidaDTO aDTO() {
        List<EstadoFicha> fichas = new ArrayList<>();
        for (ColorJugador color : activos()) {
            int[] suyas = pasos.get(color);
            for (int i = 0; i < suyas.length; i++) {
                fichas.add(new EstadoFicha(color, i, suyas[i]));
            }
        }
        ColorJugador turno = ganador != null ? null : orden.get(indiceTurno);
        List<Integer> movibles = dadoLanzado ? fichasMovibles(turno) : List.of();
        return new PartidaDTO(version, nombres, abandonaron, fichas, turno, valorDado, dadoLanzado,
                tiroExtra, movibles, ganador, mensaje);
    }

    /** Fichas en la meta de un jugador. */
    public int fichasEnMeta(ColorJugador color) {
        int cuantas = 0;
        for (int paso : pasos.get(color)) {
            if (paso == EstadoFicha.META) {
                cuantas++;
            }
        }
        return cuantas;
    }

    /** Casillas que avanzaron entre todas sus fichas (salir de la base cuenta como cero). */
    public int casillasAvanzadas(ColorJugador color) {
        int total = 0;
        for (int paso : pasos.get(color)) {
            total += Math.max(paso, 0);
        }
        return total;
    }

    public List<ColorJugador> getOrden() {
        return List.copyOf(orden);
    }

    private List<ColorJugador> activos() {
        List<ColorJugador> activos = new ArrayList<>(orden);
        activos.removeAll(abandonaron);
        return activos;
    }

    private void comprobarTurno(ColorJugador jugador) throws PartidaException {
        if (ganador != null) {
            throw new PartidaException(Motivo.PARTIDA_TERMINADA, "La partida ya terminó.");
        }
        if (jugador == null || !nombres.containsKey(jugador) || abandonaron.contains(jugador)) {
            throw new PartidaException(Motivo.NO_ESTAS_EN_LA_PARTIDA, "No estás en esta partida.");
        }
        if (orden.get(indiceTurno) != jugador) {
            throw new PartidaException(Motivo.NO_ES_TU_TURNO,
                    "No es tu turno: le toca a " + nombres.get(orden.get(indiceTurno)) + ".");
        }
    }

    private List<Integer> fichasMovibles(ColorJugador jugador) {
        List<Integer> movibles = new ArrayList<>();
        int[] fichas = pasos.get(jugador);
        for (int i = 0; i < fichas.length; i++) {
            if (fichas[i] == EstadoFicha.BASE) {
                if (valorDado == 5) {
                    movibles.add(i);
                }
            } else if (fichas[i] != EstadoFicha.META && fichas[i] + valorDado <= EstadoFicha.META) {
                movibles.add(i);
            }
        }
        return movibles;
    }

    /** Regresa a su base a la ficha rival que esté sola donde cayó la ficha. */
    private boolean capturar(ColorJugador jugador, int pasosFicha) {
        if (pasosFicha > EstadoFicha.FIN_RECORRIDO) {
            return false;
        }
        int casilla = new EstadoFicha(jugador, 0, pasosFicha).getCasilla();
        if (esCasillaSegura(casilla)) {
            return false;
        }
        boolean capturo = false;
        for (ColorJugador rival : activos()) {
            if (rival == jugador) {
                continue;
            }
            int[] suyas = pasos.get(rival);
            List<Integer> enLaCasilla = new ArrayList<>();
            for (int i = 0; i < suyas.length; i++) {
                EstadoFicha ficha = new EstadoFicha(rival, i, suyas[i]);
                if (ficha.estaEnRecorrido() && ficha.getCasilla() == casilla) {
                    enLaCasilla.add(i);
                }
            }
            // Dos fichas del mismo color forman barrera y no se pueden capturar.
            if (enLaCasilla.size() == 1) {
                suyas[enLaCasilla.get(0)] = EstadoFicha.BASE;
                capturo = true;
            }
        }
        return capturo;
    }

    /** Son seguras las salidas (de color) y las casillas grises: ahí no se captura. */
    public static boolean esCasillaSegura(int casilla) {
        int resto = casilla % 17;
        return resto == 4 || resto == 11 || resto == 16;
    }

    private static boolean todasEnMeta(int[] fichas) {
        for (int ficha : fichas) {
            if (ficha != EstadoFicha.META) {
                return false;
            }
        }
        return true;
    }

    /** El turno pasa al siguiente jugador que no haya abandonado. */
    private void pasarTurno() {
        do {
            indiceTurno = (indiceTurno + 1) % orden.size();
        } while (abandonaron.contains(orden.get(indiceTurno)));
        seisesSeguidos = 0;
        dadoLanzado = false;
        tiroExtra = false;
    }
}
