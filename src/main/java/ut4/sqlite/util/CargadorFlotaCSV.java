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
 * Utilidad para la carga y despliegue masivo de escuadrones desde fichero CSV.
 * Implementa la importación por lotes garantizando la atomicidad transaccional.
 *
 * @author Ayoub Atidi Belbaz
 */
public class CargadorFlotaCSV {

    /**
     * Importa naves desde un fichero CSV ubicado en la carpeta de recursos.
     *
     * @param nombreFichero Nombre o ruta relativa del recurso CSV en el classpath.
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
                String linea = br.readLine(); // Saltamos la cabecera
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

                            // TODO 1: Recuperar la referencia al Planeta usando session.getReference()
                            Planeta planeta = session.getReference(Planeta.class, idPlaneta);

                            // TODO 2: Instanciar CazaLigero o DestructorEstelar según el valor de 'tipo'
                            // TODO 3: Persistir la entidad polimórfica en SQLite mediante session.persist()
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
