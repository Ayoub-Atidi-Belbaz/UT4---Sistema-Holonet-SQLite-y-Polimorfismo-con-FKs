package ut4.sqlite.util;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.hibernate.Session;
import org.hibernate.Transaction;
import ut4.sqlite.modelo.CazaLigero;
import ut4.sqlite.modelo.DestructorEstelar;
import ut4.sqlite.modelo.Planeta;

/**
 * Clase utilitaria que implemento para importar naves en lote desde un archivo CSV.
 * Proceso el fichero garantizando atomicidad mediante una única transacción.
 *
 * @author Ayoub Atidi Belbaz
 */
public class CargadorFlotaCSV {

    /**
     * Importo naves desde un recurso CSV en el classpath y persisto polimórficamente en SQLite.
     *
     * @param nombreFichero Nombre del recurso CSV (ej: "refuerzos_borde_exterior.csv").
     */
    public static void importarDesdeRecursos(String nombreFichero) {
        InputStream is = CargadorFlotaCSV.class.getClassLoader().getResourceAsStream(nombreFichero);
        if (is == null) {
            System.err.println("❌ No se encontró el fichero de despliegue: " + nombreFichero);
        } else {
            Transaction tx = null;
            try (Session session = HibernateUtil.getSessionFactory().openSession();
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

                tx = session.beginTransaction();
                String linea = br.readLine(); // Salto la cabecera
                int contador = 0;

                while ((linea = br.readLine()) != null) {
                    if (!linea.trim().isEmpty()) {
                        String[] datos = linea.split(";");
                        if (datos.length >= 6) {
                            String tipo = datos[0].trim();
                            String nombre = datos[1].trim();
                            String modelo = datos[2].trim();
                            String estado = datos[3].trim();
                            int idPlaneta = Integer.parseInt(datos[4].trim());
                            int valorEspecifico = Integer.parseInt(datos[5].trim());

                            // Utilizo getReference para vincular el planeta por ID sin hacer un SELECT innecesario
                            Planeta planeta = session.getReference(Planeta.class, idPlaneta);

                            // Instancio la subclase correspondiente y persisto respetando la regla sin 'else if'
                            if (tipo.equalsIgnoreCase("CAZA")) {
                                CazaLigero caza = new CazaLigero(nombre, modelo, estado, planeta, valorEspecifico);
                                session.persist(caza);
                                contador++;
                            } else {
                                if (tipo.equalsIgnoreCase("DESTRUCTOR")) {
                                    DestructorEstelar destructor = new DestructorEstelar(nombre, modelo, estado, planeta, valorEspecifico);
                                    session.persist(destructor);
                                    contador++;
                                }
                            }
                        }
                    }
                }
                tx.commit();
                System.out.println("✔ [HoloNet] Despliegue desde CSV completado en SQLite. Naves importadas: " + contador);
            } catch (Exception e) {
                // Si ocurre algún fallo en cualquier línea, hago rollback para no dejar datos corruptos
                if (tx != null) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                }
                System.err.println("❌ Fallo crítico en la carga masiva: " + e.getMessage());
            }
        }
    }
}
