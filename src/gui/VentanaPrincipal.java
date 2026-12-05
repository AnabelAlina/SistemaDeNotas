package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import app.GestorNotas;
import exportacion.Exportable;
import modelo.Estudiante;
import persistencia.ConexionBD;
import persistencia.RepositorioArchivo;
import persistencia.RepositorioObjetos;
import persistencia.RepositorioPostgreSQL;

/**
 * Ventana principal del Sistema de Notas UNSA.
 */
public class VentanaPrincipal extends JFrame {

    private static final String RUTA_TXT = "datos/notas.txt";
    private static final String RUTA_DAT = "datos/notas.dat";
    private static final String OPCION_TXT = "Texto (.txt)";
    private static final String OPCION_DAT = "Objetos (.dat)";
    private static final String OPCION_BD = "PostgreSQL (BD)";

    private GestorNotas gestor;
    private Exportable exportador;
    private JLabel lblEstudianteActual;
    private JComboBox<String> comboFormato;
    private String formatoAnterior;

    public VentanaPrincipal(GestorNotas gestor, Exportable exportador) {
        super("Sistema de Notas UNSA");
        if (gestor == null || exportador == null) {
            throw new IllegalArgumentException("El gestor y el exportador no pueden ser nulos.");
        }
        this.gestor = gestor;
        this.exportador = exportador;
        this.formatoAnterior = OPCION_TXT;

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(580, 490);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));
        getContentPane().setBackground(Estilo.COLOR_FONDO);

        // Encabezado
        JPanel norte = new JPanel(new GridLayout(2, 1, 4, 4));
        norte.setBackground(Estilo.COLOR_FONDO);
        norte.setBorder(BorderFactory.createEmptyBorder(15, 15, 5, 15));

        JLabel lblTitulo = new JLabel("SISTEMA DE NOTAS UNSA", SwingConstants.CENTER);
        lblTitulo.setFont(Estilo.FUENTE_TITULO);
        lblTitulo.setForeground(Estilo.COLOR_TEXTO);

        lblEstudianteActual = new JLabel("", SwingConstants.CENTER);
        lblEstudianteActual.setFont(Estilo.FUENTE_NORMAL);
        lblEstudianteActual.setForeground(Estilo.COLOR_TEXTO);

        norte.add(lblTitulo);
        norte.add(lblEstudianteActual);
        add(norte, BorderLayout.NORTH);

        // Botonera central
        JPanel centro = new JPanel(new GridLayout(5, 1, 10, 10));
        centro.setBackground(Estilo.COLOR_FONDO);
        centro.setBorder(BorderFactory.createEmptyBorder(10, 40, 10, 40));

        Escucha escucha = new Escucha();
        centro.add(crearBoton("Gestión académica (estudiantes, ciclos, cursos)", "ACADEMICA", escucha));
        centro.add(crearBoton("Registro de notas (exámenes, continuas, sustitutorio)", "NOTAS", escucha));
        centro.add(crearBoton("Análisis de notas (promedios, estado, estadísticas)", "ANALISIS", escucha));
        centro.add(crearBoton("Exportar reporte CSV", "EXPORTAR", escucha));
        centro.add(crearBoton("Guardar datos", "GUARDAR", escucha));
        add(centro, BorderLayout.CENTER);

        // Panel inferior: formato de guardado y botón Cargar datos
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        sur.setBackground(Estilo.COLOR_FONDO);
        sur.setBorder(BorderFactory.createEmptyBorder(0, 15, 10, 15));

        JLabel lblFormato = new JLabel("Formato de guardado:");
        lblFormato.setFont(Estilo.FUENTE_NORMAL);
        lblFormato.setForeground(Estilo.COLOR_TEXTO);

        comboFormato = new JComboBox<>(new String[] { OPCION_TXT, OPCION_DAT, OPCION_BD });
        comboFormato.setFont(Estilo.FUENTE_NORMAL);
        comboFormato.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cambiarRepositorio();
            }
        });

        JButton btnCargar = crearBoton("Cargar datos", "CARGAR", escucha);

        sur.add(lblFormato);
        sur.add(comboFormato);
        sur.add(btnCargar);
        add(sur, BorderLayout.SOUTH);

        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                actualizarEstudianteActual();
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cerrarAplicacion();
            }
        });

        actualizarEstudianteActual();
        setVisible(true);
    }

    private JButton crearBoton(String texto, String comando, ActionListener escucha) {
        JButton boton = new JButton(texto);
        boton.setFont(Estilo.FUENTE_NORMAL);
        boton.setActionCommand(comando);
        boton.addActionListener(escucha);
        return boton;
    }

    private boolean configurarYProbarPostgreSQL() {
        if (ConexionBD.isConfigurada() && ConexionBD.probarConexion()) {
            return true;
        }

        JTextField txtUrl = new JTextField(ConexionBD.getUrl(), 26);
        JTextField txtUsuario = new JTextField(ConexionBD.getUsuario(), 16);
        JPasswordField txtClave = new JPasswordField(16);

        JPanel panel = new JPanel(new GridLayout(3, 2, 6, 6));
        panel.add(new JLabel("URL JDBC:"));
        panel.add(txtUrl);
        panel.add(new JLabel("Usuario:"));
        panel.add(txtUsuario);
        panel.add(new JLabel("Contraseña:"));
        panel.add(txtClave);

        int opcion = JOptionPane.showConfirmDialog(this, panel,
                "Configurar conexión PostgreSQL",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return false;
        }

        String claveIngresada = new String(txtClave.getPassword());
        ConexionBD.configurar(txtUrl.getText(), txtUsuario.getText(), claveIngresada);

        if (!ConexionBD.probarConexion()) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo conectar a PostgreSQL.\nVerifica que el servicio esté activo, "
                    + "la base de datos 'sistema_notas_unsa' exista y las credenciales sean correctas.",
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        return true;
    }

    private void cambiarRepositorio() {
        String elegido = (String) comboFormato.getSelectedItem();
        if (OPCION_BD.equals(elegido)) {
            if (configurarYProbarPostgreSQL()) {
                gestor.setRepositorio(new RepositorioPostgreSQL());
                formatoAnterior = OPCION_BD;
            } else {
                comboFormato.setSelectedItem(formatoAnterior);
            }
        } else if (OPCION_DAT.equals(elegido)) {
            gestor.setRepositorio(new RepositorioObjetos(RUTA_DAT));
            formatoAnterior = OPCION_DAT;
        } else {
            gestor.setRepositorio(new RepositorioArchivo(RUTA_TXT));
            formatoAnterior = OPCION_TXT;
        }
    }

    private void cargarDatos() {
        String elegido = (String) comboFormato.getSelectedItem();

        if (OPCION_BD.equals(elegido)) {
            if (!configurarYProbarPostgreSQL()) {
                return;
            }
            try {
                RepositorioPostgreSQL repoBD = new RepositorioPostgreSQL();
                ArrayList<Estudiante> enBD = repoBD.cargar();
                if (enBD.isEmpty()) {
                    JOptionPane.showMessageDialog(this,
                            "La base de datos PostgreSQL está vacía. No se modificaron los datos actuales en memoria.",
                            "Base de datos vacía", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }

                int confirmacion = JOptionPane.showConfirmDialog(this,
                        "Se reemplazarán los datos actuales con los " + enBD.size()
                        + " estudiante(s) de PostgreSQL. ¿Continuar?",
                        "Confirmar carga desde PostgreSQL",
                        JOptionPane.YES_NO_OPTION);
                if (confirmacion != JOptionPane.YES_OPTION) {
                    return;
                }

                gestor.setRepositorio(repoBD);
                gestor.cargar();
                actualizarEstudianteActual();
                JOptionPane.showMessageDialog(this,
                        "Datos cargados correctamente desde PostgreSQL.",
                        "Carga exitosa", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this,
                        "No se pudo cargar desde PostgreSQL: " + e.getMessage(),
                        "Error al cargar", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }

        String ruta = OPCION_DAT.equals(elegido) ? RUTA_DAT : RUTA_TXT;
        File archivo = new File(ruta);

        if (!archivo.exists()) {
            JOptionPane.showMessageDialog(this,
                    "No hay datos guardados en ese formato (" + ruta + ").",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirmacion = JOptionPane.showConfirmDialog(this,
                "Se reemplazarán los datos actuales con los de " + ruta + ". ¿Continuar?",
                "Confirmar carga",
                JOptionPane.YES_NO_OPTION);
        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }

        cambiarRepositorio();
        try {
            gestor.cargar();
            actualizarEstudianteActual();
            ArrayList<String> adv = gestor.getAdvertenciasCarga();
            if (!adv.isEmpty()) {
                StringBuilder sb = new StringBuilder("Datos cargados con " + adv.size() + " advertencia(s):\n");
                int limite = Math.min(10, adv.size());
                for (int i = 0; i < limite; i++) {
                    sb.append("- ").append(adv.get(i)).append("\n");
                }
                JOptionPane.showMessageDialog(this, sb.toString(),
                        "Advertencias", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this,
                        "Datos cargados correctamente desde " + ruta + ".",
                        "Carga exitosa", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo cargar: " + e.getMessage(),
                    "Error al cargar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarEstudianteActual() {
        Estudiante actual = gestor.getActual();
        if (actual == null) {
            lblEstudianteActual.setText("Sin estudiantes registrados (abre Gestión académica)");
        } else {
            lblEstudianteActual.setText("Estudiante actual: " + actual.getNombreCompleto()
                    + " (CUI " + actual.getCodigo() + ")");
        }
    }

    private void exportarReporte() {
        ArrayList<Estudiante> lista = gestor.getEstudiantes();
        if (lista.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Primero registra un estudiante.",
                    "Sin datos", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Estudiante elegido;
        if (lista.size() == 1) {
            elegido = lista.get(0);
        } else {
            String[] opciones = new String[lista.size()];
            for (int i = 0; i < lista.size(); i++) {
                Estudiante e = lista.get(i);
                opciones[i] = e.getNombreCompleto() + " (" + e.getCodigo() + ")";
            }
            Object seleccion = JOptionPane.showInputDialog(this,
                    "Elige el estudiante para exportar:", "Exportar CSV",
                    JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);
            if (seleccion == null) {
                return;
            }
            int idx = 0;
            for (int i = 0; i < opciones.length; i++) {
                if (opciones[i].equals(seleccion)) {
                    idx = i;
                    break;
                }
            }
            elegido = lista.get(idx);
        }

        String rutaDefecto = "datos/reporte_" + elegido.getCodigo() + ".csv";
        String ruta = JOptionPane.showInputDialog(this,
                "Ruta del archivo CSV:", rutaDefecto);
        if (ruta == null || ruta.trim().isEmpty()) {
            return;
        }

        try {
            exportador.exportar(elegido, ruta.trim());
            JOptionPane.showMessageDialog(this,
                    "Reporte exportado correctamente en:\n" + ruta.trim(),
                    "Exportación exitosa", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo exportar el reporte: " + e.getMessage(),
                    "Error al exportar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardarDatos() {
        try {
            gestor.guardar();
            JOptionPane.showMessageDialog(this,
                    "Datos guardados correctamente.",
                    "Guardado", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo guardar: " + e.getMessage(),
                    "Error al guardar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cerrarAplicacion() {
        int opcion = JOptionPane.showConfirmDialog(this,
                "¿Deseas guardar los cambios antes de salir?",
                "Salir del Sistema de Notas UNSA",
                JOptionPane.YES_NO_CANCEL_OPTION);
        if (opcion == JOptionPane.CANCEL_OPTION || opcion == JOptionPane.CLOSED_OPTION) {
            return;
        }
        if (opcion == JOptionPane.YES_OPTION) {
            try {
                gestor.guardar();
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this,
                        "No se pudo guardar: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
        dispose();
        System.exit(0);
    }

    private class Escucha implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String cmd = e.getActionCommand();
            if ("ACADEMICA".equals(cmd)) {
                new VentanaAcademica(gestor);
            } else if ("NOTAS".equals(cmd)) {
                new VentanaNotas(gestor);
            } else if ("ANALISIS".equals(cmd)) {
                new VentanaAnalisis(gestor, exportador);
            } else if ("EXPORTAR".equals(cmd)) {
                exportarReporte();
            } else if ("GUARDAR".equals(cmd)) {
                guardarDatos();
            } else if ("CARGAR".equals(cmd)) {
                cargarDatos();
            }
        }
    }
}