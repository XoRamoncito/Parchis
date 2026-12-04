package negocio.partida.impl;

import datos.PerfilDAOMemoria;
import dtos.ColorJugador;
import dtos.EstadoFicha;
import dtos.JugadorDTO;
import dtos.PartidaDTO;
import dtos.ResultadoDTO;
import negocio.comunicacion.IComunicacion;
import negocio.partida.ObservadorPartida;
import negocio.partida.PartidaException;
import negocio.perfiles.NegocioException;
import negocio.perfiles.PerfilBO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Dos "computadoras" (cada una con su fachada, su dado y su base de datos)
 * comparten la partida por un bus en memoria que entrega en orden.
 */
class FachadaPartidaTest {

    private static final List<JugadorDTO> JUGADORES = List.of(
            new JugadorDTO("Ramon", ColorJugador.ROJO, 1),
            new JugadorDTO("Gustavo", ColorJugador.AZUL, 2));

    /** Una computadora: su fachada, su dado, su perfil guardado y lo que le avisó la fachada. */
    static class Computadora implements ObservadorPartida {
        final DadoProgramado dado = new DadoProgramado();
        final PerfilBO perfiles = new PerfilBO(new PerfilDAOMemoria());
        final FachadaPartida fachada;
        final List<PartidaDTO> estados = new CopyOnWriteArrayList<>();
        final List<ResultadoDTO> resultados = new CopyOnWriteArrayList<>();

        Computadora(IComunicacion bus, JugadorDTO jugador) throws NegocioException {
            perfiles.obtenerOCrear(jugador); // CU-01 ya lo creó
            fachada = new FachadaPartida(bus, perfiles, dado);
            fachada.agregarObservador(this);
        }

        @Override
        public void partidaActualizada(PartidaDTO partida) {
            estados.add(partida);
        }

        @Override
        public void partidaTerminada(ResultadoDTO resultado) {
            resultados.add(resultado);
        }
    }

    private Computadora ramon;
    private Computadora gustavo;

    @BeforeEach
    void iniciarPartida() throws NegocioException {
        ComunicacionEnMemoria bus = new ComunicacionEnMemoria();
        ramon = new Computadora(bus, JUGADORES.get(0));
        gustavo = new Computadora(bus, JUGADORES.get(1));
        // CU-02: la sala avisa en las dos computadoras y cada una arranca su copia.
        ramon.fachada.comenzar(JUGADORES, "Ramon");
        gustavo.fachada.comenzar(JUGADORES, "Gustavo");
    }

    @Test
    void cu02LasDosComputadorasEmpiezanIgualYCadaUnaConoceSuColor() {
        assertEquals(ColorJugador.ROJO, ramon.fachada.getMiColor());
        assertEquals(ColorJugador.AZUL, gustavo.fachada.getMiColor());
        assertEquals(ColorJugador.ROJO, gustavo.fachada.consultarPartida().getTurno());
        assertEquals(8, gustavo.fachada.consultarPartida().getFichas().size());
    }

    @Test
    void cu03ElValorDelDadoViajaEnElEventoYLasDosVenLoMismo() throws PartidaException {
        ramon.dado.poner(5);
        ramon.fachada.lanzarDado();
        PartidaDTO enGustavo = gustavo.fachada.consultarPartida();
        assertEquals(5, enGustavo.getValorDado());
        assertEquals(ColorJugador.AZUL, enGustavo.getTurno());
        assertEquals(0, pasos(enGustavo, ColorJugador.ROJO, 0));
        assertEquals(pasos(ramon.fachada.consultarPartida(), ColorJugador.ROJO, 0), pasos(enGustavo, ColorJugador.ROJO, 0));
        assertFalse(gustavo.estados.isEmpty());
    }

    @Test
    void cu03A1FueraDeTurnoSeRechazaSinPublicarNada() {
        gustavo.dado.poner(5);
        PartidaException e = assertThrows(PartidaException.class, () -> gustavo.fachada.lanzarDado());
        assertEquals(PartidaException.Motivo.NO_ES_TU_TURNO, e.getMotivo());
        assertEquals(0, ramon.fachada.consultarPartida().getValorDado());
    }

    @Test
    void cu03ElegirFichaDesdeLaOtraComputadora() throws PartidaException {
        ramon.dado.poner(5);
        ramon.fachada.lanzarDado();          // Rojo sale
        gustavo.dado.poner(5);
        gustavo.fachada.lanzarDado();        // Azul sale
        ramon.dado.poner(5);
        ramon.fachada.lanzarDado();          // Rojo: sacar otra o mover la de afuera
        assertTrue(gustavo.fachada.consultarPartida().isDadoLanzado());
        ramon.fachada.moverFicha(2);
        assertEquals(0, pasos(gustavo.fachada.consultarPartida(), ColorJugador.ROJO, 2));
    }

    @Test
    void cu04AlAbandonarGanaElOtroYCadaUnoGuardaSuPartida() throws Exception {
        gustavo.fachada.abandonar();

        assertEquals(1, gustavo.resultados.size());
        ResultadoDTO deGustavo = gustavo.resultados.get(0);
        assertEquals(ResultadoDTO.Motivo.ABANDONASTE, deGustavo.getMotivo());
        assertFalse(deGustavo.isGane());
        assertEquals(1, deGustavo.getMiPerfil().getPartidasJugadas());
        assertEquals(0, deGustavo.getMiPerfil().getPartidasGanadas());

        assertEquals(1, ramon.resultados.size());
        ResultadoDTO deRamon = ramon.resultados.get(0);
        assertEquals(ResultadoDTO.Motivo.ABANDONO_DE_RIVALES, deRamon.getMotivo());
        assertTrue(deRamon.isGane());
        assertEquals(1, ramon.perfiles.consultar("Ramon").getPartidasGanadas());
        assertTrue(deRamon.getJugadores().get(1).isAbandono());
    }

    @Test
    void cu04QuienAbandonoYaNoPuedeJugar() throws PartidaException {
        gustavo.fachada.abandonar();
        assertEquals(PartidaException.Motivo.NO_ESTAS_EN_LA_PARTIDA,
                assertThrows(PartidaException.class, () -> gustavo.fachada.lanzarDado()).getMotivo());
    }

    @Test
    void cu05AlMeterLasCuatroFichasTerminaYSeGuardanLasEstadisticasDeCadaUno() throws Exception {
        for (int vuelta = 0; vuelta < 2000 && ramon.resultados.isEmpty(); vuelta++) {
            PartidaDTO estado = ramon.fachada.consultarPartida();
            if (estado.getTurno() == ColorJugador.AZUL) {
                gustavo.dado.poner(1);
                gustavo.fachada.lanzarDado();
                continue;
            }
            EstadoFicha objetivo = null;
            for (EstadoFicha ficha : estado.getFichas()) {
                if (ficha.getColor() == ColorJugador.ROJO && !ficha.estaEnMeta()
                        && (objetivo == null || ficha.getPasos() > objetivo.getPasos())) {
                    objetivo = ficha;
                }
            }
            ramon.dado.poner(objetivo.estaEnBase() ? 5 : Math.min(4, EstadoFicha.META - objetivo.getPasos()));
            if (ramon.fachada.lanzarDado().isDadoLanzado()) {
                ramon.fachada.moverFicha(objetivo.getNumero());
            }
        }
        ResultadoDTO deRamon = ramon.resultados.get(0);
        assertEquals(ResultadoDTO.Motivo.META, deRamon.getMotivo());
        assertTrue(deRamon.isGane());
        assertEquals(4, deRamon.getJugadores().get(0).getFichasEnMeta());
        assertEquals(1, deRamon.getMiPerfil().getPartidasGanadas());

        ResultadoDTO deGustavo = gustavo.resultados.get(0);
        assertEquals("Ramon", deGustavo.getGanador());
        assertFalse(deGustavo.isGane());
        assertEquals(1, deGustavo.getMiPerfil().getPartidasJugadas());
        assertEquals(0, deGustavo.getMiPerfil().getPartidasGanadas());
        assertNull(gustavo.fachada.consultarPartida().getTurno());
    }

    @Test
    void unaComputadoraSinJugadorEnLaPartidaSoloMira() throws Exception {
        ComunicacionEnMemoria bus = new ComunicacionEnMemoria();
        Computadora a = new Computadora(bus, JUGADORES.get(0));
        Computadora mirona = new Computadora(bus, new JugadorDTO("Ana", ColorJugador.VERDE, 3));
        a.fachada.comenzar(JUGADORES, "Ramon");
        mirona.fachada.comenzar(JUGADORES, null);
        a.dado.poner(5);
        a.fachada.lanzarDado();
        assertNotNull(mirona.fachada.consultarPartida());
        assertEquals(5, mirona.fachada.consultarPartida().getValorDado());
        assertEquals(PartidaException.Motivo.NO_ESTAS_EN_LA_PARTIDA,
                assertThrows(PartidaException.class, () -> mirona.fachada.lanzarDado()).getMotivo());
    }

    static int pasos(PartidaDTO partida, ColorJugador color, int numero) {
        return partida.getFichas().stream()
                .filter(f -> f.getColor() == color && f.getNumero() == numero)
                .findFirst().orElseThrow().getPasos();
    }
}
