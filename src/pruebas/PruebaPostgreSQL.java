package pruebas;

import java.util.ArrayList;
import java.util.Scanner;

import app.GestorNotas;
import calculos.PromedioSimple;
import evaluaciones.Continua;
import evaluaciones.Evaluacion;
import evaluaciones.Examen;
import evaluaciones.ExamenSustitutorio;
import evaluaciones.TrabajoContinua;
import modelo.Ciclo;
import modelo.Curso;
import modelo.Estudiante;
import persistencia.ConexionBD;
import persistencia.RepositorioPostgreSQL;
import plan.PlanEstudios;
import plan.PlanEstudios.CursoPlan;

/**
 * Prueba automatizada de persistencia relacional en PostgreSQL.
 * Ejecución: java -cp "out;lib/postgresql-42.7.15.jar" pruebas.PruebaPostgreSQL <clave_postgres>
 */
public class PruebaPostgreSQL {

    private static int fallos = 0;

    private static void verificar(String descripcion, double esperado, double obtenido) {
        boolean ok = Math.abs(esperado - obtenido) < 0.0001;
        if (!ok) fallos++;
        System.out.println((ok ? "OK    " : "FALLO ") + descripcion
                + " -> esperado " + esperado + ", obtenido " + obtenido);
    }

    private static void verificar(String descripcion, Object esperado, Object obtenido) {
        boolean ok = esperado.equals(obtenido);
        if (!ok) fallos++;
        System.out.println((ok ? "OK    " : "FALLO ") + descripcion
                + " -> esperado " + esperado + ", obtenido " + obtenido);
    }

    private static Evaluacion buscarEval(Curso c, String tipo, int numero) {
        for (Evaluacion e : c.getEvaluaciones()) {
            if (e instanceof Continua && tipo.equals("C") && ((Continua) e).getNumero() == numero) return e;
            if (e instanceof Examen && tipo.equals("E") && ((Examen) e).getNumero() == numero) return e;
        }
        throw new IllegalStateException("No se encontró " + tipo + numero);
    }

    public static void main(String[] args) throws Exception {
        String clave = null;
        if (args.length > 0) {
            clave = args[0];
        } else if (System.getenv("PGPASSWORD") != null) {
            clave = System.getenv("PGPASSWORD");
        } else {
            System.out.print("Ingresa la contraseña de PostgreSQL (usuario postgres): ");
            try (Scanner sc = new Scanner(System.in)) {
                if (sc.hasNextLine()) {
                    clave = sc.nextLine();
                }
            }
        }

        ConexionBD.configurar("jdbc:postgresql://localhost:5432/sistema_notas_unsa", "postgres", clave);
        if (!ConexionBD.probarConexion()) {
            System.out.println("FALLO No se pudo conectar a PostgreSQL (sistema_notas_unsa).");
            System.exit(1);
        }

        RepositorioPostgreSQL repo = new RepositorioPostgreSQL();
        ArrayList<Estudiante> respaldoPrevio = repo.cargar();

        try {
            GestorNotas gestor = new GestorNotas(repo);

            Estudiante est = new Estudiante("Karol", "Mamani Quispe", "71234567",
                    "kmamani@unsa.edu.pe", "20261234", "Ingeniería de Sistemas");
            Ciclo ciclo = new Ciclo("2026-B", 2026);
            est.agregarCiclo(ciclo);

            CursoPlan planDsoo = null;
            for (CursoPlan p : PlanEstudios.getCursosPrimerAnioSegundoSemestre()) {
                if (p.getCodigo().equals("2501211")) {
                    planDsoo = p;
                    break;
                }
            }
            Curso dsoo = PlanEstudios.crearCurso(planDsoo, 15.0);

            Continua c1 = (Continua) buscarEval(dsoo, "C", 1);
            TrabajoContinua t1 = new TrabajoContinua("Laboratorio JDBC", 60, false);
            t1.setNota(15.0);
            TrabajoContinua t2 = new TrabajoContinua("Proyecto BD", 40, true);
            t2.setNota(18.0);
            c1.agregarTrabajo(t1);
            c1.agregarTrabajo(t2);

            buscarEval(dsoo, "E", 1).setNota(9.0);
            buscarEval(dsoo, "E", 2).setNota(14.0);

            ExamenSustitutorio susti = new ExamenSustitutorio();
            susti.setNota(16.0);
            dsoo.getEvaluaciones().add(susti);
            ciclo.agregarCurso(dsoo);

            Curso simple = PlanEstudios.crearCurso("2501888", "Taller de Software", 2, 13.0,
                    new double[] {20, 20, 20}, new double[] {10, 15, 15});
            simple.setEstrategia(new PromedioSimple());
            buscarEval(simple, "E", 1).setNota(12.0);
            buscarEval(simple, "E", 2).setNota(18.0);
            ciclo.agregarCurso(simple);

            double promedioEstAntes = est.calcularPromedio();
            double promedioDsooAntes = dsoo.calcularPromedio();
            double promedioSimpleAntes = simple.calcularPromedio();

            gestor.agregarEstudiante(est);
            gestor.guardar();

            GestorNotas gestorRecargado = new GestorNotas(new RepositorioPostgreSQL());
            gestorRecargado.cargar();

            verificar("cantidad de estudiantes recargados de PostgreSQL", 1, gestorRecargado.getEstudiantes().size());
            Estudiante cargado = gestorRecargado.buscarEstudiante("20261234");
            verificar("estudiante recargado existe", true, cargado != null);
            verificar("nombre completo conservado", "Karol Mamani Quispe", cargado.getNombreCompleto());
            verificar("ciclos conservados", 1, cargado.getCiclos().size());
            verificar("cursos conservados", 2, cargado.getCiclos().get(0).getCursos().size());

            Curso dsooCargado = cargado.getCiclos().get(0).getCursos().get(0);
            Continua c1Cargada = (Continua) buscarEval(dsooCargado, "C", 1);
            verificar("trabajos de continua conservados", 2, c1Cargada.getTrabajos().size());
            verificar("nota continua recalculada igual", c1.getNota(), c1Cargada.getNota());
            verificar("sustitutorio conservado", true, dsooCargado.getSustitutorio() != null);
            verificar("nota sustitutorio conservada", 16.0, dsooCargado.getSustitutorio().getNota());
            verificar("promedio de DSOO coincide", promedioDsooAntes, dsooCargado.calcularPromedio());

            Curso simpleCargado = cargado.getCiclos().get(0).getCursos().get(1);
            verificar("promedio de curso con estrategia SIMPLE coincide",
                    promedioSimpleAntes, simpleCargado.calcularPromedio());

            verificar("promedio acumulado del estudiante coincide",
                    promedioEstAntes, cargado.calcularPromedio());
        } finally {
            repo.guardar(respaldoPrevio);
        }

        System.out.println();
        System.out.println(fallos == 0 ? "TODO OK" : "HAY " + fallos + " FALLO(S)");
    }
}