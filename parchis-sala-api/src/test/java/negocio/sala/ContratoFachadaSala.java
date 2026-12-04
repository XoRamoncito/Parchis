package negocio.sala;

import dtos.ColorJugador;
import dtos.JugadorDTO;
import dtos.SalaDTO;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El mismo escenario del CU-01 contra cualquier IFachadaSala (ejercicio 6).
 * Lo cumplen el mock (Hito 2A) y el subsistema real FachadaSala (Hito 2B).
 */
public abstract class ContratoFachadaSala {

    /** Una sala nueva y vacía. */
    protected abstract IFachadaSala crearFachada();

    @Test
    void flujoNormalRegistraAlJugadorYLoMuestraEnLaSala() throws SalaException {
        IFachadaSala sala = crearFachada();
        SalaDTO resultado = sala.registrarJugador(new JugadorDTO("Ramon", ColorJugador.ROJO, 2));
        assertEquals(1, resultado.getJugadores().size());
        assertEquals("Ramon", resultado.getJugadores().get(0).getNombre());
        assertEquals(ColorJugador.ROJO, resultado.getJugadores().get(0).getColor());
    }

    @Test
    void a1NombreVacioNoSeRegistra() {
        IFachadaSala sala = crearFachada();
        SalaException e = assertThrows(SalaException.class, () -> sala.registrarJugador(new JugadorDTO("  ", ColorJugador.ROJO, 1)));
        assertEquals(SalaException.Motivo.NOMBRE_INVALIDO, e.getMotivo());
        assertTrue(sala.consultarSala().getJugadores().isEmpty());
    }

    @Test
    void a2ColorOcupadoOfreceLosLibresYNoRegistra() throws SalaException {
        IFachadaSala sala = crearFachada();
        sala.registrarJugador(new JugadorDTO("Gustavo", ColorJugador.AZUL, 1));
        SalaException e = assertThrows(SalaException.class, () -> sala.registrarJugador(new JugadorDTO("Ramon", ColorJugador.AZUL, 2)));
        assertEquals(SalaException.Motivo.COLOR_OCUPADO, e.getMotivo());
        assertEquals(EnumSet.of(ColorJugador.ROJO, ColorJugador.VERDE, ColorJugador.AMARILLO), e.getColoresLibres());
        assertEquals(1, sala.consultarSala().getJugadores().size());
    }

    @Test
    void a3SalaLlenaNoRegistraAlQuintoJugador() throws SalaException {
        IFachadaSala sala = crearFachada();
        ColorJugador[] colores = ColorJugador.values();
        for (int i = 0; i < colores.length; i++) {
            sala.registrarJugador(new JugadorDTO("J" + i, colores[i], 1));
        }
        SalaException e = assertThrows(SalaException.class, () -> sala.registrarJugador(new JugadorDTO("Ramon", ColorJugador.ROJO, 1)));
        assertEquals(SalaException.Motivo.SALA_LLENA, e.getMotivo());
    }

    @Test
    void avisaALosObservadoresCuandoAlguienLlegaOSeMarcaListo() throws SalaException {
        IFachadaSala sala = crearFachada();
        List<SalaDTO> avisos = new ArrayList<>();
        sala.agregarObservador(avisos::add);
        sala.registrarJugador(new JugadorDTO("Ramon", ColorJugador.ROJO, 2));
        sala.marcarListo("Ramon");
        assertEquals(2, avisos.size());
        assertTrue(avisos.get(1).getJugadores().get(0).isListo());
    }

    @Test
    void cu02ConTodosListosIniciaLaPartidaConLosJugadoresEnOrden() throws SalaException {
        IFachadaSala sala = crearFachada();
        List<SalaDTO> inicios = new ArrayList<>();
        sala.agregarObservador(new ObservadorSala() {
            @Override
            public void salaActualizada(SalaDTO s) {
            }

            @Override
            public void partidaIniciada(SalaDTO s) {
                inicios.add(s);
            }
        });
        sala.registrarJugador(new JugadorDTO("Ramon", ColorJugador.ROJO, 1));
        sala.registrarJugador(new JugadorDTO("Gustavo", ColorJugador.AZUL, 2));
        sala.marcarListo("Ramon");
        sala.marcarListo("Gustavo");
        SalaDTO despues = sala.iniciarPartida("Gustavo");
        assertEquals(1, inicios.size());
        assertEquals("Ramon", inicios.get(0).getJugadores().get(0).getNombre());
        assertEquals("Gustavo", inicios.get(0).getJugadores().get(1).getNombre());
        assertTrue(despues.getJugadores().stream().noneMatch(JugadorDTO::isListo));
    }

    @Test
    void cu02A1ConUnSoloJugadorNoSeIniciaLaPartida() throws SalaException {
        IFachadaSala sala = crearFachada();
        sala.registrarJugador(new JugadorDTO("Ramon", ColorJugador.ROJO, 1));
        sala.marcarListo("Ramon");
        SalaException e = assertThrows(SalaException.class, () -> sala.iniciarPartida("Ramon"));
        assertEquals(SalaException.Motivo.FALTAN_JUGADORES, e.getMotivo());
    }

    @Test
    void cu02A2SiAlguienNoEstaListoNoSeIniciaLaPartida() throws SalaException {
        IFachadaSala sala = crearFachada();
        sala.registrarJugador(new JugadorDTO("Ramon", ColorJugador.ROJO, 1));
        sala.registrarJugador(new JugadorDTO("Gustavo", ColorJugador.AZUL, 2));
        sala.marcarListo("Ramon");
        SalaException e = assertThrows(SalaException.class, () -> sala.iniciarPartida("Ramon"));
        assertEquals(SalaException.Motivo.NO_TODOS_LISTOS, e.getMotivo());
    }

    @Test
    void alSalirDeLaSalaSuColorQuedaLibre() throws SalaException {
        IFachadaSala sala = crearFachada();
        sala.registrarJugador(new JugadorDTO("Ramon", ColorJugador.ROJO, 1));
        sala.registrarJugador(new JugadorDTO("Gustavo", ColorJugador.AZUL, 2));
        SalaDTO despues = sala.salir("Ramon");
        assertEquals(1, despues.getJugadores().size());
        assertTrue(despues.getColoresLibres().contains(ColorJugador.ROJO));
    }
}
