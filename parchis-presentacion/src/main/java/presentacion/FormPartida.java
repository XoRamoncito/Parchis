package presentacion;

import dtos.ColorJugador;
import dtos.PartidaDTO;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/**
 * Pantalla del juego (storyboards 4 y 5): el tablero, la barra de turno, el
 * dado, el botón "Lanzar dado" y, arriba, "Abandonar partida". Solo muestra y
 * captura; lo que pasa al lanzar, mover o abandonar lo decide ControlPartida.
 */
public class FormPartida extends JFrame {

    /** Tiempo que tiene el jugador en turno para lanzar antes de que el dado se tire solo. */
    public static final int TIEMPO_PARA_LANZAR_MS = 15000;
    private static final int PASO_RELOJ_MS = 100;
    private static final Color APAGADO = new Color(209, 213, 219);

    private final ControlPartida control;
    private final PanelTablero panelTablero = new PanelTablero(this);
    private final AvisoJuego avisoJuego = new AvisoJuego();
    private final JButton btnAbandonar = new JButton("ABANDONAR PARTIDA");
    private final JLabel lblTurno = new JLabel("Esperando...");
    private final JProgressBar barraTurno = new JProgressBar(0, TIEMPO_PARA_LANZAR_MS);
    private final JLabel lblDado = new JLabel(" ");
    private final JLabel lblMensaje = new JLabel(" ");
    private final JButton btnLanzarDado = Estilo.botonOscuro("Lanzar dado");
    private final Timer relojTurno = new Timer(PASO_RELOJ_MS, e -> avanzarReloj());
    private int tiempoRestante;
    /** Versión del último estado mostrado, para no repetir avisos ni reiniciar el reloj. */
    private int versionMostrada = -1;
    private boolean eraMiTurno;

    public FormPartida(ControlPartida control) {
        super("Parchís");
        this.control = control;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                control.cerrarVentana();
            }
        });
        setLayout(new BorderLayout());
        add(crearBarraSuperior(), BorderLayout.NORTH);
        add(panelTablero, BorderLayout.CENTER);
        add(crearPanelTurno(), BorderLayout.SOUTH);
        setGlassPane(avisoJuego);
        btnLanzarDado.addActionListener(e -> lanzarDado());
        pack();
        setLocationByPlatform(true);
    }

    private JPanel crearBarraSuperior() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(Color.WHITE);
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Estilo.BORDE),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        btnAbandonar.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btnAbandonar.setForeground(Estilo.ERROR);
        btnAbandonar.setBackground(Color.WHITE);
        btnAbandonar.setFocusPainted(false);
        btnAbandonar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(240, 180, 180), 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        btnAbandonar.addActionListener(e -> control.abandonar());

        JLabel titulo = new JLabel("PARCHÍS");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 15));
        titulo.setForeground(Estilo.TINTA);
        barra.add(btnAbandonar, BorderLayout.WEST);
        barra.add(titulo, BorderLayout.EAST);
        return barra;
    }

    private JPanel crearPanelTurno() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Estilo.BORDE),
                BorderFactory.createEmptyBorder(10, 18, 14, 18)));

        JPanel fila = new JPanel(new BorderLayout());
        fila.setOpaque(false);
        lblTurno.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTurno.setForeground(Estilo.TINTA);
        lblDado.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 40));
        lblDado.setForeground(Estilo.TINTA);
        lblDado.setPreferredSize(new Dimension(52, 48));
        fila.add(lblTurno, BorderLayout.WEST);
        fila.add(lblDado, BorderLayout.EAST);

        barraTurno.setValue(TIEMPO_PARA_LANZAR_MS);
        barraTurno.setBorderPainted(false);
        barraTurno.setBackground(new Color(238, 240, 244));
        barraTurno.setForeground(APAGADO);
        barraTurno.setPreferredSize(new Dimension(10, 6));
        barraTurno.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));

        lblMensaje.setFont(Estilo.NORMAL);
        lblMensaje.setForeground(Estilo.GRIS);

        btnLanzarDado.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btnLanzarDado.setPreferredSize(new Dimension(10, 46));
        btnLanzarDado.setEnabled(false);
        btnLanzarDado.setBackground(APAGADO);

        for (JComponent pieza : new JComponent[]{fila, barraTurno, lblMensaje, btnLanzarDado}) {
            pieza.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        panel.add(fila);
        panel.add(barraTurno);
        panel.add(Box.createVerticalStrut(8));
        panel.add(lblMensaje);
        panel.add(Box.createVerticalStrut(10));
        panel.add(btnLanzarDado);
        return panel;
    }

    /** Pone la ventana al día con la partida como la manda la fachada. Se llama en el hilo de Swing. */
    public void mostrar(PartidaDTO partida, ColorJugador miColor) {
        if (partida == null || miColor == null) {
            return;
        }
        if (partida.getVersion() < versionMostrada) {
            versionMostrada = -1; // es una partida nueva
            eraMiTurno = false;
        }
        boolean sigoJugando = !partida.getAbandonaron().contains(miColor);
        boolean miTurno = sigoJugando && partida.getTurno() == miColor;
        boolean puedeLanzar = miTurno && !partida.isDadoLanzado();
        List<Integer> movibles = miTurno && partida.isDadoLanzado() ? partida.getFichasMovibles() : List.of();

        setTitle("Parchís - " + partida.getNombre(miColor) + " (" + miColor.getNombre() + ")");
        panelTablero.mostrar(partida, miColor, movibles);

        ColorJugador turno = partida.getTurno();
        if (partida.getGanador() != null) {
            lblTurno.setText("Ganó " + partida.getNombre(partida.getGanador()));
        } else if (miTurno) {
            lblTurno.setText(partida.isDadoLanzado() ? "Tu turno: elige una ficha" : "Tu turno");
        } else {
            lblTurno.setText("Turno de " + partida.getNombre(turno));
        }
        barraTurno.setForeground(turno == null ? APAGADO : Estilo.colorDe(turno));
        lblDado.setText(partida.getValorDado() == 0 ? " " : String.valueOf((char) ('⚀' + partida.getValorDado() - 1)));
        lblMensaje.setText(partida.getMensaje());
        btnLanzarDado.setEnabled(puedeLanzar);
        btnLanzarDado.setBackground(puedeLanzar ? Estilo.TINTA : APAGADO);
        btnAbandonar.setEnabled(sigoJugando && partida.getGanador() == null);

        if (partida.getVersion() != versionMostrada) {
            versionMostrada = partida.getVersion();
            if (miTurno && partida.isTiroExtra()) {
                avisoJuego.mostrar(partida.getValorDado() == 6 ? "¡Sacaste un 6!" : "¡Tiro extra!",
                        "Tienes otro tiro. Lanza el dado.");
            } else if (miTurno && !eraMiTurno) {
                avisoJuego.mostrar("¡Tu turno!", "Lanza el dado.");
            }
            eraMiTurno = miTurno;
            if (puedeLanzar) {
                iniciarReloj();
            } else {
                detenerReloj();
            }
        }
    }

    private void iniciarReloj() {
        tiempoRestante = TIEMPO_PARA_LANZAR_MS;
        barraTurno.setValue(tiempoRestante);
        relojTurno.restart();
    }

    void detenerReloj() {
        relojTurno.stop();
        barraTurno.setValue(TIEMPO_PARA_LANZAR_MS);
    }

    private void avanzarReloj() {
        tiempoRestante -= PASO_RELOJ_MS;
        barraTurno.setValue(Math.max(tiempoRestante, 0));
        if (tiempoRestante <= 0) {
            relojTurno.stop();
            control.tiempoAgotado();
        }
    }

    private void lanzarDado() {
        relojTurno.stop();
        control.lanzarDado();
    }

    /** El jugador hizo clic en una de sus fichas movibles; lo avisa el tablero. */
    void fichaElegida(int numeroFicha) {
        control.moverFicha(numeroFicha);
    }

    /** CU-04: pregunta antes de abandonar. */
    public boolean confirmarAbandono() {
        return JOptionPane.showConfirmDialog(this,
                "Si abandonas, sales de la partida y de la sala, y cuenta como partida jugada.\n¿Seguro que quieres abandonar?",
                "Abandonar partida", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Parchís", JOptionPane.WARNING_MESSAGE);
    }
}
