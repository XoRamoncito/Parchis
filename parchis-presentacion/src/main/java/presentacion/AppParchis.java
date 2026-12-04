package presentacion;

import presentacion.fabrica.FabricaSubsistemas;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Arranca el juego (CU-01 a CU-05). Sin argumentos esta computadora tiene el bus de eventos;
 * en las demás se pasa la IP de esa computadora: ejecutar-parchis.bat 26.12.34.56
 */
public class AppParchis {

    public static void main(String[] args) {
        String hostBus = args.length > 0 ? args[0] : "localhost";
        FabricaSubsistemas.Subsistemas subsistemas;
        ControlSala controlSala;
        try {
            subsistemas = FabricaSubsistemas.crear(hostBus);
            // La partida se arma primero: la sala le avisa cuando alguien la inicia.
            ControlPartida controlPartida = new ControlPartida(subsistemas.partida());
            controlSala = new ControlSala(subsistemas.sala(), controlPartida);
            subsistemas.conectar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Parchís - no se pudo iniciar", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }
        SwingUtilities.invokeLater(controlSala::iniciar);
    }
}
