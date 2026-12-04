package negocio.partida.impl;

import dtos.ColorJugador;
import dtos.JugadorDTO;
import dtos.PartidaDTO;
import negocio.comunicacion.eventos.BusEventosRed;
import negocio.comunicacion.eventos.RelevoEventos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** La partida entre dos computadoras conectadas por el bus de eventos real (sockets). */
class FachadaPartidaEnRedTest {

    private static final List<JugadorDTO> JUGADORES = List.of(
            new JugadorDTO("Ramon", ColorJugador.ROJO, 1),
            new JugadorDTO("Gustavo", ColorJugador.AZUL, 2));
    private static int siguientePuerto = 5330;
    private int puerto;
    private RelevoEventos relevo;

    @BeforeEach
    void arrancarBus() throws Exception {
        puerto = siguientePuerto++;
        relevo = new RelevoEventos(puerto);
        relevo.iniciarEnSegundoPlano();
    }

    @AfterEach
    void detenerBus() throws Exception {
        relevo.detener();
    }

    private FachadaPartidaTest.Computadora computadora(JugadorDTO jugador) throws Exception {
        BusEventosRed bus = new BusEventosRed();
        FachadaPartidaTest.Computadora computadora = new FachadaPartidaTest.Computadora(bus, jugador);
        bus.conectar("localhost", puerto);
        computadora.fachada.comenzar(JUGADORES, jugador.getNombre());
        return computadora;
    }

    private static void esperarVersion(FachadaPartidaTest.Computadora c, int version) throws InterruptedException {
        for (int i = 0; i < 60 && c.fachada.consultarPartida().getVersion() < version; i++) {
            Thread.sleep(50);
        }
    }

    @Test
    void lanzarEnUnaComputadoraMueveLaFichaEnLaOtra() throws Exception {
        FachadaPartidaTest.Computadora ramon = computadora(JUGADORES.get(0));
        FachadaPartidaTest.Computadora gustavo = computadora(JUGADORES.get(1));

        ramon.dado.poner(5);
        ramon.fachada.lanzarDado();
        esperarVersion(gustavo, 1);
        PartidaDTO enGustavo = gustavo.fachada.consultarPartida();
        assertEquals(5, enGustavo.getValorDado());
        assertEquals(0, FachadaPartidaTest.pasos(enGustavo, ColorJugador.ROJO, 0));
        assertEquals(ColorJugador.AZUL, enGustavo.getTurno());

        gustavo.dado.poner(3);
        gustavo.fachada.lanzarDado();
        esperarVersion(ramon, 2);
        assertEquals(3, ramon.fachada.consultarPartida().getValorDado());
        assertEquals(ColorJugador.ROJO, ramon.fachada.consultarPartida().getTurno());
    }

    @Test
    void abandonarEnRedTerminaLaPartidaEnLaOtraComputadora() throws Exception {
        FachadaPartidaTest.Computadora ramon = computadora(JUGADORES.get(0));
        FachadaPartidaTest.Computadora gustavo = computadora(JUGADORES.get(1));
        ramon.fachada.abandonar();
        for (int i = 0; i < 60 && gustavo.resultados.isEmpty(); i++) {
            Thread.sleep(50);
        }
        assertEquals(1, gustavo.resultados.size());
        assertEquals("Gustavo", gustavo.resultados.get(0).getGanador());
        assertEquals(1, gustavo.perfiles.consultar("Gustavo").getPartidasGanadas());
    }
}
