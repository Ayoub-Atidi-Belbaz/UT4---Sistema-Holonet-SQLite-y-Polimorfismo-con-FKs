package ut4.sqlite.util;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

/**
 * Utilidad para la inicialización y reinicio de la base de datos holonet.db en SQLite.
 *
 * @author Ayoub Atidi Belbaz
 */
public class DatabaseInitializer {

    private static final String JDBC_URL = "jdbc:sqlite:holonet.db";

    /**
     * Ejecuta un script SQL de recursos delimitado por puntos y comas.
     *
     * @param rutaRecurso Ruta del script SQL en el classpath (ej: "sql/reset_datos_holonet.sql")
     */
    public static void ejecutarScriptRecurso(String rutaRecurso) {
        InputStream is = DatabaseInitializer.class.getClassLoader().getResourceAsStream(rutaRecurso);
        if (is != null) {
            try (Connection conn = DriverManager.getConnection(JDBC_URL);
                 Statement stmt = conn.createStatement();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

                StringBuilder sb = new StringBuilder();
                String linea;
                while ((linea = reader.readLine()) != null) {
                    linea = linea.trim();
                    if (linea.startsWith("--") || linea.isEmpty()) {
                        continue;
                    }
                    sb.append(linea).append(" ");
                    if (linea.endsWith(";")) {
                        String sql = sb.toString().trim();
                        if (!sql.isEmpty()) {
                            stmt.execute(sql);
                        }
                        sb.setLength(0);
                    }
                }
                System.out.println("✔ [HoloNet] Script SQL ejecutado correctamente: " + rutaRecurso);
            } catch (Exception ex) {
                System.err.println("❌ Error ejecutando script SQL (" + rutaRecurso + "): " + ex.getMessage());
            }
        } else {
            System.err.println("❌ No se encontró el recurso SQL: " + rutaRecurso);
        }
    }

    /**
     * Restablece holonet.db a los planetas iniciales de referencia sin naves.
     */
    public static void reiniciarBaseDatos() {
        ejecutarScriptRecurso("sql/reset_datos_holonet.sql");
    }

    public static void main(String[] args) {
        reiniciarBaseDatos();
    }
}
