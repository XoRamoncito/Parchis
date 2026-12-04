package presentacion;

import dtos.PerfilDTO;
import dtos.ResultadoDTO;
import dtos.ResultadoJugadorDTO;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Pantalla de fin de partida (storyboard 6, CU-05): trofeo, el ganador, los
 * puntos y fichas en la meta del jugador, cómo quedó cada uno, sus
 * estadísticas guardadas y el botón "Volver al inicio". También la ve quien
 * abandona (CU-04).
 */
public class FormResultados extends JFrame {

    private static final Color ORO = new Color(236, 180, 40);

    private final ControlPartida control;
    private final JPanel contenido = new JPanel();
    private ResultadoDTO resultado;

    public FormResultados(ControlPartida control) {
        super("Parchís - Fin de la partida");
        this.control = control;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                System.exit(0);
            }
        });
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        contenido.setBackground(Color.WHITE);
        contenido.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));
        setContentPane(contenido);
        setSize(400, 560);
    }

    public void mostrar(ResultadoDTO resultado) {
        this.resultado = resultado;
        contenido.removeAll();
        boolean abandone = resultado.getMotivo() == ResultadoDTO.Motivo.ABANDONASTE;

        Trofeo trofeo = new Trofeo(abandone ? new Color(209, 213, 219) : ORO);
        JLabel titulo = centrado(abandone ? "Abandonaste la partida"
                : resultado.isGane() ? "¡Ganaste!" : "Fin de la partida", Estilo.TITULO, Estilo.TINTA);
        JLabel detalle = centrado(detalle(resultado), Estilo.NORMAL, Estilo.GRIS);

        ResultadoJugadorDTO mio = mio(resultado);
        JPanel metricas = new JPanel(new GridLayout(1, 2, 10, 0));
        metricas.setOpaque(false);
        metricas.add(metrica("PUNTOS", mio == null ? "0" : String.format("%,d", mio.getPuntos())));
        metricas.add(metrica("FICHAS", (mio == null ? 0 : mio.getFichasEnMeta()) + "/4"));
        metricas.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        JPanel tabla = new JPanel();
        tabla.setLayout(new BoxLayout(tabla, BoxLayout.Y_AXIS));
        tabla.setOpaque(false);
        for (ResultadoJugadorDTO jugador : resultado.getJugadores()) {
            tabla.add(fila(jugador, jugador.getNombre().equalsIgnoreCase(resultado.getMiNombre())));
            tabla.add(Box.createVerticalStrut(6));
        }

        PerfilDTO perfil = resultado.getMiPerfil();
        JLabel estadisticas = centrado(perfil == null
                        ? "No se pudieron guardar tus estadísticas (revisa MySQL)."
                        : "Tu perfil: " + cuenta(perfil.getPartidasJugadas(), "jugada") + " · "
                        + cuenta(perfil.getPartidasGanadas(), "ganada"),
                Estilo.NEGRITA, perfil == null ? Estilo.ERROR : Estilo.TINTA);

        JButton volver = Estilo.botonOscuro("Volver al Inicio");
        volver.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        volver.addActionListener(e -> control.volverAlInicio(this.resultado));

        Component[] piezas = {trofeo, Box.createVerticalStrut(10), titulo, Box.createVerticalStrut(4), detalle,
                Box.createVerticalStrut(18), metricas, Box.createVerticalStrut(16), etiqueta("JUGADORES"),
                Box.createVerticalStrut(6), tabla, Box.createVerticalStrut(10), estadisticas,
                Box.createVerticalGlue(), volver};
        for (Component pieza : piezas) {
            if (pieza instanceof JComponent c) {
                c.setAlignmentX(Component.CENTER_ALIGNMENT);
            }
            contenido.add(pieza);
        }
        contenido.revalidate();
        contenido.repaint();
    }

    private static String cuenta(int n, String palabra) {
        return n + " " + palabra + (n == 1 ? "" : "s");
    }

    private static String detalle(ResultadoDTO resultado) {
        return switch (resultado.getMotivo()) {
            case META -> resultado.getGanador() + " ha dominado el tablero";
            case ABANDONO_DE_RIVALES -> resultado.getGanador() + " gana: los demás abandonaron";
            case ABANDONASTE -> "Se guardó como partida jugada";
        };
    }

    private static ResultadoJugadorDTO mio(ResultadoDTO resultado) {
        for (ResultadoJugadorDTO jugador : resultado.getJugadores()) {
            if (jugador.getNombre().equalsIgnoreCase(resultado.getMiNombre())) {
                return jugador;
            }
        }
        return null;
    }

    private static JLabel centrado(String texto, Font fuente, Color color) {
        JLabel etiqueta = new JLabel(texto, SwingConstants.CENTER);
        etiqueta.setFont(fuente);
        etiqueta.setForeground(color);
        return etiqueta;
    }

    private static JLabel etiqueta(String texto) {
        return centrado(texto, Estilo.CHICA, Estilo.GRIS);
    }

    private static JPanel metrica(String nombre, String valor) {
        JPanel caja = new JPanel();
        caja.setLayout(new BoxLayout(caja, BoxLayout.Y_AXIS));
        caja.setBackground(Estilo.FONDO_CAJA);
        caja.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JLabel n = etiqueta(nombre);
        JLabel v = centrado(valor, new Font("Segoe UI", Font.BOLD, 20), Estilo.TINTA);
        n.setAlignmentX(Component.CENTER_ALIGNMENT);
        v.setAlignmentX(Component.CENTER_ALIGNMENT);
        caja.add(n);
        caja.add(v);
        return caja;
    }

    private static JPanel fila(ResultadoJugadorDTO jugador, boolean soyYo) {
        JPanel fila = new JPanel(new BorderLayout(10, 0));
        fila.setBackground(Color.WHITE);
        fila.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Estilo.BORDE, 1, true),
                BorderFactory.createEmptyBorder(6, 8, 6, 10)));
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JLabel color = new JLabel();
        color.setOpaque(true);
        color.setBackground(Estilo.colorDe(jugador.getColor()));
        color.setPreferredSize(new Dimension(22, 22));
        JLabel nombre = new JLabel(jugador.getNombre() + (soyYo ? "  (Tú)" : ""));
        nombre.setFont(Estilo.NEGRITA);
        JLabel datos = new JLabel((jugador.isAbandono() ? "abandonó · " : jugador.getFichasEnMeta() + "/4 en meta · ")
                + jugador.getPuntos() + " pts");
        datos.setFont(Estilo.NORMAL);
        datos.setForeground(Estilo.GRIS);
        fila.add(color, BorderLayout.WEST);
        fila.add(nombre, BorderLayout.CENTER);
        fila.add(datos, BorderLayout.EAST);
        return fila;
    }

    /** El trofeo del storyboard, dibujado: copa, asas y base. */
    private static class Trofeo extends JComponent {
        private final Color color;

        Trofeo(Color color) {
            this.color = color;
            setPreferredSize(new Dimension(90, 90));
            setMaximumSize(new Dimension(90, 90));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int cx = w / 2;
            g2.setColor(color);
            g2.setStroke(new BasicStroke(5f));
            g2.draw(new Arc2D.Double(cx - 38, 14, 22, 26, 90, 180, Arc2D.OPEN));
            g2.draw(new Arc2D.Double(cx + 16, 14, 22, 26, 270, 180, Arc2D.OPEN));
            g2.fill(new Arc2D.Double(cx - 26, -16, 52, 70, 180, 180, Arc2D.CHORD));
            g2.fillRect(cx - 5, 52, 10, 16);
            g2.fill(new RoundRectangle2D.Double(cx - 22, 66, 44, 12, 6, 6));
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
            g2.drawString("1", cx - 5, 40);
            g2.dispose();
        }
    }
}
