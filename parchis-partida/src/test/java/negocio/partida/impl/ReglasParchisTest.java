package negocio.partida.impl;

import dtos.ColorJugador;
import dtos.EstadoFicha;
import dtos.PartidaDTO;
import negocio.partida.PartidaException;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CU-03 y CU-04 sobre las reglas. Rojo (Ramon) sale en la casilla 38 y Azul
 * (Gustavo) en la 55. Los tiros se reparten en el orden en que se lanzan.
 */
class ReglasParchisTest {

    private static final ColorJugador ROJO = ColorJugador.ROJO;
    private static final ColorJugador AZUL = ColorJugador.AZUL;
    private static final ColorJugador VERDE = ColorJugador.VERDE;

    private static ReglasParchis partida(ColorJugador... colores) {
        String[] nombres = {"Ramon", "Gustavo", "Norberto", "Ana"};
        Map<ColorJugador, String> jugadores = new LinkedHashMap<>();
        for (int i = 0; i < colores.length; i++) {
            jugadores.put(colores[i], nombres[i]);
        }
        return new ReglasParchis(jugadores);
    }

    private static ReglasParchis partida() {
        return partida(ROJO, AZUL);
    }

    private static int pasos(ReglasParchis reglas, ColorJugador color, int numero) {
        for (EstadoFicha ficha : reglas.aDTO().getFichas()) {
            if (ficha.getColor() == color && ficha.getNumero() == numero) {
                return ficha.getPasos();
            }
        }
        throw new AssertionError("No existe la ficha");
    }

    /** Lanza el jugador en turno con cada uno de los valores. */
    private static void lanzar(ReglasParchis reglas, int... valores) throws PartidaException {
        for (int valor : valores) {
            reglas.lanzarDado(reglas.aDTO().getTurno(), valor);
        }
    }

    @Test
    void empiezaElPrimeroConTodasLasFichasEnLaBase() {
        PartidaDTO estado = partida().aDTO();
        assertEquals(ROJO, estado.getTurno());
        assertEquals(8, estado.getFichas().size());
        assertTrue(estado.getFichas().stream().allMatch(EstadoFicha::estaEnBase));
    }

    @Test
    void sinUnCincoNoSeSaleDeLaBaseYElTurnoPasa() throws PartidaException {
        ReglasParchis reglas = partida();
        lanzar(reglas, 3);
        assertEquals(EstadoFicha.BASE, pasos(reglas, ROJO, 0));
        assertEquals(AZUL, reglas.aDTO().getTurno());
    }

    @Test
    void conUnCincoLaFichaSaleSola() throws PartidaException {
        ReglasParchis reglas = partida();
        lanzar(reglas, 5);
        assertEquals(0, pasos(reglas, ROJO, 0));
        assertEquals(AZUL, reglas.aDTO().getTurno());
    }

    @Test
    void conDosOpcionesElJugadorEligeLaFicha() throws PartidaException {
        ReglasParchis reglas = partida();
        lanzar(reglas, 5, 5, 5);
        PartidaDTO estado = reglas.aDTO();
        assertTrue(estado.isDadoLanzado());
        assertEquals(List.of(0, 1, 2, 3), estado.getFichasMovibles());
        reglas.moverFicha(ROJO, 1);
        assertEquals(0, pasos(reglas, ROJO, 1));
        assertEquals(AZUL, reglas.aDTO().getTurno());
    }

    @Test
    void a1NoSePuedeJugarFueraDeTurno() {
        ReglasParchis reglas = partida();
        PartidaException e = assertThrows(PartidaException.class, () -> reglas.lanzarDado(AZUL, 5));
        assertEquals(PartidaException.Motivo.NO_ES_TU_TURNO, e.getMotivo());
        assertEquals(0, reglas.aDTO().getValorDado());
    }

    @Test
    void noSePuedeMoverSinLanzarNiLanzarDosVeces() throws PartidaException {
        ReglasParchis reglas = partida();
        assertEquals(PartidaException.Motivo.FALTA_LANZAR,
                assertThrows(PartidaException.class, () -> reglas.moverFicha(ROJO, 0)).getMotivo());
        lanzar(reglas, 5, 5, 5);
        assertEquals(PartidaException.Motivo.YA_LANZASTE,
                assertThrows(PartidaException.class, () -> reglas.lanzarDado(ROJO, 4)).getMotivo());
    }

    @Test
    void a3NoSePuedeMoverUnaFichaQueNoAlcanza() throws PartidaException {
        ReglasParchis reglas = partida();
        lanzar(reglas, 5, 5, 6);              // Rojo sale, Azul sale, Rojo 6 (tiro extra)
        lanzar(reglas, 5);                    // Rojo: puede sacar otra o mover la de afuera
        assertEquals(PartidaException.Motivo.FICHA_NO_MOVIBLE,
                assertThrows(PartidaException.class, () -> reglas.moverFicha(ROJO, 7)).getMotivo());
    }

    @Test
    void elDadoSoloTieneDelUnoAlSeis() {
        ReglasParchis reglas = partida();
        assertEquals(PartidaException.Motivo.DADO_INVALIDO,
                assertThrows(PartidaException.class, () -> reglas.lanzarDado(ROJO, 7)).getMotivo());
    }

    @Test
    void a2UnSeisDaOtroTiroYConservaElTurno() throws PartidaException {
        ReglasParchis reglas = partida();
        lanzar(reglas, 5, 5, 6);
        assertTrue(reglas.aDTO().isTiroExtra());
        assertEquals(ROJO, reglas.aDTO().getTurno());
        assertEquals(6, pasos(reglas, ROJO, 0));
    }

    @Test
    void elTercerSeisSeguidoPierdeElTurno() throws PartidaException {
        ReglasParchis reglas = partida();
        lanzar(reglas, 5, 5, 6, 6, 6);
        assertEquals(AZUL, reglas.aDTO().getTurno());
        assertEquals(12, pasos(reglas, ROJO, 0));
    }

    @Test
    void capturarRegresaLaFichaRivalASuBaseYDaOtroTiro() throws PartidaException {
        // Azul queda en su paso 3 (casilla 58) y Rojo llega ahí con 6 + 6 + 4 + 4 = 20 pasos.
        ReglasParchis reglas = partida();
        lanzar(reglas, 5, 5, 6, 6, 4, 3, 4);
        assertEquals(20, pasos(reglas, ROJO, 0));
        assertEquals(EstadoFicha.BASE, pasos(reglas, AZUL, 0));
        assertTrue(reglas.aDTO().isTiroExtra());
    }

    @Test
    void dosFichasDelMismoColorFormanBarrera() throws PartidaException {
        ReglasParchis reglas = partida();
        lanzar(reglas, 5, 5, 6, 2, 5);
        reglas.moverFicha(AZUL, 1);
        lanzar(reglas, 4, 3);
        reglas.moverFicha(AZUL, 0);
        lanzar(reglas, 4, 3);
        reglas.moverFicha(AZUL, 1);
        lanzar(reglas, 4);
        assertEquals(20, pasos(reglas, ROJO, 0));
        assertEquals(3, pasos(reglas, AZUL, 0));
        assertEquals(3, pasos(reglas, AZUL, 1));
    }

    @Test
    void enLasSalidasYLasGrisesNoSeCaptura() {
        assertTrue(ReglasParchis.esCasillaSegura(ROJO.getCasillaSalida()));
        assertTrue(ReglasParchis.esCasillaSegura(11));
        assertFalse(ReglasParchis.esCasillaSegura(58));
    }

    @Test
    void cu05QuienMeteSusCuatroFichasALaMetaGana() throws PartidaException {
        ReglasParchis reglas = partida();
        jugarHastaQueGaneRojo(reglas);
        PartidaDTO fin = reglas.aDTO();
        assertEquals(ROJO, fin.getGanador());
        assertTrue(fin.isTerminada());
        assertNull(fin.getTurno());
        assertEquals(4, reglas.fichasEnMeta(ROJO));
        assertEquals(4 * EstadoFicha.META, reglas.casillasAvanzadas(ROJO));
        assertEquals(PartidaException.Motivo.PARTIDA_TERMINADA,
                assertThrows(PartidaException.class, () -> reglas.lanzarDado(AZUL, 5)).getMotivo());
    }

    /** Rojo lleva sus fichas una por una a la meta con tiros de 4 (5 para salir); Azul siempre saca 1. */
    static void jugarHastaQueGaneRojo(ReglasParchis reglas) throws PartidaException {
        for (int vuelta = 0; vuelta < 2000 && reglas.getGanador() == null; vuelta++) {
            PartidaDTO estado = reglas.aDTO();
            if (estado.getTurno() == AZUL) {
                reglas.lanzarDado(AZUL, 1);
                continue;
            }
            EstadoFicha objetivo = null;
            for (EstadoFicha ficha : estado.getFichas()) {
                if (ficha.getColor() == ROJO && !ficha.estaEnMeta() && (objetivo == null || ficha.getPasos() > objetivo.getPasos())) {
                    objetivo = ficha;
                }
            }
            int valor = objetivo.estaEnBase() ? 5 : Math.min(4, EstadoFicha.META - objetivo.getPasos());
            reglas.lanzarDado(ROJO, valor);
            if (reglas.aDTO().isDadoLanzado()) {
                reglas.moverFicha(ROJO, objetivo.getNumero());
            }
        }
    }

    @Test
    void a4ConUnSoloRivalQueAbandonaGanaElOtro() throws PartidaException {
        ReglasParchis reglas = partida();
        reglas.abandonar(AZUL);
        PartidaDTO estado = reglas.aDTO();
        assertEquals(ROJO, estado.getGanador());
        assertNull(estado.getTurno());
        assertEquals(List.of(AZUL), estado.getAbandonaron());
        assertEquals(4, estado.getFichas().size());
    }

    @Test
    void cu04SiAbandonaElDelTurnoElTurnoPasaYSusFichasSalen() throws PartidaException {
        ReglasParchis reglas = partida(ROJO, AZUL, VERDE);
        reglas.abandonar(ROJO);
        PartidaDTO estado = reglas.aDTO();
        assertNull(estado.getGanador());
        assertEquals(AZUL, estado.getTurno());
        assertTrue(estado.getFichas().stream().noneMatch(f -> f.getColor() == ROJO));
        lanzar(reglas, 3, 3);                  // Azul y Verde no salen
        assertEquals(AZUL, reglas.aDTO().getTurno()); // Rojo ya no recibe turno
    }

    @Test
    void cu04QuienAbandonoNoPuedeVolverAJugar() throws PartidaException {
        ReglasParchis reglas = partida(ROJO, AZUL, VERDE);
        reglas.abandonar(AZUL);
        assertEquals(PartidaException.Motivo.NO_ESTAS_EN_LA_PARTIDA,
                assertThrows(PartidaException.class, () -> reglas.abandonar(AZUL)).getMotivo());
    }
}
