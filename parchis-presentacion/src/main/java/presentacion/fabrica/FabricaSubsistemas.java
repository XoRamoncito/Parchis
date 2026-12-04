package presentacion.fabrica;

import datos.ConexionBD;
import datos.PerfilDAOMySQL;
import datos.PersistenciaException;
import negocio.comunicacion.IComunicacion;
import negocio.comunicacion.eventos.BusEventosRed;
import negocio.comunicacion.eventos.RelevoEventos;
import negocio.partida.IFachadaPartida;
import negocio.partida.impl.DadoAleatorio;
import negocio.partida.impl.FachadaPartida;
import negocio.perfiles.PerfilBO;
import negocio.sala.IFachadaSala;
import negocio.sala.impl.FachadaSala;

import java.io.IOException;
import java.nio.file.Path;

/**
 * El único lugar que conoce las clases concretas. Las pantallas y los
 * controles piden interfaces. Arma los dos subsistemas de negocio (Sala y
 * Partida) sobre la misma comunicación por eventos y el mismo perfil en MySQL.
 */
public final class FabricaSubsistemas {

    /**
     * Los subsistemas que usa la presentación. Se conectan al bus hasta que la
     * presentación ya los escucha: así quien llega tarde también recibe el
     * historial (por ejemplo, partidas que ya empezaron) y su copia queda igual.
     */
    public static final class Subsistemas {
        private final IFachadaSala sala;
        private final IFachadaPartida partida;
        private final IComunicacion comunicacion;
        private final String hostBus;

        private Subsistemas(IFachadaSala sala, IFachadaPartida partida, IComunicacion comunicacion, String hostBus) {
            this.sala = sala;
            this.partida = partida;
            this.comunicacion = comunicacion;
            this.hostBus = hostBus;
        }

        public IFachadaSala sala() {
            return sala;
        }

        public IFachadaPartida partida() {
            return partida;
        }

        /** Se conecta al bus en hostBus; si es esta computadora y nadie lo ha abierto, lo abre. */
        public void conectar() throws IOException {
            comunicacion.conectar(hostBus, RelevoEventos.PUERTO);
        }
    }

    private FabricaSubsistemas() {
    }

    /**
     * Se conecta a MySQL con parchis-bd.properties y arma Sala y Partida sobre la
     * misma comunicación por eventos. Falta llamar conectar() para unirse al bus.
     */
    public static Subsistemas crear(String hostBus) throws PersistenciaException {
        ConexionBD baseDeDatos = ConexionBD.desdeArchivo(Path.of(ConexionBD.ARCHIVO));
        baseDeDatos.probar();
        PerfilBO perfiles = new PerfilBO(new PerfilDAOMySQL(baseDeDatos));
        IComunicacion comunicacion = crearComunicacion();
        FachadaSala sala = new FachadaSala(comunicacion, perfiles);
        FachadaPartida partida = new FachadaPartida(comunicacion, perfiles, new DadoAleatorio());
        return new Subsistemas(sala, partida, comunicacion, hostBus);
    }

    /** Comunicación con el estilo del equipo 3: basado en eventos. */
    private static IComunicacion crearComunicacion() {
        return new BusEventosRed();
    }
}
