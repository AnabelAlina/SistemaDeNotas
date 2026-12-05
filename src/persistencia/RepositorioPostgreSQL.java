package persistencia;

import java.io.IOException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;

import calculos.PromedioPonderado;
import calculos.PromedioSimple;
import evaluaciones.Continua;
import evaluaciones.Evaluacion;
import evaluaciones.Examen;
import evaluaciones.ExamenSustitutorio;
import evaluaciones.TrabajoContinua;
import excepciones.NotaInvalidaException;
import excepciones.PesoInvalidoException;
import modelo.Ciclo;
import modelo.Curso;
import modelo.Estudiante;

/**
 * Implementación de Repositorio usando JDBC sobre PostgreSQL.
 * Guarda y reconstruye la jerarquía completa en 5 tablas normalizadas.
 */
public class RepositorioPostgreSQL implements Repositorio {

    private ArrayList<String> advertencias;

    public RepositorioPostgreSQL() {
        this.advertencias = new ArrayList<>();
    }

    @Override
    public ArrayList<String> getAdvertencias() {
        return new ArrayList<>(advertencias);
    }

    @Override
    public void guardar(ArrayList<Estudiante> estudiantes) throws IOException {
        if (estudiantes == null) {
            throw new IllegalArgumentException("La lista de estudiantes no puede ser nula.");
        }

        String sqlLimpiar = "DELETE FROM estudiante";
        String sqlEst = "INSERT INTO estudiante (cui, dni, nombres, apellidos, correo, carrera) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlCiclo = "INSERT INTO ciclo (nombre, anio, cui_estudiante) VALUES (?, ?, ?)";
        String sqlCurso = "INSERT INTO curso (codigo, nombre, creditos, meta_promedio, estrategia, id_ciclo) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlEval = "INSERT INTO evaluacion (tipo, nombre, peso, nota, fecha, id_curso) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlTrab = "INSERT INTO trabajo_continua (nombre, peso_interno, nota, grupal, id_evaluacion) VALUES (?, ?, ?, ?, ?)";

        Connection con = null;
        try {
            con = ConexionBD.getConnection();
            con.setAutoCommit(false);

            try (PreparedStatement psLimpiar = con.prepareStatement(sqlLimpiar)) {
                psLimpiar.executeUpdate();
            }

            try (PreparedStatement psEst = con.prepareStatement(sqlEst);
                 PreparedStatement psCiclo = con.prepareStatement(sqlCiclo, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psCurso = con.prepareStatement(sqlCurso, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psEval = con.prepareStatement(sqlEval, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psTrab = con.prepareStatement(sqlTrab)) {

                for (Estudiante est : estudiantes) {
                    psEst.setString(1, est.getCodigo());
                    psEst.setString(2, est.getDni());
                    psEst.setString(3, est.getNombre());
                    psEst.setString(4, est.getApellido());
                    psEst.setString(5, est.getCorreo());
                    psEst.setString(6, est.getCarrera());
                    psEst.executeUpdate();

                    for (Ciclo ciclo : est.getCiclos()) {
                        psCiclo.setString(1, ciclo.getNombre());
                        psCiclo.setInt(2, ciclo.getAnio());
                        psCiclo.setString(3, est.getCodigo());
                        psCiclo.executeUpdate();
                        int idCiclo = obtenerClaveGenerada(psCiclo);

                        for (Curso curso : ciclo.getCursos()) {
                            String nombreEstrategia = (curso.getEstrategia() instanceof PromedioSimple)
                                    ? "SIMPLE" : "PONDERADO";

                            psCurso.setString(1, curso.getCodigo());
                            psCurso.setString(2, curso.getNombre());
                            psCurso.setInt(3, curso.getCreditos());
                            psCurso.setDouble(4, curso.getMetaPromedio());
                            psCurso.setString(5, nombreEstrategia);
                            psCurso.setInt(6, idCiclo);
                            psCurso.executeUpdate();
                            int idCurso = obtenerClaveGenerada(psCurso);

                            for (Evaluacion ev : curso.getEvaluaciones()) {
                                String tipo = obtenerTipoEvaluacion(ev);
                                psEval.setString(1, tipo);
                                psEval.setString(2, ev.getNombre());
                                psEval.setDouble(3, ev.getPeso());

                                if (!(ev instanceof Continua) && ev.isRendida()) {
                                    psEval.setDouble(4, ev.getNota());
                                } else {
                                    psEval.setNull(4, Types.DOUBLE);
                                }

                                if (ev.getFecha() != null) {
                                    psEval.setDate(5, Date.valueOf(ev.getFecha()));
                                } else {
                                    psEval.setNull(5, Types.DATE);
                                }

                                psEval.setInt(6, idCurso);
                                psEval.executeUpdate();
                                int idEvaluacion = obtenerClaveGenerada(psEval);

                                if (ev instanceof Continua) {
                                    Continua cont = (Continua) ev;
                                    for (TrabajoContinua tc : cont.getTrabajos()) {
                                        psTrab.setString(1, tc.getNombre());
                                        psTrab.setDouble(2, tc.getPeso());
                                        if (tc.isRendido()) {
                                            psTrab.setDouble(3, tc.getNota());
                                        } else {
                                            psTrab.setNull(3, Types.DOUBLE);
                                        }
                                        psTrab.setBoolean(4, tc.isEsGrupal());
                                        psTrab.setInt(5, idEvaluacion);
                                        psTrab.executeUpdate();
                                    }
                                }
                            }
                        }
                    }
                }
            }

            con.commit();
        } catch (SQLException e) {
            if (con != null) {
                try {
                    con.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw new IOException("Error al guardar en PostgreSQL: " + e.getMessage(), e);
        } finally {
            if (con != null) {
                try {
                    con.setAutoCommit(true);
                    con.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    @Override
    public ArrayList<Estudiante> cargar() throws IOException {
        advertencias.clear();
        ArrayList<Estudiante> lista = new ArrayList<>();

        String sqlEst = "SELECT cui, dni, nombres, apellidos, correo, carrera FROM estudiante ORDER BY cui";
        String sqlCiclo = "SELECT id, nombre, anio FROM ciclo WHERE cui_estudiante = ? ORDER BY id";
        String sqlCurso = "SELECT id, codigo, nombre, creditos, meta_promedio, estrategia FROM curso WHERE id_ciclo = ? ORDER BY id";
        String sqlEval = "SELECT id, tipo, nombre, peso, nota, fecha FROM evaluacion WHERE id_curso = ? ORDER BY id";
        String sqlTrab = "SELECT nombre, peso_interno, nota, grupal FROM trabajo_continua WHERE id_evaluacion = ? ORDER BY id";

        try (Connection con = ConexionBD.getConnection();
             PreparedStatement psEst = con.prepareStatement(sqlEst);
             PreparedStatement psCiclo = con.prepareStatement(sqlCiclo);
             PreparedStatement psCurso = con.prepareStatement(sqlCurso);
             PreparedStatement psEval = con.prepareStatement(sqlEval);
             PreparedStatement psTrab = con.prepareStatement(sqlTrab);
             ResultSet rsEst = psEst.executeQuery()) {

            while (rsEst.next()) {
                String cui = rsEst.getString("cui");
                String dni = rsEst.getString("dni");
                String nombres = rsEst.getString("nombres");
                String apellidos = rsEst.getString("apellidos");
                String correo = rsEst.getString("correo");
                String carrera = rsEst.getString("carrera");

                Estudiante est = new Estudiante(nombres, apellidos, dni, correo, cui, carrera);

                psCiclo.setString(1, cui);
                try (ResultSet rsCiclo = psCiclo.executeQuery()) {
                    while (rsCiclo.next()) {
                        int idCiclo = rsCiclo.getInt("id");
                        Ciclo ciclo = new Ciclo(rsCiclo.getString("nombre"), rsCiclo.getInt("anio"));

                        psCurso.setInt(1, idCiclo);
                        try (ResultSet rsCurso = psCurso.executeQuery()) {
                            while (rsCurso.next()) {
                                int idCurso = rsCurso.getInt("id");
                                Curso curso = new Curso(
                                        rsCurso.getString("codigo"),
                                        rsCurso.getString("nombre"),
                                        rsCurso.getInt("creditos"),
                                        rsCurso.getDouble("meta_promedio"));

                                String estStr = rsCurso.getString("estrategia");
                                if ("SIMPLE".equalsIgnoreCase(estStr)) {
                                    curso.setEstrategia(new PromedioSimple());
                                } else {
                                    curso.setEstrategia(new PromedioPonderado());
                                }

                                psEval.setInt(1, idCurso);
                                try (ResultSet rsEval = psEval.executeQuery()) {
                                    while (rsEval.next()) {
                                        int idEval = rsEval.getInt("id");
                                        String tipo = rsEval.getString("tipo");
                                        String nombreEv = rsEval.getString("nombre");
                                        double peso = rsEval.getDouble("peso");
                                        double notaVal = rsEval.getDouble("nota");
                                        boolean tieneNota = !rsEval.wasNull();

                                        Evaluacion ev = reconstruirEvaluacion(tipo, nombreEv, peso, tieneNota, notaVal);

                                        if (ev instanceof Continua) {
                                            Continua cont = (Continua) ev;
                                            psTrab.setInt(1, idEval);
                                            try (ResultSet rsTrab = psTrab.executeQuery()) {
                                                while (rsTrab.next()) {
                                                    String nomT = rsTrab.getString("nombre");
                                                    double pesoT = rsTrab.getDouble("peso_interno");
                                                    double notaT = rsTrab.getDouble("nota");
                                                    boolean rendidoT = !rsTrab.wasNull();
                                                    boolean grupalT = rsTrab.getBoolean("grupal");

                                                    TrabajoContinua tc = new TrabajoContinua(nomT, pesoT, grupalT);
                                                    if (rendidoT) {
                                                        tc.setNota(notaT);
                                                    }
                                                    cont.agregarTrabajo(tc);
                                                }
                                            }
                                        }

                                        curso.agregarEvaluacion(ev);
                                    }
                                }

                                ciclo.agregarCurso(curso);
                            }
                        }

                        est.agregarCiclo(ciclo);
                    }
                }

                lista.add(est);
            }
        } catch (SQLException | PesoInvalidoException | NotaInvalidaException | IllegalArgumentException e) {
            throw new IOException("Error al cargar desde PostgreSQL: " + e.getMessage(), e);
        }

        return lista;
    }

    private int obtenerClaveGenerada(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
            throw new SQLException("No se pudo obtener el ID generado por PostgreSQL.");
        }
    }

    private String obtenerTipoEvaluacion(Evaluacion ev) {
        if (ev instanceof Examen) {
            return "EXAMEN";
        } else if (ev instanceof Continua) {
            return "CONTINUA";
        } else if (ev instanceof ExamenSustitutorio) {
            return "SUSTITUTORIO";
        }
        return ev.getTipo().toUpperCase();
    }

    private Evaluacion reconstruirEvaluacion(String tipo, String nombre, double peso,
                                             boolean tieneNota, double nota) throws NotaInvalidaException {
        if ("SUSTITUTORIO".equalsIgnoreCase(tipo)) {
            ExamenSustitutorio sust = new ExamenSustitutorio();
            if (tieneNota) {
                sust.setNota(nota);
            }
            return sust;
        }
        if ("CONTINUA".equalsIgnoreCase(tipo)) {
            int numero = extraerNumero(nombre, 1);
            return new Continua(numero, peso);
        }
        int numero = extraerNumero(nombre, 1);
        Examen ex = new Examen(numero, peso);
        if (tieneNota) {
            ex.setNota(nota);
        }
        return ex;
    }

    private int extraerNumero(String nombre, int defecto) {
        if (nombre == null) {
            return defecto;
        }
        String[] partes = nombre.trim().split("\\s+");
        for (int i = partes.length - 1; i >= 0; i--) {
            try {
                return Integer.parseInt(partes[i]);
            } catch (NumberFormatException ignored) {
            }
        }
        return defecto;
    }
}