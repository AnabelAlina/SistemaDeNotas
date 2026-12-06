package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

import app.GestorNotas;
import calculos.EstadoCurso;
import calculos.EvaluadorCurso;
import calculos.SimuladorNotas;
import evaluaciones.Continua;
import evaluaciones.Evaluacion;
import evaluaciones.Examen;
import evaluaciones.ExamenSustitutorio;
import evaluaciones.TrabajoContinua;
import excepciones.NotaInvalidaException;
import excepciones.PesoInvalidoException;
import modelo.Curso;

/**
 * Ventana completa de registro de notas: exámenes de teoría,
 * trabajos de evaluación continua (Continua 1, 2 y 3) y examen sustitutorio.
 * Reemplaza a MenuNotas de la consola.
 */
public class VentanaNotas extends JFrame {

    private GestorNotas gestor;
    private SelectorCurso selector;
    private EvaluadorCurso evaluador;
    private SimuladorNotas simulador;

    // Controles para Examen 1, 2 y 3
    private JLabel[] lblExamenInfo;
    private JTextField[] txtExamenNota;
    private JButton[] btnExamenGuardar;
    private Examen[] examenesActuales;

    // Controles para Evaluación Continua y sus trabajos
    private JComboBox<String> comboContinua;
    private JLabel lblContinuaEstado;
    private JTextField txtTrabajoNombre;
    private JTextField txtTrabajoPeso;
    private JCheckBox chkTrabajoGrupal;
    private JButton btnAgregarTrabajo;
    private JComboBox<String> comboTrabajos;
    private JTextField txtTrabajoNota;
    private JButton btnGuardarNotaTrabajo;
    private JButton btnQuitarTrabajo;
    private ArrayList<Continua> continuasActuales;
    private ArrayList<TrabajoContinua> trabajosActuales;
    private boolean cargandoCombos;

    // Controles para Examen Sustitutorio
    private JLabel lblSustiInfo;
    private JTextField txtSustiNota;
    private JButton btnSustiGuardar;

    // Resumen inferior: insignia con puntos acumulados + línea de detalle
    private JLabel lblPromedioCurso;
    private JLabel lblDetallePromedio;

    public VentanaNotas(GestorNotas gestor) {
        super("Registro de notas");
        if (gestor == null) {
            throw new IllegalArgumentException("El gestor no puede ser nulo.");
        }
        this.gestor = gestor;
        this.evaluador = new EvaluadorCurso();
        this.simulador = new SimuladorNotas();
        this.continuasActuales = new ArrayList<>();
        this.trabajosActuales = new ArrayList<>();
        this.cargandoCombos = false;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(980, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(Estilo.COLOR_FONDO);

        // NORTH: selector encadenado (con margen lateral para alinear con el resto)
        selector = new SelectorCurso(gestor);
        selector.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                actualizarVista();
            }
        });
        JPanel norte = new JPanel(new BorderLayout());
        norte.setBackground(Estilo.COLOR_FONDO);
        norte.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        norte.add(selector, BorderLayout.CENTER);
        add(norte, BorderLayout.NORTH);

        // CENTER: exámenes arriba, continuas al medio, sustitutorio abajo.
        // Va dentro de un JScrollPane: si la pantalla es baja, aparece scroll y nada se corta.
        JPanel centro = new PanelAjustado(new BorderLayout(0, 10));
        centro.setBackground(Estilo.COLOR_FONDO);
        centro.add(crearPanelExamenes(), BorderLayout.NORTH);
        centro.add(crearPanelContinua(), BorderLayout.CENTER);
        centro.add(crearPanelSustitutorio(), BorderLayout.SOUTH);

        JScrollPane scroll = new JScrollPane(centro);
        scroll.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        scroll.setBackground(Estilo.COLOR_FONDO);
        scroll.getViewport().setBackground(Estilo.COLOR_FONDO);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        // SOUTH: puntos acumulados del curso, destacados como insignia, y su detalle
        lblPromedioCurso = new JLabel("Puntos acumulados: --", SwingConstants.CENTER);
        lblPromedioCurso.setFont(Estilo.FUENTE_TITULO);
        lblPromedioCurso.setOpaque(true);
        lblPromedioCurso.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Estilo.COLOR_BORDE, 1),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        pintarPromedio(Estilo.COLOR_TARJETA, Estilo.COLOR_TEXTO);

        lblDetallePromedio = new JLabel(" ", SwingConstants.CENTER);
        lblDetallePromedio.setFont(Estilo.FUENTE_PEQUENA);
        lblDetallePromedio.setForeground(Estilo.COLOR_TEXTO_SUAVE);

        JPanel sur = new JPanel(new BorderLayout(0, 4));
        sur.setBackground(Estilo.COLOR_FONDO);
        sur.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        sur.add(lblPromedioCurso, BorderLayout.CENTER);
        sur.add(lblDetallePromedio, BorderLayout.SOUTH);
        add(sur, BorderLayout.SOUTH);

        actualizarVista();
        setVisible(true);
    }

    // ---------- Construcción de paneles ----------

    // Etiqueta de texto normal sobre fondo de tarjeta
    private JLabel crearEtiqueta(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Estilo.FUENTE_NORMAL);
        etiqueta.setForeground(Estilo.COLOR_TEXTO);
        return etiqueta;
    }

    // Fila transparente sobre la tarjeta (fondo blanco)
    private JPanel crearFila(int filas, int columnas, int espacioH, int espacioV) {
        JPanel fila = new JPanel(new GridLayout(filas, columnas, espacioH, espacioV));
        fila.setBackground(Estilo.COLOR_TARJETA);
        return fila;
    }

    // Los tres exámenes van en una sola fila: cada uno es un bloque con su texto, su campo y su botón
    private JPanel crearPanelExamenes() {
        JPanel tarjeta = Estilo.crearPanelTarjeta("Exámenes de teoría (nota de 0 a 20)");
        JPanel fila = crearFila(1, 3, 14, 0);

        lblExamenInfo = new JLabel[3];
        txtExamenNota = new JTextField[3];
        btnExamenGuardar = new JButton[3];
        examenesActuales = new Examen[3];

        for (int i = 0; i < 3; i++) {
            final int indice = i;
            lblExamenInfo[i] = crearEtiqueta("Examen " + (i + 1) + ": --");

            txtExamenNota[i] = new JTextField(6);
            Estilo.estilizarCampo(txtExamenNota[i]);

            btnExamenGuardar[i] = new JButton("Guardar");
            Estilo.estilizarBoton(btnExamenGuardar[i], Estilo.COLOR_PRIMARIO);
            btnExamenGuardar[i].addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    guardarExamen(indice);
                }
            });

            JPanel entrada = crearFila(1, 2, 8, 0);
            entrada.add(txtExamenNota[i]);
            entrada.add(btnExamenGuardar[i]);

            JPanel bloque = new JPanel(new BorderLayout(0, 6));
            bloque.setBackground(Estilo.COLOR_TARJETA);
            bloque.add(lblExamenInfo[i], BorderLayout.NORTH);
            bloque.add(entrada, BorderLayout.CENTER);
            fila.add(bloque);
        }
        tarjeta.add(fila, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearPanelContinua() {
        JPanel tarjeta = Estilo.crearPanelTarjeta("Evaluación Continua (trabajos internos suman 100%)");
        JPanel filas = crearFila(3, 1, 0, 8);

        // Fila 1: selector de Continua 1, 2 o 3 + estado actual
        JPanel fila1 = crearFila(1, 2, 10, 0);
        JPanel izquierda = new JPanel(new BorderLayout(10, 0));
        izquierda.setBackground(Estilo.COLOR_TARJETA);
        JLabel lblSel = crearEtiqueta("Elegir continua:");

        comboContinua = new JComboBox<>();
        Estilo.estilizarCombo(comboContinua);
        comboContinua.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!cargandoCombos) {
                    actualizarDetalleContinua();
                }
            }
        });

        lblContinuaEstado = crearEtiqueta("Nota: -- | Peso usado: 0%");
        lblContinuaEstado.setFont(Estilo.FUENTE_SUBTITULO);

        izquierda.add(lblSel, BorderLayout.WEST);
        izquierda.add(comboContinua, BorderLayout.CENTER);
        fila1.add(izquierda);
        fila1.add(lblContinuaEstado);

        // Fila 2: agregar nuevo trabajo a la continua
        JPanel fila2 = crearFila(1, 6, 8, 0);
        JLabel lblNom = crearEtiqueta("Nuevo trabajo:");
        txtTrabajoNombre = new JTextField(10);
        Estilo.estilizarCampo(txtTrabajoNombre);

        JLabel lblPeso = crearEtiqueta("Peso interno (%):");
        txtTrabajoPeso = new JTextField(4);
        Estilo.estilizarCampo(txtTrabajoPeso);

        chkTrabajoGrupal = new JCheckBox("Es grupal");
        chkTrabajoGrupal.setBackground(Estilo.COLOR_TARJETA);
        chkTrabajoGrupal.setForeground(Estilo.COLOR_TEXTO);
        chkTrabajoGrupal.setFont(Estilo.FUENTE_NORMAL);

        btnAgregarTrabajo = new JButton("Agregar trabajo");
        Estilo.estilizarBoton(btnAgregarTrabajo, Estilo.COLOR_PRIMARIO);
        btnAgregarTrabajo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                agregarTrabajoContinua();
            }
        });

        fila2.add(lblNom);
        fila2.add(txtTrabajoNombre);
        fila2.add(lblPeso);
        fila2.add(txtTrabajoPeso);
        fila2.add(chkTrabajoGrupal);
        fila2.add(btnAgregarTrabajo);

        // Fila 3: trabajo registrado (a la izquierda) + su nota y botones (a la derecha)
        JPanel fila3 = new JPanel(new BorderLayout(10, 0));
        fila3.setBackground(Estilo.COLOR_TARJETA);
        JLabel lblTrab = crearEtiqueta("Trabajo registrado:");

        comboTrabajos = new JComboBox<>();
        Estilo.estilizarCombo(comboTrabajos);
        comboTrabajos.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!cargandoCombos) {
                    actualizarCampoNotaTrabajo();
                }
            }
        });

        JLabel lblNotaT = crearEtiqueta("Nota (0-20):");

        txtTrabajoNota = new JTextField(5);
        Estilo.estilizarCampo(txtTrabajoNota);

        btnGuardarNotaTrabajo = new JButton("Guardar nota");
        Estilo.estilizarBoton(btnGuardarNotaTrabajo, Estilo.COLOR_PRIMARIO);
        btnGuardarNotaTrabajo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                guardarNotaTrabajo();
            }
        });

        btnQuitarTrabajo = new JButton("Quitar trabajo");
        Estilo.estilizarBotonSecundario(btnQuitarTrabajo);
        btnQuitarTrabajo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                quitarTrabajoContinua();
            }
        });

        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        derecha.setBackground(Estilo.COLOR_TARJETA);
        derecha.add(lblNotaT);
        derecha.add(txtTrabajoNota);
        derecha.add(btnGuardarNotaTrabajo);
        derecha.add(btnQuitarTrabajo);

        fila3.add(lblTrab, BorderLayout.WEST);
        fila3.add(comboTrabajos, BorderLayout.CENTER);
        fila3.add(derecha, BorderLayout.EAST);

        filas.add(fila1);
        filas.add(fila2);
        filas.add(fila3);
        tarjeta.add(filas, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearPanelSustitutorio() {
        JPanel tarjeta = Estilo.crearPanelTarjeta("Examen Sustitutorio (opcional)");
        JPanel contenido = new JPanel(new BorderLayout(0, 8));
        contenido.setBackground(Estilo.COLOR_TARJETA);

        JLabel ayuda = new JLabel(
                "Reemplaza la nota más baja entre Examen 1 y Examen 2 (nunca Examen 3), solo si la mejora.");
        ayuda.setFont(Estilo.FUENTE_PEQUENA);
        ayuda.setForeground(Estilo.COLOR_TEXTO_SUAVE);
        contenido.add(ayuda, BorderLayout.NORTH);

        JPanel fila = crearFila(1, 3, 10, 0);

        lblSustiInfo = crearEtiqueta("Sustitutorio: sin rendir");

        txtSustiNota = new JTextField(6);
        Estilo.estilizarCampo(txtSustiNota);

        btnSustiGuardar = new JButton("Guardar Sustitutorio");
        Estilo.estilizarBoton(btnSustiGuardar, Estilo.COLOR_ACENTO);
        btnSustiGuardar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                guardarSustitutorio();
            }
        });

        fila.add(lblSustiInfo);
        fila.add(txtSustiNota);
        fila.add(btnSustiGuardar);
        contenido.add(fila, BorderLayout.CENTER);

        tarjeta.add(contenido, BorderLayout.CENTER);
        return tarjeta;
    }

    // ---------- Actualización de datos ----------

    private void actualizarVista() {
        if (selector.getEstudiante() != null) {
            gestor.setActual(selector.getEstudiante());
        }

        Curso curso = selector.getCurso();
        if (curso == null) {
            for (int i = 0; i < 3; i++) {
                examenesActuales[i] = null;
                lblExamenInfo[i].setText("Examen " + (i + 1) + ": (sin curso)");
                txtExamenNota[i].setText("");
                txtExamenNota[i].setEnabled(false);
                btnExamenGuardar[i].setEnabled(false);
            }
            deshabilitarContinua();
            lblSustiInfo.setText("Sustitutorio: (sin curso)");
            txtSustiNota.setText("");
            txtSustiNota.setEnabled(false);
            btnSustiGuardar.setEnabled(false);
            lblPromedioCurso.setText("Puntos acumulados: --");
            lblDetallePromedio.setText(" ");
            pintarPromedio(Estilo.COLOR_TARJETA, Estilo.COLOR_TEXTO);
            return;
        }

        // 1. Exámenes
        ArrayList<Examen> listaExamenes = new ArrayList<>();
        for (Evaluacion ev : curso.getEvaluaciones()) {
            if (ev instanceof Examen) {
                listaExamenes.add((Examen) ev);
            }
        }

        for (int i = 0; i < 3; i++) {
            if (i < listaExamenes.size()) {
                Examen ex = listaExamenes.get(i);
                examenesActuales[i] = ex;
                String estado = ex.isRendida() ? String.format("%.2f", ex.getNota()) : "pendiente";
                lblExamenInfo[i].setText(ex.getNombre() + " (" + ex.getPeso() + "%): " + estado);
                txtExamenNota[i].setText(ex.isRendida() ? String.valueOf(ex.getNota()) : "");
                txtExamenNota[i].setEnabled(true);
                btnExamenGuardar[i].setEnabled(true);
            } else {
                examenesActuales[i] = null;
                lblExamenInfo[i].setText("Examen " + (i + 1) + ": no registrado");
                txtExamenNota[i].setText("");
                txtExamenNota[i].setEnabled(false);
                btnExamenGuardar[i].setEnabled(false);
            }
        }

        // 2. Continuas
        int idxPrevio = comboContinua.getSelectedIndex();
        cargandoCombos = true;
        continuasActuales.clear();
        comboContinua.removeAllItems();
        for (Evaluacion ev : curso.getEvaluaciones()) {
            if (ev instanceof Continua) {
                Continua c = (Continua) ev;
                continuasActuales.add(c);
                comboContinua.addItem(c.getNombre() + " (" + c.getPeso() + "% del curso)");
            }
        }
        if (!continuasActuales.isEmpty()) {
            int elegir = (idxPrevio >= 0 && idxPrevio < continuasActuales.size()) ? idxPrevio : 0;
            comboContinua.setSelectedIndex(elegir);
        }
        cargandoCombos = false;
        actualizarDetalleContinua();

        // 3. Sustitutorio
        ExamenSustitutorio susti = curso.getSustitutorio();
        if (susti != null && susti.isRendida()) {
            lblSustiInfo.setText("Sustitutorio: " + String.format("%.2f", susti.getNota()));
            txtSustiNota.setText(String.valueOf(susti.getNota()));
        } else {
            lblSustiInfo.setText("Sustitutorio: sin rendir");
            txtSustiNota.setText("");
        }
        txtSustiNota.setEnabled(true);
        btnSustiGuardar.setEnabled(true);

        actualizarPromedio(curso);
    }

    private void deshabilitarContinua() {
        cargandoCombos = true;
        continuasActuales.clear();
        trabajosActuales.clear();
        comboContinua.removeAllItems();
        comboTrabajos.removeAllItems();
        cargandoCombos = false;

        comboContinua.setEnabled(false);
        lblContinuaEstado.setText("Nota: -- | Peso usado: 0%");
        txtTrabajoNombre.setText("");
        txtTrabajoPeso.setText("");
        txtTrabajoNombre.setEnabled(false);
        txtTrabajoPeso.setEnabled(false);
        chkTrabajoGrupal.setEnabled(false);
        btnAgregarTrabajo.setEnabled(false);
        comboTrabajos.setEnabled(false);
        txtTrabajoNota.setText("");
        txtTrabajoNota.setEnabled(false);
        btnGuardarNotaTrabajo.setEnabled(false);
        btnQuitarTrabajo.setEnabled(false);
    }

    private Continua getContinuaSeleccionada() {
        int i = comboContinua.getSelectedIndex();
        return (i >= 0 && i < continuasActuales.size()) ? continuasActuales.get(i) : null;
    }

    private TrabajoContinua getTrabajoSeleccionado() {
        int i = comboTrabajos.getSelectedIndex();
        return (i >= 0 && i < trabajosActuales.size()) ? trabajosActuales.get(i) : null;
    }

    private void actualizarDetalleContinua() {
        Continua c = getContinuaSeleccionada();
        if (c == null) {
            deshabilitarContinua();
            return;
        }
        comboContinua.setEnabled(true);
        txtTrabajoNombre.setEnabled(true);
        txtTrabajoPeso.setEnabled(true);
        chkTrabajoGrupal.setEnabled(true);
        btnAgregarTrabajo.setEnabled(true);

        String notaTxt = c.isRendida() ? String.format("%.2f", c.getNota()) : "sin notas";
        String compTxt = c.isCompleta() ? "completa" : "incompleta";
        lblContinuaEstado.setText(String.format("Nota: %s (%s) | Peso usado: %.1f%%",
                notaTxt, compTxt, c.getPesoInterno()));

        int idxTrabPrevio = comboTrabajos.getSelectedIndex();
        cargandoCombos = true;
        trabajosActuales = c.getTrabajos();
        comboTrabajos.removeAllItems();
        for (TrabajoContinua t : trabajosActuales) {
            comboTrabajos.addItem(t.toString());
        }
        if (!trabajosActuales.isEmpty()) {
            int elegir = (idxTrabPrevio >= 0 && idxTrabPrevio < trabajosActuales.size()) ? idxTrabPrevio : 0;
            comboTrabajos.setSelectedIndex(elegir);
        }
        cargandoCombos = false;
        actualizarCampoNotaTrabajo();
    }

    private void actualizarCampoNotaTrabajo() {
        TrabajoContinua t = getTrabajoSeleccionado();
        boolean hay = (t != null);
        comboTrabajos.setEnabled(hay);
        txtTrabajoNota.setEnabled(hay);
        btnGuardarNotaTrabajo.setEnabled(hay);
        btnQuitarTrabajo.setEnabled(hay);
        if (hay) {
            txtTrabajoNota.setText(t.isRendido() ? String.valueOf(t.getNota()) : "");
        } else {
            txtTrabajoNota.setText("");
        }
    }

    // Colores de la insignia (solo presentación)
    private void pintarPromedio(Color fondo, Color texto) {
        lblPromedioCurso.setBackground(fondo);
        lblPromedioCurso.setForeground(texto);
    }

    // "Para aprobar (10.5) te faltan X puntos" o aviso de que ya está asegurado
    private String textoFaltan(double puntosGanados) {
        double minimo = Curso.NOTA_MINIMA_APROBATORIA;
        if (puntosGanados >= minimo - 0.0001) {
            return "Ya aseguraste el mínimo para aprobar (" + minimo + ")";
        }
        return "Para aprobar (" + minimo + ") te faltan " + String.format("%.2f", minimo - puntosGanados)
                + " puntos";
    }

    // Puntos acumulados del curso (nota x peso) y su estado: la insignia toma el color del estado.
    // La línea de abajo explica el avance: promedio de lo rendido, % evaluado y lo que falta para aprobar.
    private void actualizarPromedio(Curso curso) {
        EstadoCurso estado = evaluador.estadoDe(curso);
        double ganados = simulador.puntosGanados(curso);
        double evaluado = Math.max(0, 100 - simulador.pesoPendiente(curso));
        if (estado == null) {
            lblPromedioCurso.setText("Puntos acumulados: 0.00 de 20 - sin notas todavía");
            lblDetallePromedio.setText("Registra una nota para ver tu avance en este curso.");
            pintarPromedio(Estilo.COLOR_TARJETA, Estilo.COLOR_TEXTO);
            return;
        }
        lblPromedioCurso.setText(String.format("Puntos acumulados: %.2f de 20 - %s",
                ganados, textoEstado(estado)));
        lblDetallePromedio.setText(String.format("Promedio de lo rendido: %.2f  ·  Evaluado: %.1f%%  ·  %s",
                curso.calcularPromedio(), evaluado, textoFaltan(ganados)));
        pintarPromedio(colorDe(estado), Color.WHITE);
    }

    // Texto de la insignia: "Vas aprobando" aclara que todavía no está asegurado
    private String textoEstado(EstadoCurso estado) {
        if (estado == EstadoCurso.VAS_APROBANDO) {
            return estado.getTexto() + " (aún no asegurado)";
        }
        return estado.getTexto();
    }

    private Color colorDe(EstadoCurso estado) {
        if (estado == EstadoCurso.APROBADO) {
            return Estilo.COLOR_APROBADO;
        }
        if (estado == EstadoCurso.VAS_APROBANDO) {
            return Estilo.COLOR_VAS_APROBANDO;
        }
        if (estado == EstadoCurso.EN_RIESGO) {
            return Estilo.COLOR_EN_RIESGO;
        }
        return Estilo.COLOR_DESAPROBADO;
    }

    // ---------- Acciones de Exámenes y Sustitutorio ----------

    private void guardarExamen(int indice) {
        Curso curso = selector.getCurso();
        Examen examen = examenesActuales[indice];
        if (curso == null || examen == null) {
            return;
        }
        double nota;
        try {
            nota = Double.parseDouble(txtExamenNota[indice].getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Escribe un número válido (ej. 14.5).",
                    "Dato inválido", JOptionPane.ERROR_MESSAGE);
            txtExamenNota[indice].requestFocus();
            return;
        }
        try {
            gestor.asignarNota(curso, examen, nota);
            actualizarVista();
            JOptionPane.showMessageDialog(this,
                    examen.getNombre() + " guardado con nota " + nota + ".",
                    "Nota registrada", JOptionPane.INFORMATION_MESSAGE);
        } catch (NotaInvalidaException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Nota inválida", JOptionPane.ERROR_MESSAGE);
            txtExamenNota[indice].requestFocus();
        }
    }

    private void guardarSustitutorio() {
        Curso curso = selector.getCurso();
        if (curso == null) {
            return;
        }
        double nota;
        try {
            nota = Double.parseDouble(txtSustiNota.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Escribe un número válido (ej. 15.0).",
                    "Dato inválido", JOptionPane.ERROR_MESSAGE);
            txtSustiNota.requestFocus();
            return;
        }
        // Validar ANTES de crear el sustitutorio: una nota inválida no debe dejar uno vacío en el curso
        if (Double.isNaN(nota) || nota < Evaluacion.NOTA_MINIMA || nota > Evaluacion.NOTA_MAXIMA) {
            JOptionPane.showMessageDialog(this,
                    "La nota debe estar entre " + (int) Evaluacion.NOTA_MINIMA + " y "
                            + (int) Evaluacion.NOTA_MAXIMA + ". Recibido: " + nota,
                    "Nota inválida", JOptionPane.ERROR_MESSAGE);
            txtSustiNota.requestFocus();
            return;
        }
        try {
            ExamenSustitutorio susti = curso.obtenerOCrearSustitutorio();
            gestor.asignarNota(curso, susti, nota);
            actualizarVista();
            JOptionPane.showMessageDialog(this,
                    "Examen sustitutorio guardado con nota " + nota + ".",
                    "Sustitutorio registrado", JOptionPane.INFORMATION_MESSAGE);
        } catch (NotaInvalidaException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Nota inválida", JOptionPane.ERROR_MESSAGE);
            txtSustiNota.requestFocus();
        }
    }

    // ---------- Acciones de Trabajos de Continua ----------

    private void agregarTrabajoContinua() {
        Curso curso = selector.getCurso();
        Continua continua = getContinuaSeleccionada();
        if (curso == null || continua == null) {
            return;
        }
        String nombre = txtTrabajoNombre.getText().trim();
        if (nombre.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe el nombre del trabajo.",
                    "Dato inválido", JOptionPane.ERROR_MESSAGE);
            txtTrabajoNombre.requestFocus();
            return;
        }
        double peso;
        try {
            peso = Double.parseDouble(txtTrabajoPeso.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Escribe un porcentaje numérico válido.",
                    "Dato inválido", JOptionPane.ERROR_MESSAGE);
            txtTrabajoPeso.requestFocus();
            return;
        }
        try {
            TrabajoContinua trabajo = new TrabajoContinua(nombre, peso, chkTrabajoGrupal.isSelected());
            continua.agregarTrabajo(trabajo);
            txtTrabajoNombre.setText("");
            txtTrabajoPeso.setText("");
            chkTrabajoGrupal.setSelected(false);
            actualizarDetalleContinua();
            actualizarPromedio(curso);
            JOptionPane.showMessageDialog(this,
                    "Trabajo agregado a " + continua.getNombre() + ".",
                    "Trabajo registrado", JOptionPane.INFORMATION_MESSAGE);
        } catch (PesoInvalidoException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Error al agregar trabajo", JOptionPane.ERROR_MESSAGE);
            txtTrabajoPeso.requestFocus();
        }
    }

    private void guardarNotaTrabajo() {
        Curso curso = selector.getCurso();
        TrabajoContinua trabajo = getTrabajoSeleccionado();
        if (curso == null || trabajo == null) {
            return;
        }
        double nota;
        try {
            nota = Double.parseDouble(txtTrabajoNota.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Escribe una nota numérica válida (0 a 20).",
                    "Dato inválido", JOptionPane.ERROR_MESSAGE);
            txtTrabajoNota.requestFocus();
            return;
        }
        try {
            gestor.asignarNotaTrabajo(trabajo, nota);
            actualizarDetalleContinua();
            actualizarPromedio(curso);
            JOptionPane.showMessageDialog(this,
                    "Nota guardada para " + trabajo.getNombre() + ": " + nota + ".",
                    "Nota registrada", JOptionPane.INFORMATION_MESSAGE);
        } catch (NotaInvalidaException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Nota inválida", JOptionPane.ERROR_MESSAGE);
            txtTrabajoNota.requestFocus();
        }
    }

    private void quitarTrabajoContinua() {
        Curso curso = selector.getCurso();
        Continua continua = getContinuaSeleccionada();
        TrabajoContinua trabajo = getTrabajoSeleccionado();
        if (curso == null || continua == null || trabajo == null) {
            return;
        }
        int r = JOptionPane.showConfirmDialog(this,
                "¿Quitar el trabajo \"" + trabajo.getNombre() + "\"?",
                "Confirmar", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            continua.quitarTrabajo(trabajo);
            actualizarDetalleContinua();
            actualizarPromedio(curso);
        }
    }

    // Panel para el JScrollPane: siempre se ajusta al ANCHO de la ventana (nada se corta a los lados)
    // y solo aparece scroll vertical cuando la pantalla es baja. Si sobra alto, se estira.
    private static class PanelAjustado extends JPanel implements Scrollable {

        PanelAjustado(LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientacion, int direccion) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientacion, int direccion) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport
                    && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
