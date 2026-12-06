package gui;

import app.GestorNotas;
import excepciones.PesoInvalidoException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import modelo.Ciclo;
import modelo.Curso;
import modelo.Estudiante;
import modelo.Persona;

public class VentanaAcademica extends JFrame {

    private GestorNotas gestor;
    private SelectorCurso selector;

    private JTextField txtNombres, txtApellidos, txtDni, txtCui, txtCorreo, txtCarrera;
    private JTextField txtCicloNombre, txtCicloAnio;
    private JTextField txtMetaPredeterminada;
    private JTextField txtCodigo, txtNombreCurso, txtCreditos, txtMetaManual;
    private JTextField txtCont1, txtExam1, txtCont2, txtExam2, txtCont3, txtExam3;
    private JTextField txtNuevaMeta;

    public VentanaAcademica(GestorNotas gestor) {
        super("Gestión académica");
        if (gestor == null) {
            throw new IllegalArgumentException("El gestor no puede ser nulo.");
        }
        this.gestor = gestor;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1180, 780);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));
        getContentPane().setBackground(Estilo.COLOR_FONDO);

        JPanel contenedor = new JPanel(new BorderLayout(12, 12));
        contenedor.setBackground(Estilo.COLOR_FONDO);
        contenedor.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        Escucha escucha = new Escucha();

        selector = new SelectorCurso(gestor);
        contenedor.add(selector, BorderLayout.NORTH);
        contenedor.add(crearPanelEstudiante(escucha), BorderLayout.WEST);

        JPanel centro = new JPanel(new BorderLayout(0, 10));
        centro.setBackground(Estilo.COLOR_FONDO);

        JPanel arriba = new JPanel(new GridLayout(0, 1, 0, 10));
        arriba.setBackground(Estilo.COLOR_FONDO);
        arriba.add(crearPanelCiclo(escucha));
        arriba.add(crearPanelPredeterminados(escucha));

        centro.add(arriba, BorderLayout.NORTH);
        centro.add(crearPanelCursoManual(escucha), BorderLayout.CENTER);
        centro.add(crearPanelCorregir(escucha), BorderLayout.SOUTH);
        JScrollPane scrollCentro = new JScrollPane(centro);
        scrollCentro.setBorder(BorderFactory.createEmptyBorder());
        scrollCentro.getViewport().setBackground(Estilo.COLOR_FONDO);
        scrollCentro.getVerticalScrollBar().setUnitIncrement(16);
        contenedor.add(scrollCentro, BorderLayout.CENTER);

        add(contenedor, BorderLayout.CENTER);
        setVisible(true);
    }
    private JPanel crearPanelEstudiante(ActionListener escucha) {
        JPanel tarjeta = Estilo.crearPanelTarjeta("Registrar estudiante");

        JPanel formulario = new JPanel(new GridLayout(6, 2, 8, 8));
        formulario.setBackground(Estilo.COLOR_TARJETA);

        txtNombres = crearCampo(13);
        txtApellidos = crearCampo(13);
        txtDni = crearCampo(13);
        txtCui = crearCampo(13);
        txtCorreo = crearCampo(13);
        txtCarrera = crearCampo(13);

        agregarFila(formulario, "Nombres:", txtNombres);
        agregarFila(formulario, "Apellidos:", txtApellidos);
        agregarFila(formulario, "DNI (8 dígitos):", txtDni);
        agregarFila(formulario, "CUI (8 cifras):", txtCui);
        agregarFila(formulario, "Correo (@unsa.edu.pe):", txtCorreo);
        agregarFila(formulario, "Carrera:", txtCarrera);

        JPanel botones = new JPanel(new GridLayout(1, 2, 8, 0));
        botones.setBackground(Estilo.COLOR_TARJETA);
        botones.add(crearBotonPrincipal("Registrar", Estilo.COLOR_PRIMARIO, escucha));
        botones.add(crearBotonSecundario("Limpiar", escucha));

        tarjeta.add(formulario, BorderLayout.CENTER);
        tarjeta.add(botones, BorderLayout.SOUTH);
        return tarjeta;
    }

    private JPanel crearPanelCiclo(ActionListener escucha) {
        JPanel tarjeta = Estilo.crearPanelTarjeta("Ciclo (del estudiante elegido arriba)");

        JPanel panel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 2));
        panel.setBackground(Estilo.COLOR_TARJETA);

        txtCicloNombre = crearCampo(10);
        txtCicloAnio = crearCampo(6);
        panel.add(etiqueta("Nombre (ej. 2026-B):"));
        panel.add(txtCicloNombre);
        panel.add(etiqueta("Año:"));
        panel.add(txtCicloAnio);
        panel.add(crearBotonPrincipal("Agregar ciclo", Estilo.COLOR_PRIMARIO, escucha));

        tarjeta.add(panel, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearPanelPredeterminados(ActionListener escucha) {
        JPanel tarjeta = Estilo.crearPanelTarjeta("Cursos predeterminados (del ciclo elegido arriba)");

        JPanel panel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 2));
        panel.setBackground(Estilo.COLOR_TARJETA);

        txtMetaPredeterminada = crearCampo("14", 6);
        panel.add(etiqueta("Meta de promedio (0 a 20):"));
        panel.add(txtMetaPredeterminada);
        panel.add(crearBotonPrincipal("Cargar cursos predeterminados", Estilo.COLOR_PRIMARIO, escucha));

        tarjeta.add(panel, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearPanelCursoManual(ActionListener escucha) {
        JPanel tarjeta = Estilo.crearPanelTarjeta("Curso manual (los 6 porcentajes deben sumar 100)");

        txtCodigo = crearCampo(10);
        txtNombreCurso = crearCampo(14);
        txtCreditos = crearCampo(5);
        txtMetaManual = crearCampo("14", 5);
        txtCont1 = crearCampo(4);
        txtExam1 = crearCampo(4);
        txtCont2 = crearCampo(4);
        txtExam2 = crearCampo(4);
        txtCont3 = crearCampo(4);
        txtExam3 = crearCampo(4);

        // Cada dato lleva su etiqueta ENCIMA del campo: el campo usa todo el ancho de su columna
        JPanel datos = new JPanel(new GridLayout(1, 4, 10, 0));
        datos.setBackground(Estilo.COLOR_TARJETA);
        datos.add(crearBloqueCampo("Código:", txtCodigo));
        datos.add(crearBloqueCampo("Nombre:", txtNombreCurso));
        datos.add(crearBloqueCampo("Créditos (1 a 10):", txtCreditos));
        datos.add(crearBloqueCampo("Meta (0 a 20):", txtMetaManual));

        JPanel porcentajes = new JPanel(new GridLayout(1, 6, 8, 0));
        porcentajes.setBackground(Estilo.COLOR_TARJETA);
        porcentajes.add(crearBloqueCampo("Continua 1 %", txtCont1));
        porcentajes.add(crearBloqueCampo("Examen 1 %", txtExam1));
        porcentajes.add(crearBloqueCampo("Continua 2 %", txtCont2));
        porcentajes.add(crearBloqueCampo("Examen 2 %", txtExam2));
        porcentajes.add(crearBloqueCampo("Continua 3 %", txtCont3));
        porcentajes.add(crearBloqueCampo("Examen 3 %", txtExam3));

        JPanel boton = new JPanel(new GridLayout(1, 1));
        boton.setBackground(Estilo.COLOR_TARJETA);
        boton.add(crearBotonPrincipal("Agregar curso manual", Estilo.COLOR_PRIMARIO, escucha));

        // Apilado vertical: cada fila conserva su altura natural y nada se comprime
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Estilo.COLOR_TARJETA);
        panel.add(datos);
        panel.add(Box.createVerticalStrut(12));
        panel.add(porcentajes);
        panel.add(Box.createVerticalStrut(12));
        panel.add(boton);

        tarjeta.add(panel, BorderLayout.CENTER);
        return tarjeta;
    }

    // Etiqueta arriba y campo debajo, con la altura que el campo necesita
    private JPanel crearBloqueCampo(String texto, JTextField campo) {
        JPanel bloque = new JPanel(new BorderLayout(0, 4));
        bloque.setBackground(Estilo.COLOR_TARJETA);
        bloque.add(etiqueta(texto), BorderLayout.NORTH);
        bloque.add(campo, BorderLayout.CENTER);
        return bloque;
    }
    
    private JPanel crearPanelCorregir(ActionListener escucha) {
        JPanel tarjeta = Estilo.crearPanelTarjeta("Corregir (usa el curso y ciclo elegidos arriba)");

        JPanel panel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 2));
        panel.setBackground(Estilo.COLOR_TARJETA);

        txtNuevaMeta = crearCampo(5);
        panel.add(crearBotonPrincipal("Quitar curso", Estilo.COLOR_DESAPROBADO, escucha));
        panel.add(crearBotonPrincipal("Quitar ciclo", Estilo.COLOR_DESAPROBADO, escucha));
        panel.add(etiqueta("Nueva meta:"));
        panel.add(txtNuevaMeta);
        panel.add(crearBotonSecundario("Cambiar meta", escucha));

        tarjeta.add(panel, BorderLayout.CENTER);
        return tarjeta;
    }

    private JTextField crearCampo(int columnas) {
        JTextField campo = new JTextField(columnas);
        Estilo.estilizarCampo(campo);
        return campo;
    }

    private JTextField crearCampo(String textoInicial, int columnas) {
        JTextField campo = new JTextField(textoInicial, columnas);
        Estilo.estilizarCampo(campo);
        return campo;
    }

    private JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(Estilo.FUENTE_NORMAL);
        l.setForeground(Estilo.COLOR_TEXTO);
        return l;
    }

    private JButton crearBotonPrincipal(String texto, Color colorFondo, ActionListener escucha) {
        JButton b = new JButton(texto);
        Estilo.estilizarBoton(b, colorFondo);
        b.setActionCommand(texto);
        b.addActionListener(escucha);
        return b;
    }

    private JButton crearBotonSecundario(String texto, ActionListener escucha) {
        JButton b = new JButton(texto);
        Estilo.estilizarBotonSecundario(b);
        b.setActionCommand(texto);
        b.addActionListener(escucha);
        return b;
    }

    private void agregarFila(JPanel panel, String texto, JTextField campo) {
        panel.add(etiqueta(texto));
        panel.add(campo);
    }

    private void agregarCelda(JPanel panel, String texto, JTextField campo) {
        panel.add(etiqueta(texto));
        panel.add(campo);
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void mostrarInfo(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso", JOptionPane.INFORMATION_MESSAGE);
    }

    private void errorEnCampo(String mensaje, JTextField campo) {
        mostrarError(mensaje);
        campo.requestFocus();
    }

    private double leerNumero(JTextField campo) {
        String texto = campo.getText().trim().replace(',', '.');
        return Double.parseDouble(texto);
    }

    private void registrarEstudiante() {
        String nombres = txtNombres.getText().trim();
        String apellidos = txtApellidos.getText().trim();
        String dni = txtDni.getText().trim();
        String cui = txtCui.getText().trim();
        String correo = txtCorreo.getText().trim();
        String carrera = txtCarrera.getText().trim();

        try {
            dni = Persona.validarDni(dni);
        } catch (IllegalArgumentException e) {
            errorEnCampo(e.getMessage(), txtDni);
            return;
        }
        if (gestor.existeDni(dni)) {
            errorEnCampo("Ya existe un estudiante con el DNI " + dni + ".", txtDni);
            return;
        }

        try {
            cui = Estudiante.validarCui(cui);
        } catch (IllegalArgumentException e) {
            errorEnCampo(e.getMessage(), txtCui);
            return;
        }
        if (gestor.buscarEstudiante(cui) != null) {
            errorEnCampo("Ya existe un estudiante con el CUI/código " + cui + ".", txtCui);
            return;
        }

        try {
            correo = Estudiante.validarCorreoInstitucional(correo);
        } catch (IllegalArgumentException e) {
            errorEnCampo(e.getMessage(), txtCorreo);
            return;
        }

        if (nombres.isEmpty()) {
            errorEnCampo("Los nombres no pueden estar vacíos.", txtNombres);
            return;
        }
        if (apellidos.isEmpty()) {
            errorEnCampo("Los apellidos no pueden estar vacíos.", txtApellidos);
            return;
        }
        if (carrera.isEmpty()) {
            errorEnCampo("La carrera no puede estar vacía.", txtCarrera);
            return;
        }

        try {
            Estudiante estudiante = new Estudiante(nombres, apellidos, dni, correo, cui, carrera);
            gestor.agregarEstudiante(estudiante);
            mostrarInfo("Estudiante registrado: " + estudiante.getNombreCompleto()
                    + " (CUI " + estudiante.getCodigo() + ").");
            limpiarFormulario();
            selector.recargar();
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
        }
    }

    private void limpiarFormulario() {
        txtNombres.setText("");
        txtApellidos.setText("");
        txtDni.setText("");
        txtCui.setText("");
        txtCorreo.setText("");
        txtCarrera.setText("");
        txtNombres.requestFocus();
    }

    private void agregarCiclo() {
        Estudiante estudiante = selector.getEstudiante();
        if (estudiante == null) {
            mostrarError("Primero registra o elige un estudiante.");
            return;
        }
        int anio;
        try {
            anio = Integer.parseInt(txtCicloAnio.getText().trim());
        } catch (NumberFormatException e) {
            errorEnCampo("El año debe ser un número entero (ej. 2026).", txtCicloAnio);
            return;
        }
        try {
            Ciclo ciclo = new Ciclo(txtCicloNombre.getText(), anio);
            estudiante.agregarCiclo(ciclo);
            txtCicloNombre.setText("");
            txtCicloAnio.setText("");
            selector.recargar();
            mostrarInfo("Ciclo " + ciclo.getNombre() + " agregado. Elígelo en el selector de arriba para cargarle cursos.");
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
        }
    }
    private void cargarPredeterminados() {
        Ciclo ciclo = selector.getCiclo();
        if (ciclo == null) {
            mostrarError("Primero elige un estudiante y un ciclo.");
            return;
        }
        double meta;
        try {
            meta = leerNumero(txtMetaPredeterminada);
        } catch (NumberFormatException e) {
            errorEnCampo("La meta debe ser un número entre 0 y 20.", txtMetaPredeterminada);
            return;
        }
        if (meta < 0 || meta > 20) {
            errorEnCampo("La meta debe estar entre 0 y 20.", txtMetaPredeterminada);
            return;
        }
        try {
            int agregados = ciclo.agregarCursosPredeterminados(meta);
            if (agregados == 0) {
                mostrarInfo("Ese ciclo ya tenía todos los cursos.");
            } else {
                mostrarInfo("Se cargaron " + agregados + " cursos.");
            }
            selector.recargar();
        } catch (PesoInvalidoException | IllegalArgumentException e) {
            mostrarError(e.getMessage());
        }
    }

    private void agregarCursoManual() {
        Ciclo ciclo = selector.getCiclo();
        if (ciclo == null) {
            mostrarError("Primero elige un estudiante y un ciclo.");
            return;
        }
        String codigo = txtCodigo.getText().trim();
        String nombre = txtNombreCurso.getText().trim();
        if (codigo.isEmpty()) {
            errorEnCampo("El código del curso no puede estar vacío.", txtCodigo);
            return;
        }
        if (nombre.isEmpty()) {
            errorEnCampo("El nombre del curso no puede estar vacío.", txtNombreCurso);
            return;
        }

        int creditos;
        try {
            creditos = Integer.parseInt(txtCreditos.getText().trim());
        } catch (NumberFormatException e) {
            errorEnCampo("Los créditos deben ser un número entero.", txtCreditos);
            return;
        }
        if (creditos < 1 || creditos > 10) {
            errorEnCampo("Los créditos deben estar entre 1 y 10.", txtCreditos);
            return;
        }

        double meta;
        try {
            meta = leerNumero(txtMetaManual);
        } catch (NumberFormatException e) {
            errorEnCampo("La meta debe ser un número entre 0 y 20.", txtMetaManual);
            return;
        }
        if (meta < 0 || meta > 20) {
            errorEnCampo("La meta debe estar entre 0 y 20.", txtMetaManual);
            return;
        }

        JTextField[] camposContinua = {txtCont1, txtCont2, txtCont3};
        JTextField[] camposExamen = {txtExam1, txtExam2, txtExam3};
        double[] pesosContinua = new double[3];
        double[] pesosExamen = new double[3];
        for (int i = 0; i < 3; i++) {
            try {
                pesosContinua[i] = leerNumero(camposContinua[i]);
            } catch (NumberFormatException e) {
                errorEnCampo("El porcentaje de la Continua " + (i + 1) + " debe ser un número.", camposContinua[i]);
                return;
            }
            try {
                pesosExamen[i] = leerNumero(camposExamen[i]);
            } catch (NumberFormatException e) {
                errorEnCampo("El porcentaje del Examen " + (i + 1) + " debe ser un número.", camposExamen[i]);
                return;
            }
        }

        try {
            Curso curso = ciclo.agregarCursoManual(codigo, nombre, creditos, meta, pesosExamen, pesosContinua);
            mostrarInfo("Curso agregado: " + curso.getCodigo() + " - " + curso.getNombre() + ".");
            limpiarCursoManual();
            selector.recargar();
        } catch (PesoInvalidoException | IllegalArgumentException e) {
            mostrarError(e.getMessage());
        }
    }

    private void limpiarCursoManual() {
        JTextField[] campos = {txtCodigo, txtNombreCurso, txtCreditos,
            txtCont1, txtExam1, txtCont2, txtExam2, txtCont3, txtExam3};
        for (JTextField c : campos) {
            c.setText("");
        }
    }

    private void quitarCurso() {
        Ciclo ciclo = selector.getCiclo();
        Curso curso = selector.getCurso();
        if (ciclo == null || curso == null) {
            mostrarError("Elige primero el curso que quieres quitar.");
            return;
        }
        int r = JOptionPane.showConfirmDialog(this,
                "¿Quitar el curso " + curso.getCodigo() + " - " + curso.getNombre()
                + "? Se perderán sus notas.",
                "Confirmar", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            ciclo.quitarCurso(curso.getCodigo());
            selector.recargar();
        }
    }

    private void quitarCiclo() {
        Estudiante estudiante = selector.getEstudiante();
        Ciclo ciclo = selector.getCiclo();
        if (estudiante == null || ciclo == null) {
            mostrarError("Elige primero el ciclo que quieres quitar.");
            return;
        }
        int r = JOptionPane.showConfirmDialog(this,
                "¿Quitar el ciclo " + ciclo.getNombre() + " con todos sus cursos y notas?",
                "Confirmar", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            estudiante.quitarCiclo(ciclo.getNombre());
            selector.recargar();
        }
    }

    private void cambiarMeta() {
        Curso curso = selector.getCurso();
        if (curso == null) {
            mostrarError("Elige primero un curso.");
            return;
        }
        double meta;
        try {
            meta = leerNumero(txtNuevaMeta);
        } catch (NumberFormatException e) {
            errorEnCampo("La meta debe ser un número entre 0 y 20.", txtNuevaMeta);
            return;
        }
        try {
            curso.setMetaPromedio(meta);
            mostrarInfo("Meta de " + curso.getCodigo() + " cambiada a " + meta + ".");
            txtNuevaMeta.setText("");
        } catch (IllegalArgumentException e) {
            errorEnCampo(e.getMessage(), txtNuevaMeta);
        }
    }

    private class Escucha implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String comando = e.getActionCommand();
            if (comando.equals("Registrar")) {
                registrarEstudiante();
            } else if (comando.equals("Limpiar")) {
                limpiarFormulario();
            } else if (comando.equals("Agregar ciclo")) {
                agregarCiclo();
            } else if (comando.equals("Cargar cursos predeterminados")) {
                cargarPredeterminados();
            } else if (comando.equals("Agregar curso manual")) {
                agregarCursoManual();
            } else if (comando.equals("Quitar curso")) {
                quitarCurso();
            } else if (comando.equals("Quitar ciclo")) {
                quitarCiclo();
            } else if (comando.equals("Cambiar meta")) {
                cambiarMeta();
            }
        }
    }
}
