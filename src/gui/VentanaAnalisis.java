package gui;

import app.GestorNotas;
import calculos.EstadisticasNotas;
import calculos.EstadoCurso;
import calculos.EvaluadorCurso;
import calculos.NotasEfectivas;
import calculos.SimuladorNotas;
import evaluaciones.Continua;
import evaluaciones.Evaluacion;
import excepciones.NotaInvalidaException;
import exportacion.Exportable;
import exportacion.ExportadorCSV;
import exportacion.ExportadorHTML;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import modelo.Ciclo;
import modelo.Curso;
import modelo.Estudiante;

/**
 * Ventana de análisis: puntos acumulados, estado del curso (con color), simulador de notas,
 * estadísticas (del curso, del ciclo o de todo el historial) y exportación a CSV o HTML.
 * Reemplaza a MenuAnalisis de la consola. No tiene lógica de cálculo propia:
 * todo sale de EvaluadorCurso, SimuladorNotas, EstadisticasNotas y el modelo.
 */
public class VentanaAnalisis extends JFrame {

    private GestorNotas gestor;
    private SelectorCurso selector;
    private EvaluadorCurso evaluador;
    private SimuladorNotas simulador;
    private Exportable exportador;      // CSV
    private Exportable exportadorHtml;  // HTML

    // Tarjeta "Avance del curso"
    private JLabel lblPuntos;
    private JLabel lblAvance;
    private JLabel lblFaltan;
    private JLabel lblPromedioCurso;
    private JLabel lblPromedioCiclo;
    private JLabel lblPromedioAcumulado;
    private JLabel lblEstado;
    private JLabel lblExplicacion;

    private JLabel lblNotaNecesaria;

    // Controles del simulador
    private JComboBox<String> comboEvalSimular;
    private JTextField txtNotaSimular;
    private JLabel lblResultadoSimulacion;
    private ArrayList<Evaluacion> pendientesSimulables;

    // Estadísticas: 0 = este curso, 1 = todo el ciclo, 2 = todo el historial
    private JComboBox<String> comboAlcance;
    private JTextArea areaEstadisticas;
    private JComboBox<String> comboFormato;

    public VentanaAnalisis(GestorNotas gestor) {
        this(gestor, new ExportadorCSV());
    }

    public VentanaAnalisis(GestorNotas gestor, Exportable exportador) {
        this(gestor, exportador, new ExportadorHTML());
    }

    public VentanaAnalisis(GestorNotas gestor, Exportable exportador, Exportable exportadorHtml) {
        super("Análisis de notas");
        if (gestor == null) {
            throw new IllegalArgumentException("El gestor no puede ser nulo.");
        }
        if (exportador == null) {
            throw new IllegalArgumentException("El exportador no puede ser nulo.");
        }
        this.gestor = gestor;
        this.evaluador = new EvaluadorCurso();
        this.simulador = new SimuladorNotas();
        if (exportadorHtml == null) {
            throw new IllegalArgumentException("El exportador HTML no puede ser nulo.");
        }
        this.exportador = exportador;
        this.exportadorHtml = exportadorHtml;
        this.pendientesSimulables = new ArrayList<>();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(Estilo.COLOR_FONDO);

        // NORTH: selector de estudiante, ciclo y curso (con margen lateral)
        selector = new SelectorCurso(gestor);
        selector.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                mostrar();
            }
        });
        JPanel norte = new JPanel(new BorderLayout());
        norte.setBackground(Estilo.COLOR_FONDO);
        norte.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        norte.add(selector, BorderLayout.CENTER);
        add(norte, BorderLayout.NORTH);

        // CENTER: avance y nota necesaria a la izquierda; simulador y estadísticas a la derecha.
        // Va dentro de un JScrollPane: si la pantalla es baja, aparece scroll y nada se corta.
        JPanel centro = new PanelAjustado(new GridLayout(1, 2, 10, 10));
        centro.setBackground(Estilo.COLOR_FONDO);
        centro.add(crearColumnaIzquierda());
        centro.add(crearColumnaDerecha());

        JScrollPane scrollCentro = new JScrollPane(centro);
        scrollCentro.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        scrollCentro.setBackground(Estilo.COLOR_FONDO);
        scrollCentro.getViewport().setBackground(Estilo.COLOR_FONDO);
        scrollCentro.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollCentro, BorderLayout.CENTER);

        // SOUTH: botones
        add(crearPanelBotones(), BorderLayout.SOUTH);

        mostrar();
        setVisible(true);
    }

    // ---------- Construcción de paneles ----------

    private JLabel crearEtiqueta() {
        JLabel etiqueta = new JLabel(" ");
        etiqueta.setFont(Estilo.FUENTE_NORMAL);
        etiqueta.setForeground(Estilo.COLOR_TEXTO);
        return etiqueta;
    }

    // Columna izquierda: "Avance del curso" y "Nota necesaria"
    private JPanel crearColumnaIzquierda() {
        lblPuntos = crearEtiqueta();
        lblPuntos.setFont(Estilo.FUENTE_SUBTITULO);
        lblPuntos.setForeground(Estilo.COLOR_PRIMARIO);
        lblAvance = crearEtiqueta();
        lblFaltan = crearEtiqueta();
        lblPromedioCurso = crearEtiqueta();
        lblPromedioCiclo = crearEtiqueta();
        lblPromedioAcumulado = crearEtiqueta();

        // Insignia del estado del curso: fondo de color, texto blanco en negrita y mucho margen
        lblEstado = crearEtiqueta();
        lblEstado.setOpaque(true);
        lblEstado.setHorizontalAlignment(SwingConstants.CENTER);
        lblEstado.setFont(Estilo.FUENTE_TITULO);
        lblEstado.setBorder(BorderFactory.createEmptyBorder(12, 24, 12, 24));

        // Frase corta que explica el estado actual (alto reservado para que baje de línea sin cortarse)
        lblExplicacion = crearEtiqueta();
        lblExplicacion.setFont(Estilo.FUENTE_PEQUENA);
        lblExplicacion.setForeground(Estilo.COLOR_TEXTO_SUAVE);
        lblExplicacion.setVerticalAlignment(SwingConstants.TOP);
        lblExplicacion.setPreferredSize(new Dimension(300, 52));

        JPanel lineas = new JPanel(new GridLayout(0, 1, 0, 3));
        lineas.setBackground(Estilo.COLOR_TARJETA);
        lineas.add(lblPuntos);
        lineas.add(lblAvance);
        lineas.add(lblFaltan);
        lineas.add(lblPromedioCurso);
        lineas.add(lblPromedioCiclo);
        lineas.add(lblPromedioAcumulado);

        JPanel bloque = new JPanel(new BorderLayout(0, 8));
        bloque.setBackground(Estilo.COLOR_TARJETA);
        bloque.add(lineas, BorderLayout.NORTH);
        bloque.add(lblEstado, BorderLayout.CENTER);
        bloque.add(lblExplicacion, BorderLayout.SOUTH);

        JPanel tarjetaAvance = Estilo.crearPanelTarjeta("Avance del curso");
        tarjetaAvance.add(bloque, BorderLayout.CENTER);

        // Nota necesaria (alto reservado: el texto largo baja de línea sin cortarse)
        lblNotaNecesaria = crearEtiqueta();
        lblNotaNecesaria.setVerticalAlignment(SwingConstants.TOP);
        lblNotaNecesaria.setPreferredSize(new Dimension(300, 44));

        JPanel tarjetaNota = Estilo.crearPanelTarjeta("Nota necesaria");
        tarjetaNota.add(lblNotaNecesaria, BorderLayout.CENTER);

        JPanel resto = new JPanel(new BorderLayout());
        resto.setBackground(Estilo.COLOR_FONDO);
        resto.add(tarjetaNota, BorderLayout.NORTH);

        JPanel columna = new JPanel(new BorderLayout(0, 10));
        columna.setBackground(Estilo.COLOR_FONDO);
        columna.add(tarjetaAvance, BorderLayout.NORTH);
        columna.add(resto, BorderLayout.CENTER);
        return columna;
    }

    // Columna derecha: "Simulador" arriba y "Estadísticas" ocupando el resto
    private JPanel crearColumnaDerecha() {
        JLabel ayudaSim = new JLabel("Elige una evaluación y una nota para ver tu promedio.");
        ayudaSim.setFont(Estilo.FUENTE_PEQUENA);
        ayudaSim.setForeground(Estilo.COLOR_TEXTO_SUAVE);

        JPanel panelSim = new JPanel(new GridLayout(1, 3, 8, 0));
        panelSim.setBackground(Estilo.COLOR_TARJETA);

        comboEvalSimular = new JComboBox<>();
        Estilo.estilizarCombo(comboEvalSimular);

        txtNotaSimular = new JTextField(5);
        Estilo.estilizarCampo(txtNotaSimular);

        JButton btnSimular = new JButton("Simular");
        Estilo.estilizarBoton(btnSimular, Estilo.COLOR_PRIMARIO);
        btnSimular.setActionCommand("Simular");
        btnSimular.addActionListener(new Escucha());

        panelSim.add(comboEvalSimular);
        panelSim.add(txtNotaSimular);
        panelSim.add(btnSimular);

        // Resultado de la simulación (alto reservado: siempre se ve completo)
        lblResultadoSimulacion = crearEtiqueta();
        lblResultadoSimulacion.setFont(Estilo.FUENTE_SUBTITULO);
        lblResultadoSimulacion.setForeground(Estilo.COLOR_PRIMARIO);
        lblResultadoSimulacion.setVerticalAlignment(SwingConstants.TOP);
        lblResultadoSimulacion.setPreferredSize(new Dimension(300, 40));

        JPanel contenidoSim = new JPanel(new BorderLayout(0, 8));
        contenidoSim.setBackground(Estilo.COLOR_TARJETA);
        contenidoSim.add(ayudaSim, BorderLayout.NORTH);
        contenidoSim.add(panelSim, BorderLayout.CENTER);
        contenidoSim.add(lblResultadoSimulacion, BorderLayout.SOUTH);

        JPanel tarjetaSim = Estilo.crearPanelTarjeta("Simulador \"¿Y si saco...?\"");
        tarjetaSim.add(contenidoSim, BorderLayout.CENTER);

        JPanel columna = new JPanel(new BorderLayout(0, 10));
        columna.setBackground(Estilo.COLOR_FONDO);
        columna.add(tarjetaSim, BorderLayout.NORTH);
        columna.add(crearPanelEstadisticas(), BorderLayout.CENTER);
        return columna;
    }

    // Tarjeta de estadísticas: combo de alcance + área monoespaciada con scroll
    private JPanel crearPanelEstadisticas() {
        JLabel lblVer = new JLabel("Ver:");
        lblVer.setFont(Estilo.FUENTE_NORMAL);
        lblVer.setForeground(Estilo.COLOR_TEXTO);

        comboAlcance = new JComboBox<>(new String[]{
            "Este curso", "Todo el ciclo", "Todo mi historial (acumulado)"});
        Estilo.estilizarCombo(comboAlcance);
        comboAlcance.setActionCommand("Alcance");
        comboAlcance.addActionListener(new Escucha());

        JPanel filaAlcance = new JPanel(new BorderLayout(8, 0));
        filaAlcance.setBackground(Estilo.COLOR_TARJETA);
        filaAlcance.add(lblVer, BorderLayout.WEST);
        filaAlcance.add(comboAlcance, BorderLayout.CENTER);

        areaEstadisticas = new JTextArea();
        areaEstadisticas.setEditable(false);
        areaEstadisticas.setFont(Estilo.FUENTE_MONO);
        areaEstadisticas.setForeground(Estilo.COLOR_TEXTO);
        areaEstadisticas.setBackground(Estilo.COLOR_TARJETA);
        areaEstadisticas.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        areaEstadisticas.setLineWrap(true);
        areaEstadisticas.setWrapStyleWord(true);

        JScrollPane scroll = new JScrollPane(areaEstadisticas);
        scroll.setBorder(BorderFactory.createLineBorder(Estilo.COLOR_BORDE, 1));
        scroll.setPreferredSize(new Dimension(300, 190));

        JPanel contenido = new JPanel(new BorderLayout(0, 8));
        contenido.setBackground(Estilo.COLOR_TARJETA);
        contenido.add(filaAlcance, BorderLayout.NORTH);
        contenido.add(scroll, BorderLayout.CENTER);

        JPanel tarjeta = Estilo.crearPanelTarjeta("Estadísticas de tus notas");
        tarjeta.add(contenido, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearPanelBotones() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
        panel.setBackground(Estilo.COLOR_FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 10, 6, 10));

        Escucha escucha = new Escucha();
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnExportar = new JButton("Exportar");
        Estilo.estilizarBotonSecundario(btnActualizar);
        Estilo.estilizarBoton(btnExportar, Estilo.COLOR_PRIMARIO);

        comboFormato = new JComboBox<>(new String[]{"CSV", "HTML"});
        Estilo.estilizarCombo(comboFormato);

        JLabel lblFormato = new JLabel("Formato:");
        lblFormato.setFont(Estilo.FUENTE_NORMAL);
        lblFormato.setForeground(Estilo.COLOR_TEXTO);

        btnActualizar.setActionCommand("Actualizar");
        btnExportar.setActionCommand("Exportar");
        btnActualizar.addActionListener(escucha);
        btnExportar.addActionListener(escucha);

        panel.add(btnActualizar);
        panel.add(lblFormato);
        panel.add(comboFormato);
        panel.add(btnExportar);
        return panel;
    }

    // ---------- Actualizar pantalla ----------

    private void mostrar() {
        Estudiante estudiante = selector.getEstudiante();
        Ciclo ciclo = selector.getCiclo();
        Curso curso = selector.getCurso();

        if (estudiante == null) {
            limpiar("No hay estudiantes registrados.");
            return;
        }

        // Promedios de ciclo y acumulado
        if (ciclo != null) {
            lblPromedioCiclo.setText("Promedio del ciclo " + ciclo.getNombre() + ": "
                    + formato(ciclo.calcularPromedio()));
        } else {
            lblPromedioCiclo.setText("Promedio del ciclo: (sin ciclo)");
        }
        lblPromedioAcumulado.setText("Promedio acumulado: " + formato(estudiante.calcularPromedio()));

        if (curso == null) {
            limpiarAvance();
            lblPromedioCurso.setText("Promedio del curso: (sin curso)");
            lblNotaNecesaria.setText(" ");
            lblEstado.setText("Sin curso");
            lblEstado.setBackground(Estilo.COLOR_FONDO);
            lblEstado.setForeground(Estilo.COLOR_TEXTO);
            lblExplicacion.setText("Elige un curso arriba para ver su avance.");
            limpiarSimulador();
            actualizarEstadisticas();
            return;
        }

        // Simulador y nota necesaria (disponible incluso si aún no hay notas rendidas)
        actualizarSimulador(curso);
        actualizarAvance(curso);

        // Promedio y estado del curso
        EstadoCurso estado = evaluador.estadoDe(curso);
        if (estado == null) {
            lblPromedioCurso.setText("Promedio de lo rendido: sin notas");
            lblEstado.setText("Todavía no hay notas");
            lblEstado.setBackground(Estilo.COLOR_FONDO);
            lblEstado.setForeground(Estilo.COLOR_TEXTO);
            lblExplicacion.setText("Registra tu primera nota en \"Registro de notas\" para ver tu estado.");
            actualizarEstadisticas();
            return;
        }

        if (esParcial(curso)) {
            lblPromedioCurso.setText("Promedio de lo rendido: " + formato(curso.calcularPromedio())
                    + " (solo lo ya calificado)");
        } else {
            lblPromedioCurso.setText("Promedio final del curso: " + formato(curso.calcularPromedio()));
        }
        lblEstado.setText(textoEstado(estado));
        lblEstado.setBackground(colorDe(estado));
        lblEstado.setForeground(Color.WHITE);
        lblExplicacion.setText("<html>" + textoExplicacion(estado, curso) + "</html>");

        actualizarEstadisticas();
    }

    private void limpiar(String mensaje) {
        limpiarAvance();
        lblPromedioCurso.setText(" ");
        lblPromedioCiclo.setText(" ");
        lblPromedioAcumulado.setText(" ");
        lblNotaNecesaria.setText(" ");
        lblEstado.setText(mensaje);
        lblEstado.setBackground(Estilo.COLOR_FONDO);
        lblEstado.setForeground(Estilo.COLOR_TEXTO);
        lblExplicacion.setText(" ");
        limpiarSimulador();
        areaEstadisticas.setText(mensaje);
    }

    private void limpiarAvance() {
        lblPuntos.setText(" ");
        lblAvance.setText(" ");
        lblFaltan.setText(" ");
    }

    // Puntos acumulados (nota x peso), % evaluado y cuánto falta para aprobar
    private void actualizarAvance(Curso curso) {
        double ganados = simulador.puntosGanados(curso);
        double pendiente = simulador.pesoPendiente(curso);
        double evaluado = Math.max(0, 100 - pendiente);
        double minimo = Curso.NOTA_MINIMA_APROBATORIA;

        lblPuntos.setText("Puntos acumulados: " + formato(ganados) + " de 20");
        lblAvance.setText("Evaluado: " + String.format("%.1f%%", evaluado)
                + "  ·  Pendiente: " + String.format("%.1f%%", Math.max(0, pendiente)));
        if (ganados >= minimo - 0.0001) {
            lblFaltan.setText("Ya aseguraste el mínimo para aprobar (" + minimo + ")");
        } else {
            lblFaltan.setText("Para aprobar (" + minimo + ") te faltan " + formato(minimo - ganados)
                    + " puntos");
        }
    }

    // Texto de la insignia: "Vas aprobando" aclara que todavía no está asegurado
    private String textoEstado(EstadoCurso estado) {
        if (estado == EstadoCurso.VAS_APROBANDO) {
            return estado.getTexto() + " (aún no asegurado)";
        }
        return estado.getTexto();
    }

    // Frase simple que explica qué significa el estado actual y qué falta para aprobar
    private String textoExplicacion(EstadoCurso estado, Curso curso) {
        double minimo = Curso.NOTA_MINIMA_APROBATORIA;
        double ganados = simulador.puntosGanados(curso);
        boolean hayPendientes = simulador.hayEvaluacionesPendientes(curso);
        if (estado == EstadoCurso.APROBADO) {
            if (hayPendientes) {
                return "Ya tienes " + minimo + " puntos o más asegurados: apruebas el curso "
                        + "pase lo que pase con lo que falta.";
            }
            return "El curso terminó con un promedio de " + minimo + " o más: aprobaste.";
        }
        if (estado == EstadoCurso.VAS_APROBANDO) {
            return "Tu promedio de lo rendido es " + minimo + " o más, pero aprobar se asegura al llegar a "
                    + minimo + " puntos acumulados (te faltan " + formato(minimo - ganados) + ").";
        }
        if (estado == EstadoCurso.EN_RIESGO) {
            return "Tu promedio de lo rendido es menor que " + minimo + ", pero aún puedes aprobar "
                    + "con lo que falta (mira \"Nota necesaria\").";
        }
        if (hayPendientes) {
            return "Ya no se llega a " + minimo + " puntos, ni siquiera con 20 en lo que falta.";
        }
        return "El curso terminó con un promedio menor que " + minimo + ".";
    }

    private void limpiarSimulador() {
        pendientesSimulables.clear();
        comboEvalSimular.removeAllItems();
        comboEvalSimular.setEnabled(false);
        txtNotaSimular.setText("");
        txtNotaSimular.setEnabled(false);
        lblResultadoSimulacion.setText(" ");
    }

    private void actualizarSimulador(Curso curso) {
        pendientesSimulables.clear();
        comboEvalSimular.removeAllItems();
        lblResultadoSimulacion.setText(" ");

        if (!simulador.hayEvaluacionesPendientes(curso)) {
            lblNotaNecesaria.setText("Meta (" + formato(curso.getMetaPromedio()) + "): curso finalizado");
        } else {
            double nec = simulador.notaNecesaria(curso, curso.getMetaPromedio());
            if (nec > 20) {
                lblNotaNecesaria.setText("Meta (" + formato(curso.getMetaPromedio()) + "): inalcanzable (> 20)");
            } else {
                String texto = "Necesitas en pendientes para meta ("
                        + formato(curso.getMetaPromedio()) + "): " + formato(nec);
                if (hayContinuaIncompleta(curso)) {
                    // <html> hace que el texto largo baje de línea en vez de cortarse
                    texto = "<html>" + texto + " (aprox.: faltan trabajos por calificar)</html>";
                }
                lblNotaNecesaria.setText(texto);
            }
            for (Evaluacion ev : curso.getEvaluaciones()) {
                if (!ev.isRendida() && !NotasEfectivas.esOpcional(ev)) {
                    pendientesSimulables.add(ev);
                    comboEvalSimular.addItem(ev.getNombre());
                }
            }
        }

        // Opción de simular sustitutorio si aún no se rindió
        if (curso.getSustitutorio() == null || !curso.getSustitutorio().isRendida()) {
            comboEvalSimular.addItem("Examen sustitutorio");
        }

        boolean hayOpciones = comboEvalSimular.getItemCount() > 0;
        comboEvalSimular.setEnabled(hayOpciones);
        txtNotaSimular.setEnabled(hayOpciones);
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

    // True si alguna continua tiene trabajos por agregar o por calificar
    private boolean hayContinuaIncompleta(Curso curso) {
        for (Evaluacion ev : curso.getEvaluaciones()) {
            if (ev instanceof Continua && !((Continua) ev).isCompleta()) {
                return true;
            }
        }
        return false;
    }

    // El promedio es parcial si falta rendir algo (sin contar el sustitutorio)
    // o si hay una continua con trabajos por agregar o por calificar.
    private boolean esParcial(Curso curso) {
        for (Evaluacion ev : curso.getEvaluaciones()) {
            if (NotasEfectivas.esOpcional(ev)) {
                continue;
            }
            if (!ev.isRendida()) {
                return true;
            }
            if (ev instanceof Continua && !((Continua) ev).isCompleta()) {
                return true;
            }
        }
        return false;
    }

    // ---------- Texto de estadísticas ----------

    // Elige qué estadísticas mostrar según el combo: curso, ciclo o todo el historial
    private void actualizarEstadisticas() {
        Estudiante estudiante = selector.getEstudiante();
        Ciclo ciclo = selector.getCiclo();
        Curso curso = selector.getCurso();
        int alcance = comboAlcance.getSelectedIndex();

        String texto;
        if (estudiante == null) {
            texto = "No hay estudiantes registrados.";
        } else if (alcance == 1) {
            if (ciclo == null) {
                texto = "Elige un ciclo.";
            } else {
                texto = textoEstadisticasGlobales(evaluador.estadisticasDeCiclo(ciclo),
                        evaluador.notasEfectivasDeCiclo(ciclo).size(),
                        "las notas del ciclo " + ciclo.getNombre());
            }
        } else if (alcance == 2) {
            texto = textoEstadisticasGlobales(evaluador.estadisticasAcumuladas(estudiante),
                    evaluador.notasEfectivasAcumuladas(estudiante).size(),
                    "todas tus notas de todos los ciclos");
        } else if (curso == null) {
            texto = "Elige un curso.";
        } else if (evaluador.estadoDe(curso) == null) {
            texto = "Todavía no hay notas.";
        } else {
            texto = textoEstadisticas(curso);
        }
        areaEstadisticas.setText(texto);
        areaEstadisticas.setCaretPosition(0);
    }

    // Una línea "etiqueta: valor" con la etiqueta alineada en columna
    private String linea(String etiqueta, String valor) {
        return String.format("%-27s %s\n", etiqueta + ":", valor);
    }

    // Cuerpo común: máxima, mínima, mediana, desviación, tendencia y moda
    private void agregarResumen(StringBuilder sb, EstadisticasNotas est) {
        sb.append(linea("Nota más alta", formato(est.getMaxima())));
        sb.append(linea("Nota más baja", formato(est.getMinima())));
        sb.append(linea("Nota del medio (mediana)", formato(est.getMediana())));
        sb.append(linea("Variación (desviación)", formato(est.getDesviacion())));
        sb.append(linea("Tendencia", est.getTendencia()));
        if (est.getFrecuenciaModa() <= 1) {
            sb.append(linea("Nota más repetida (moda)", "ninguna se repite"));
        } else {
            sb.append(linea("Nota más repetida (moda)", formato(est.getModa()) + " ("
                    + est.getFrecuenciaModa() + " veces)"));
        }
    }

    private String textoEstadisticas(Curso curso) {
        StringBuilder sb = new StringBuilder();
        EstadisticasNotas est = new EstadisticasNotas();
        est.calcularFrecuencias(curso.getEvaluaciones()); // SIEMPRE antes de pedir resultados

        sb.append("Resumen de las notas de este curso:\n\n");
        if (!est.hayDatos()) {
            sb.append("Todavía no hay notas.\n");
        } else {
            agregarResumen(sb, est);
            sb.append("\nTendencia = tu última nota frente al promedio de las anteriores.\n");
        }

        sb.append("\nCuántas notas caen en cada rango:\n");
        for (Map.Entry<String, Integer> entrada : evaluador.distribucionPorRangos(curso).entrySet()) {
            sb.append("  ").append(entrada.getKey()).append(": ").append(entrada.getValue()).append("\n");
        }

        // Avisos de continuas incompletas
        ArrayList<String> avisos = new ArrayList<>();
        for (Evaluacion ev : curso.getEvaluaciones()) {
            if (ev instanceof Continua) {
                Continua c = (Continua) ev;
                if (c.isRendida() && !c.isCompleta()) {
                    avisos.add("Continua " + c.getNumero() + " está incompleta: el promedio y la nota "
                            + "necesaria son aproximados.");
                }
            }
        }
        if (!avisos.isEmpty()) {
            sb.append("\n");
            for (String aviso : avisos) {
                sb.append(aviso).append("\n");
            }
        }
        return sb.toString();
    }

    // Estadísticas de un ciclo o de todo el historial (ya calculadas por EvaluadorCurso)
    private String textoEstadisticasGlobales(EstadisticasNotas est, int cantidad, String alcance) {
        StringBuilder sb = new StringBuilder();
        sb.append("Resumen de ").append(alcance).append(":\n\n");
        if (!est.hayDatos()) {
            sb.append("Todavía no hay notas.\n");
            return sb.toString();
        }
        sb.append(linea("Notas consideradas", String.valueOf(cantidad)));
        agregarResumen(sb, est);
        sb.append("\nTendencia = la última nota frente al promedio de las anteriores.\n");
        return sb.toString();
    }

    private String formato(double valor) {
        return String.format("%.2f", valor);
    }

    // ---------- Acciones de simulación y exportación ----------

    private void ejecutarSimulacion() {
        Curso curso = selector.getCurso();
        int idx = comboEvalSimular.getSelectedIndex();
        if (curso == null || idx < 0) {
            return;
        }

        double nota;
        try {
            nota = Double.parseDouble(txtNotaSimular.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ingresa una nota válida (0 a 20).",
                    "Dato inválido", JOptionPane.ERROR_MESSAGE);
            txtNotaSimular.requestFocus();
            return;
        }

        try {
            String elegido = (String) comboEvalSimular.getSelectedItem();
            double promSimulado;
            if ("Examen sustitutorio".equals(elegido)) {
                promSimulado = simulador.simularSustitutorio(curso, nota);
            } else {
                Evaluacion ev = pendientesSimulables.get(idx);
                promSimulado = simulador.simularNota(curso, ev, nota);
            }
            // <html> hace que el texto baje de línea en vez de cortarse
            lblResultadoSimulacion.setText("<html>Si sacas " + formato(nota) + " en " + elegido
                    + ", tu promedio sería " + formato(promSimulado) + "</html>");
        } catch (NotaInvalidaException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Error en simulación", JOptionPane.ERROR_MESSAGE);
            txtNotaSimular.requestFocus();
        }
    }

    private void exportar() {
        Estudiante est = selector.getEstudiante();
        if (est == null) {
            JOptionPane.showMessageDialog(this, "No hay estudiante seleccionado.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean esHtml = "HTML".equals(comboFormato.getSelectedItem());
        String extension = esHtml ? ".html" : ".csv";
        String rutaDefecto = "datos/reporte_" + est.getCodigo() + extension;
        String ruta = JOptionPane.showInputDialog(this, "Ruta del archivo " + (esHtml ? "HTML" : "CSV") + ":", rutaDefecto);
        if (ruta == null || ruta.trim().isEmpty()) {
            return;
        }

        try {
            Exportable elegido = esHtml ? exportadorHtml : exportador;
            elegido.exportar(est, ruta.trim());
            JOptionPane.showMessageDialog(this, "Reporte exportado en:\n" + ruta.trim(),
                    "Exportación exitosa", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error al exportar: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---------- Listener de los botones ----------

    private class Escucha implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String comando = e.getActionCommand();
            try {
                if (comando.equals("Actualizar")) {
                    selector.recargar();
                } else if (comando.equals("Simular")) {
                    ejecutarSimulacion();
                } else if (comando.equals("Exportar")) {
                    exportar();
                } else if (comando.equals("Alcance")) {
                    actualizarEstadisticas();
                }
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(VentanaAnalisis.this, ex.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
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
