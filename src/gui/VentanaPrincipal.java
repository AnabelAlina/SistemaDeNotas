package gui;

import app.GestorNotas;
import exportacion.Exportable;
import java.awt.BorderLayout;
import java.awt.Color;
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
    private JLabel lblEstadoFormato;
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
        setSize(640, 620);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(Estilo.COLOR_FONDO);

        // 1. Cabecera institucional superior
        JPanel cabecera = new JPanel(new GridLayout(2, 1, 2, 4));
        cabecera.setBackground(Estilo.COLOR_PRIMARIO);
        cabecera.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, Estilo.COLOR_ACENTO),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)
        ));

        JLabel lblTitulo = new JLabel("SISTEMA DE NOTAS UNSA", SwingConstants.CENTER);
        lblTitulo.setFont(Estilo.FUENTE_TITULO);
        lblTitulo.setForeground(Color.WHITE);

        JLabel lblSubtitulo = new JLabel("Universidad Nacional de San Agustín · Panel Principal", SwingConstants.CENTER);
        lblSubtitulo.setFont(Estilo.FUENTE_PEQUENA);
        lblSubtitulo.setForeground(new Color(220, 228, 240));

        cabecera.add(lblTitulo);
        cabecera.add(lblSubtitulo);
        add(cabecera, BorderLayout.NORTH);

        // 2. Cuerpo central con tarjetas
        JPanel cuerpo = new JPanel(new BorderLayout(0, 14));
        cuerpo.setBackground(Estilo.COLOR_FONDO);
        cuerpo.setBorder(BorderFactory.createEmptyBorder(16, 24, 14, 24));

        // Tarjeta de módulos principales
        JPanel tarjetaModulos = Estilo.crearPanelTarjeta("Módulos del Sistema");
        JPanel gridBotones = new JPanel(new GridLayout(5, 1, 0, 10));
        gridBotones.setBackground(Estilo.COLOR_TARJETA);

        Escucha escucha = new Escucha();
        gridBotones.add(crearBotonPrincipal("Gestión académica (estudiantes, ciclos, cursos)", "ACADEMICA", Estilo.COLOR_PRIMARIO, escucha));
        gridBotones.add(crearBotonPrincipal("Registro de notas (exámenes, continuas, sustitutorio)", "NOTAS", Estilo.COLOR_PRIMARIO, escucha));
        gridBotones.add(crearBotonPrincipal("Análisis de notas (promedios, estado, estadísticas)", "ANALISIS", Estilo.COLOR_ACENTO, escucha));
        gridBotones.add(crearBotonSecundario("Exportar reporte CSV", "EXPORTAR", escucha));
        gridBotones.add(crearBotonSecundario("Guardar datos", "GUARDAR", escucha));

        tarjetaModulos.add(gridBotones, BorderLayout.CENTER);
        cuerpo.add(tarjetaModulos, BorderLayout.CENTER);

        // Tarjeta de persistencia / formato de guardado
        JPanel tarjetaPersistencia = Estilo.crearPanelTarjeta("Almacenamiento de Datos");
        JPanel filaPersistencia = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filaPersistencia.setBackground(Estilo.COLOR_TARJETA);

        JLabel lblFormato = new JLabel("Formato de guardado:");
        lblFormato.setFont(Estilo.FUENTE_NORMAL);
        lblFormato.setForeground(Estilo.COLOR_TEXTO);

        String[] opcionesFormato = { OPCION_TXT, OPCION_DAT, OPCION_BD };
        comboFormato = new JComboBox<String>(opcionesFormato);
        Estilo.estilizarCombo(comboFormato);
        comboFormato.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cambiarRepositorio();
            }
        });

        JButton btnCargar = crearBotonSecundario("Cargar datos", "CARGAR", escucha);

        filaPersistencia.add(lblFormato);
        filaPersistencia.add(comboFormato);
        filaPersistencia.add(btnCargar);
        tarjetaPersistencia.add(filaPersistencia, BorderLayout.CENTER);

        cuerpo.add(tarjetaPersistencia, BorderLayout.SOUTH);
        add(cuerpo, BorderLayout.CENTER);

        // 3. Barra inferior de estado
        JPanel barraEstado = new JPanel(new BorderLayout(10, 0));
        barraEstado.setBackground(Estilo.COLOR_TARJETA);
        barraEstado.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Estilo.COLOR_BORDE),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));

        lblEstudianteActual = new JLabel("");
        lblEstudianteActual.setFont(Estilo.FUENTE_PEQUENA);
        lblEstudianteActual.setForeground(Estilo.COLOR_TEXTO);

        lblEstadoFormato = new JLabel("Formato: " + OPCION_TXT, SwingConstants.RIGHT);
        lblEstadoFormato.setFont(Estilo.FUENTE_PEQUENA);
        lblEstadoFormato.setForeground(Estilo.COLOR_TEXTO_SUAVE);

        barraEstado.add(lblEstudianteActual, BorderLayout.WEST);
        barraEstado.add(lblEstadoFormato, BorderLayout.EAST);
        add(barraEstado, BorderLayout.SOUTH);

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
    private JButton crearBotonPrincipal(String texto, String comando, Color colorFondo, ActionListener escucha) {
        JButton boton = new JButton(texto);
        Estilo.estilizarBoton(boton, colorFondo);
        boton.setActionCommand(comando);
        boton.addActionListener(escucha);
        return boton;
    }

    private JButton crearBotonSecundario(String texto, String comando, ActionListener escucha) {
        JButton boton = new JButton(texto);
        Estilo.estilizarBotonSecundario(boton);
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
        Estilo.estilizarCampo(txtUrl);
        Estilo.estilizarCampo(txtUsuario);
        Estilo.estilizarCampo(txtClave);

        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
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
        actualizarBarraEstado();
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
            lblEstudianteActual.setText("Estudiante: Sin registro (abre Gestión académica)");
        } else {
            lblEstudianteActual.setText("Estudiante: " + actual.getNombreCompleto()
                    + " (CUI " + actual.getCodigo() + ")");
        }
        actualizarBarraEstado();
    }

    private void actualizarBarraEstado() {
        if (lblEstadoFormato != null && comboFormato != null) {
            lblEstadoFormato.setText("Formato: " + comboFormato.getSelectedItem());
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
