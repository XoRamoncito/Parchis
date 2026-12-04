package negocio.partida.impl;

import dtos.ColorJugador;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.PartidaDTO;
import dtos.PerfilDTO;
import dtos.ResultadoDTO;
import dtos.ResultadoJugadorDTO;
import negocio.comunicacion.IComunicacion;
import negocio.partida.IFachadaPartida;
import negocio.partida.ObservadorPartida;
import negocio.partida.PartidaException;
import negocio.partida.PartidaException.Motivo;
import negocio.perfiles.NegocioException;
import negocio.perfiles.PerfilBO;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Subsistema Partida en el estilo basado en eventos. Cada computadora tiene su
 * copia de la partida (ReglasParchis) y nadie la cambia directamente: cada
 * jugada se publica en el bus como una solicitud y todas las computadoras la
 * aplican en el orden que puso el bus, con las mismas reglas. El dado lo tira
 * la computadora de quien está en turno y el valor viaja en el evento, así
 * todas llegan al mismo tablero sin que nadie haga de servidor.
 *
 * Al terminar la partida (CU-05), o al abandonarla (CU-04), cada computadora
 * guarda las estadísticas de su propio jugador en su base de datos.
 */
public class FachadaPartida implements IFachadaPartida {

    public static final String SOLICITUD_LANZAR = "SolicitudLanzarDado";
    public static final String SOLICITUD_MOVER = "SolicitudMoverFicha";
    public static final String SOLICITUD_ABANDONAR = "SolicitudAbandonar";
    private static final long ESPERA_SEGUNDOS = 5;

    /** Lo que viaja en cada evento de la partida: a qué partida va, quién juega y el valor (dado o ficha). */
    record Jugada(int partida, ColorJugador color, int valor) implements Serializable {
    }

    private final IComunicacion comunicacion;
    private final PerfilBO perfiles;
    private final IDado dado;
    private final List<ObservadorPartida> observadores = new CopyOnWriteArrayList<>();
    private final String idAplicacion = UUID.randomUUID().toString().substring(0, 8);
    private final AtomicLong contador = new AtomicLong();
    private final Map<String, CompletableFuture<Optional<PartidaException>>> pendientes = new ConcurrentHashMap<>();
    private final Object candado = new Object();

    private ReglasParchis reglas;
    private int numeroPartida;
    private String jugadorLocal;
    private ColorJugador miColor;
    private boolean resultadoEntregado;

    public FachadaPartida(IComunicacion comunicacion, PerfilBO perfiles, IDado dado) {
        this.comunicacion = comunicacion;
        this.perfiles = perfiles;
        this.dado = dado;
        comunicacion.suscribirse(SOLICITUD_LANZAR, this::aplicarLanzamiento);
        comunicacion.suscribirse(SOLICITUD_MOVER, this::aplicarMovimiento);
        comunicacion.suscribirse(SOLICITUD_ABANDONAR, this::aplicarAbandono);
    }

    @Override
    public void comenzar(List<JugadorDTO> jugadores, String jugadorLocal) {
        Map<ColorJugador, String> enOrden = new LinkedHashMap<>();
        for (JugadorDTO jugador : jugadores) {
            enOrden.put(jugador.getColor(), jugador.getNombre());
        }
        PartidaDTO inicio;
        synchronized (candado) {
            numeroPartida++;
            reglas = new ReglasParchis(enOrden);
            this.jugadorLocal = jugadorLocal;
            miColor = jugadorLocal == null ? null : reglas.colorDe(jugadorLocal);
            resultadoEntregado = false;
            inicio = reglas.aDTO();
        }
        avisar(inicio);
    }

    @Override
    public PartidaDTO lanzarDado() throws PartidaException {
        Jugada jugada;
        synchronized (candado) {
            comprobarQueJuego();
            reglas.comprobarLanzar(miColor);
            jugada = new Jugada(numeroPartida, miColor, dado.tirar());
        }
        esperar(publicar(SOLICITUD_LANZAR, jugada));
        return consultarPartida();
    }

    @Override
    public PartidaDTO moverFicha(int numeroFicha) throws PartidaException {
        Jugada jugada;
        synchronized (candado) {
            comprobarQueJuego();
            reglas.comprobarMover(miColor, numeroFicha);
            jugada = new Jugada(numeroPartida, miColor, numeroFicha);
        }
        esperar(publicar(SOLICITUD_MOVER, jugada));
        return consultarPartida();
    }

    @Override
    public PartidaDTO abandonar() throws PartidaException {
        Jugada jugada;
        synchronized (candado) {
            comprobarQueJuego();
            if (reglas.getGanador() != null) {
                throw new PartidaException(Motivo.PARTIDA_TERMINADA, "La partida ya terminó.");
            }
            jugada = new Jugada(numeroPartida, miColor, 0);
        }
        esperar(publicar(SOLICITUD_ABANDONAR, jugada));
        return consultarPartida();
    }

    @Override
    public PartidaDTO consultarPartida() {
        synchronized (candado) {
            return reglas == null ? null : reglas.aDTO();
        }
    }

    @Override
    public ColorJugador getMiColor() {
        synchronized (candado) {
            return miColor;
        }
    }

    @Override
    public void agregarObservador(ObservadorPartida observador) {
        observadores.add(observador);
    }

    private void comprobarQueJuego() throws PartidaException {
        if (reglas == null) {
            throw new PartidaException(Motivo.NO_HAY_PARTIDA, "No hay una partida en curso.");
        }
        if (miColor == null || reglas.abandono(miColor)) {
            throw new PartidaException(Motivo.NO_ESTAS_EN_LA_PARTIDA, "No estás en esta partida.");
        }
    }

    /** Una jugada que llega del bus. Se aplica igual en todas las computadoras, en el orden del bus. */
    private interface Aplicacion {
        void aplicar(ReglasParchis reglas, Jugada jugada) throws PartidaException;
    }

    private void aplicarLanzamiento(MensajeDTO evento) {
        aplicar(evento, (r, j) -> r.lanzarDado(j.color(), j.valor()));
    }

    private void aplicarMovimiento(MensajeDTO evento) {
        aplicar(evento, (r, j) -> r.moverFicha(j.color(), j.valor()));
    }

    private void aplicarAbandono(MensajeDTO evento) {
        aplicar(evento, (r, j) -> r.abandonar(j.color()));
    }

    private void aplicar(MensajeDTO evento, Aplicacion aplicacion) {
        Jugada jugada = (Jugada) evento.getDatos();
        PartidaException rechazo = null;
        PartidaDTO partida = null;
        boolean terminoParaMi = false;
        synchronized (candado) {
            if (reglas == null || jugada.partida() != numeroPartida) {
                rechazo = new PartidaException(Motivo.NO_HAY_PARTIDA, "Esa jugada es de una partida que ya no está.");
            } else {
                try {
                    aplicacion.aplicar(reglas, jugada);
                    partida = reglas.aDTO();
                    terminoParaMi = !resultadoEntregado && miColor != null
                            && (reglas.getGanador() != null || reglas.abandono(miColor));
                    if (terminoParaMi) {
                        resultadoEntregado = true;
                    }
                } catch (PartidaException e) {
                    rechazo = e;
                }
            }
        }
        CompletableFuture<Optional<PartidaException>> pendiente = pendientes.remove(evento.getOrigen());
        if (partida != null) {
            avisar(partida);
        }
        if (terminoParaMi) {
            ResultadoDTO resultado = cerrarPartida();
            for (ObservadorPartida observador : observadores) {
                observador.partidaTerminada(resultado);
            }
        }
        if (pendiente != null) {
            pendiente.complete(Optional.ofNullable(rechazo));
        }
    }

    /**
     * CU-05: la partida terminó para el jugador de esta computadora. Guarda su
     * partida jugada (y ganada, si ganó) en su perfil y arma el resultado.
     */
    private ResultadoDTO cerrarPartida() {
        String ganador;
        ColorJugador colorGanador;
        ResultadoDTO.Motivo motivo;
        List<ResultadoJugadorDTO> jugadores = new ArrayList<>();
        String nombre;
        synchronized (candado) {
            colorGanador = reglas.getGanador();
            ganador = colorGanador == null ? null : reglas.getNombre(colorGanador);
            nombre = jugadorLocal;
            if (reglas.abandono(miColor)) {
                motivo = ResultadoDTO.Motivo.ABANDONASTE;
            } else if (reglas.fichasEnMeta(colorGanador) == ReglasParchis.FICHAS_POR_JUGADOR) {
                motivo = ResultadoDTO.Motivo.META;
            } else {
                motivo = ResultadoDTO.Motivo.ABANDONO_DE_RIVALES;
            }
            for (ColorJugador color : reglas.getOrden()) {
                jugadores.add(new ResultadoJugadorDTO(reglas.getNombre(color), color, reglas.fichasEnMeta(color),
                        reglas.casillasAvanzadas(color), reglas.abandono(color)));
            }
        }
        boolean gane = motivo != ResultadoDTO.Motivo.ABANDONASTE && nombre.equalsIgnoreCase(ganador);
        PerfilDTO perfil = null;
        try {
            perfil = perfiles.registrarPartida(nombre, gane);
        } catch (NegocioException e) {
            System.err.println(e.getMessage() + ": " + e.getCause());
        }
        return new ResultadoDTO(motivo, ganador, colorGanador, nombre, jugadores, perfil);
    }

    private void avisar(PartidaDTO partida) {
        for (ObservadorPartida observador : observadores) {
            observador.partidaActualizada(partida);
        }
    }

    /** Publica la solicitud y devuelve la respuesta pendiente (se guarda antes de enviar, por si el bus responde enseguida). */
    private CompletableFuture<Optional<PartidaException>> publicar(String tipo, Jugada jugada) {
        String id = idAplicacion + "-" + contador.incrementAndGet();
        CompletableFuture<Optional<PartidaException>> respuesta = new CompletableFuture<>();
        pendientes.put(id, respuesta);
        comunicacion.enviar(new MensajeDTO(tipo, id, jugada));
        return respuesta;
    }

    private void esperar(CompletableFuture<Optional<PartidaException>> respuesta) throws PartidaException {
        try {
            Optional<PartidaException> rechazo = respuesta.get(ESPERA_SEGUNDOS, TimeUnit.SECONDS);
            if (rechazo.isPresent()) {
                throw rechazo.get();
            }
        } catch (TimeoutException | ExecutionException e) {
            pendientes.values().remove(respuesta);
            throw new PartidaException(Motivo.SIN_RESPUESTA, "El bus de eventos no respondió. Revisa la conexión.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PartidaException(Motivo.SIN_RESPUESTA, "Se interrumpió la espera del bus.");
        }
    }
}
