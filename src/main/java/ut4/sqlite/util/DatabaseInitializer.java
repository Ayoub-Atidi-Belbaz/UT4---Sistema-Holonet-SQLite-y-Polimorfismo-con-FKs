package ut4.sqlite.util;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

/**
 * En esta clase implemento la utilidad para inicializar y reiniciar la base de datos holonet.db en SQLite.
 * La empleo para dejar el entorno limpio con los datos semilla (planetas) antes de pruebas o ejecuciones.
 *
 * @author Ayoub Atidi Belbaz
 */
public class DatabaseInitializer {

    // Defino la URL JDBC directa a la base de datos SQLite local
    private static final String JDBC_URL = "jdbc:sqlite:holonet.db";

    /**
     * Ejecuto un script SQL empaquetado en los recursos del proyecto.
     *
     * @param rutaRecurso Ruta del script SQL en el classpath (ej: "sql/reset_datos_holonet.sql")
     */
    public static void ejecutarScriptRecurso(String rutaRecurso) {
        // Cargo el stream del archivo SQL desde el classpath
        InputStream is = DatabaseInitializer.class.getClassLoader().getResourceAsStream(rutaRecurso);
        if (is != null) {
            // Abro la conexión JDBC y el Statement asegurando el cierre automático con try-with-resources
            try (Connection conn = DriverManager.getConnection(JDBC_URL);
                 Statement stmt = conn.createStatement();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

                StringBuilder sb = new StringBuilder();
                String linea;
                // Leo el archivo línea por línea acumulando las sentencias hasta encontrar el delimitador ';'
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
     * Restablezco holonet.db a los 3 planetas iniciales de referencia eliminando cualquier nave previa.
     */
    public static void reiniciarBaseDatos() {
        ejecutarScriptRecurso("sql/reset_datos_holonet.sql");
    }

    public static void main(String[] args) {
        reiniciarBaseDatos();
    }
}
