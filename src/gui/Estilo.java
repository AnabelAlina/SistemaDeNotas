package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.Border;

/**
 * Colores, fuentes y componentes estilizados compartidos por todas las ventanas.
 * Es el ÚNICO lugar donde se definen: las ventanas solo usan estas constantes y métodos.
 */
public final class Estilo {

    // Estado del curso (nombres intactos para compatibilidad con VentanaNotas y VentanaAnalisis)
    public static final Color COLOR_APROBADO = new Color(46, 125, 50);      // verde
    public static final Color COLOR_VAS_APROBANDO = new Color(0, 150, 136); // turquesa
    public static final Color COLOR_EN_RIESGO = new Color(255, 160, 0);     // ámbar
    public static final Color COLOR_DESAPROBADO = new Color(198, 40, 40);   // rojo

    // Paleta moderna institucional (UNSA) y superficies
    public static final Color COLOR_FONDO = new Color(244, 246, 249);       // #F4F6F9 gris claro
    public static final Color COLOR_TARJETA = Color.WHITE;                  // #FFFFFF superficie blanca
    public static final Color COLOR_PRIMARIO = new Color(30, 58, 95);       // #1E3A5F azul institucional
    public static final Color COLOR_PRIMARIO_OSCURO = new Color(20, 40, 68);
    public static final Color COLOR_ACENTO = new Color(122, 28, 36);        // #7A1C24 granate institucional
    public static final Color COLOR_TEXTO = new Color(31, 41, 55);          // #1F2937 texto principal
    public static final Color COLOR_TEXTO_SUAVE = new Color(107, 114, 128); // #6B7280 etiquetas secundarias
    public static final Color COLOR_BORDE = new Color(209, 213, 219);       // #D1D5DB borde sutil

    // Fuentes (nombres existentes intactos + jerarquía nueva)
    public static final Font FUENTE_TITULO = new Font("Segoe UI", Font.BOLD, 18);
    public static final Font FUENTE_SUBTITULO = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FUENTE_NORMAL = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FUENTE_PEQUENA = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FUENTE_MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);
    
    private Estilo() {
        // No se instancia: solo contiene constantes y utilidades estáticas
    }

    /**
     * Aplica estilo de botón principal con color de fondo sólido y texto blanco.
     */
    public static void estilizarBoton(JButton boton, Color colorFondo) {
        if (boton == null) {
            return;
        }
        Color fondo = (colorFondo != null) ? colorFondo : COLOR_PRIMARIO;
        boton.setFont(FUENTE_SUBTITULO);
        boton.setBackground(fondo);
        boton.setForeground(Color.WHITE);
        boton.setFocusPainted(false);
        boton.setOpaque(true);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(fondo.darker(), 1),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));
    }

    /**
     * Aplica estilo de botón secundario (fondo claro, borde sutil y texto oscuro).
     */
    public static void estilizarBotonSecundario(JButton boton) {
        if (boton == null) {
            return;
        }
        boton.setFont(FUENTE_NORMAL);
        boton.setBackground(COLOR_TARJETA);
        boton.setForeground(COLOR_TEXTO);
        boton.setFocusPainted(false);
        boton.setOpaque(true);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDE, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
    }

    /**
     * Aplica estilo uniforme a campos de texto con borde sutil y margen interno.
     */
    public static void estilizarCampo(JTextField campo) {
        if (campo == null) {
            return;
        }
        campo.setFont(FUENTE_NORMAL);
        campo.setBackground(COLOR_TARJETA);
        campo.setForeground(COLOR_TEXTO);
        campo.setCaretColor(COLOR_PRIMARIO);
        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDE, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
    }

    /**
     * Aplica estilo uniforme a listas desplegables (JComboBox).
     */
    public static void estilizarCombo(JComboBox<?> combo) {
        if (combo == null) {
            return;
        }
        combo.setFont(FUENTE_NORMAL);
        combo.setBackground(COLOR_TARJETA);
        combo.setForeground(COLOR_TEXTO);
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setBorder(BorderFactory.createLineBorder(COLOR_BORDE, 1));
    }
    /**
     * Crea una etiqueta de ayuda corta (texto pequeño y suave) para explicar un control.
     */
    public static JLabel crearEtiquetaAyuda(String texto) {
        JLabel ayuda = new JLabel(texto);
        ayuda.setFont(FUENTE_PEQUENA);
        ayuda.setForeground(COLOR_TEXTO_SUAVE);
        return ayuda;
    }
    /**
     * Crea un panel tipo tarjeta blanca con borde sutil, padding y título opcional.
     */
    public static JPanel crearPanelTarjeta(String titulo) {
        JPanel tarjeta = new JPanel(new BorderLayout(0, 10));
        tarjeta.setBackground(COLOR_TARJETA);

        Border bordeExterior = BorderFactory.createLineBorder(COLOR_BORDE, 1);
        Border rellenoInterior = BorderFactory.createEmptyBorder(12, 14, 12, 14);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(bordeExterior, rellenoInterior));

        if (titulo != null && !titulo.trim().isEmpty()) {
            JLabel lblTitulo = new JLabel(titulo.trim());
            lblTitulo.setFont(FUENTE_SUBTITULO);
            lblTitulo.setForeground(COLOR_PRIMARIO);
            lblTitulo.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDE),
                    BorderFactory.createEmptyBorder(0, 0, 6, 0)
            ));
            tarjeta.add(lblTitulo, BorderLayout.NORTH);
        }

        return tarjeta;
    }
}
