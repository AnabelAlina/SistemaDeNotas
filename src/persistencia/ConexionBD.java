package persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Gestiona los parámetros y conexiones JDBC hacia PostgreSQL.
 * No almacena contraseñas reales por defecto; se configuran en ejecución.
 */
public class ConexionBD {

    private static String url = "jdbc:postgresql://localhost:5432/sistema_notas_unsa";
    private static String usuario = "postgres";
    private static String clave = "";
    private static boolean configurada = false;

    private ConexionBD() {
    }

    public static void configurar(String nuevaUrl, String nuevoUsuario, String nuevaClave) {
        if (nuevaUrl != null && !nuevaUrl.trim().isEmpty()) {
            url = nuevaUrl.trim();
        }
        if (nuevoUsuario != null && !nuevoUsuario.trim().isEmpty()) {
            usuario = nuevoUsuario.trim();
        }
        clave = (nuevaClave == null) ? "" : nuevaClave;
        configurada = true;
    }

    public static boolean isConfigurada() {
        return configurada;
    }

    public static String getUrl() {
        return url;
    }

    public static String getUsuario() {
        return usuario;
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("No se encontró el driver JDBC de PostgreSQL en lib/.", e);
        }
        return DriverManager.getConnection(url, usuario, clave);
    }

    public static boolean probarConexion() {
        try (Connection con = getConnection()) {
            return con != null && !con.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}