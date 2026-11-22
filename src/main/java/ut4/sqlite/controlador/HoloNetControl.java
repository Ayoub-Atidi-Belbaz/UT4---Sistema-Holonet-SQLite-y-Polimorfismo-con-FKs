package ut4.sqlite.controlador;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import ut4.sqlite.modelo.CazaLigero;
import ut4.sqlite.modelo.DestructorEstelar;
import ut4.sqlite.modelo.Nave;
import ut4.sqlite.modelo.Planeta;
import ut4.sqlite.util.HibernateUtil;

/**
 * Controlador de persistencia que he diseñado para el sistema HoloNet sobre SQLite con estrategia JOINED.
 * Aquí centralizo las operaciones CRUD polimórficas, las consultas HQL y la carga masiva desde CSV.
 * Aplico la regla de punto único de retorno (Single Return) y no utilizo ningún 'else if'.
 *
 * @author Ayoub Atidi Belbaz
 */
public class HoloNetControl {

    /**
     * Operación 1 (Alta Polimórfica):
     * Guardo una nueva nave (CazaLigero o DestructorEstelar) mediante session.persist().
     * La estrategia JOINED inserta automáticamente en la tabla padre (naves) y en la tabla hija correspondiente.
     */
    public void registrarNuevaNave(Nave nave) {
        Transaction tx = null;
        // Abro la sesión con try-with-resources para garantizar su cierre automático
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            session.persist(nave);
            tx.commit();
            System.out.println("✔ [HoloNet] Nave registrada correctamente con ID: " + nave.getId());
        } catch (Exception ex) {
            // Si ocurre cualquier error, hago rollback para mantener la consistencia
            if (tx != null) {
                if (tx.isActive()) {
                    tx.rollback();
                }
            }
            System.err.println("❌ [HoloNet] Error al registrar la nave: " + ex.getMessage());
        }
    }

    /**
     * Operación 2 (Ciclo Detached con merge):
     * Recibo una nave que fue modificada fuera de sesión (en estado detached)
     * y sincronizo sus cambios en la base de datos utilizando session.merge().
     */
    public void actualizarEstadoDesconectado(Nave naveModificada) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            // merge vuelve a enganchar la entidad detached y lanza el UPDATE correspondiente
            session.merge(naveModificada);
            tx.commit();
            System.out.println("✔ [HoloNet] Estado de nave sincronizado mediante merge: ID " + naveModificada.getId());
        } catch (Exception ex) {
            if (tx != null) {
                if (tx.isActive()) {
                    tx.rollback();
                }
            }
            System.err.println("❌ [HoloNet] Error en la actualización detached: " + ex.getMessage());
        }
    }

    /**
     * Operación 3 (Consulta Polimórfica con JOIN FETCH):
     * Recupero los cazas ligeros que cumplan con la potencia de fuego mínima.
     * Utilizo JOIN FETCH sobre planetaOrigen para cargar el planeta en la misma consulta y mitigar el problema N+1.
     */
    public List<CazaLigero> obtenerCazasPorPotenciaMinima(int potenciaMinima) {
        List<CazaLigero> resultados = new ArrayList<>();
        // Consulta HQL polimórfica sobre la subclase CazaLigero
        String hql = "FROM CazaLigero c JOIN FETCH c.planetaOrigen WHERE c.potenciaFuego >= :potenciaMinima";
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<CazaLigero> query = session.createQuery(hql, CazaLigero.class);
            query.setParameter("potenciaMinima", potenciaMinima);
            resultados = query.getResultList();
        } catch (Exception ex) {
            System.err.println("❌ [HoloNet] Error en la consulta polimórfica: " + ex.getMessage());
        }
        // Respeto el Single Return Principle con un único punto de salida
        return resultados;
    }

    /**
     * Operación 4 (Baja Transaccional):
     * Primero localizo la nave por su ID con session.find() y, si existe, la elimino con session.remove().
     * Hibernate se encarga de eliminar primero en la tabla hija y luego en la tabla padre.
     */
    public boolean darDeBajaNave(int idNave) {
        boolean eliminada = false;
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            Nave nave = session.find(Nave.class, idNave);
            if (nave != null) {
                session.remove(nave);
                tx.commit();
                eliminada = true;
                System.out.println("✔ [HoloNet] Nave con ID " + idNave + " dada de baja satisfactoriamente.");
            } else {
                tx.rollback();
                System.out.println("⚠ [HoloNet] No existe ninguna nave registrada con el ID: " + idNave);
            }
        } catch (Exception ex) {
            if (tx != null) {
                if (tx.isActive()) {
                    tx.rollback();
                }
            }
            eliminada = false;
            System.err.println("❌ [HoloNet] Error al dar de baja la nave: " + ex.getMessage());
        }
        return eliminada;
    }

    /**
     * Operación 5 (Ampliación: Despliegue Masivo por Lotes desde CSV):
     * Leo el archivo CSV línea por línea y creo instancias de CazaLigero o DestructorEstelar.
     * Utilizo session.getReference() para vincular el Planeta sin lanzar un SELECT previo innecesario.
     * Si cualquier línea falla, hago rollback completo de toda la importación (atomicidad).
     */
    public int importarFlotaDesdeCSV(String rutaRecurso) {
        int totalProcesadas = 0;
        InputStream is = getClass().getClassLoader().getResourceAsStream(rutaRecurso);
        if (is != null) {
            Transaction tx = null;
            try (Session session = HibernateUtil.getSessionFactory().openSession();
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

                tx = session.beginTransaction();
                String cabecera = br.readLine(); // Descarto la fila de encabezados
                String linea = "";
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

                            // Obtengo la referencia al planeta sin hacer SELECT a la base de datos
                            Planeta planeta = session.getReference(Planeta.class, idPlaneta);

                            // Evalúo el tipo de nave sin utilizar 'else if' (anidado en el else)
                            if (tipo.equalsIgnoreCase("CAZA")) {
                                CazaLigero caza = new CazaLigero(nombre, modelo, estado, planeta, valorEspecifico);
                                session.persist(caza);
                                totalProcesadas++;
                            } else {
                                if (tipo.equalsIgnoreCase("DESTRUCTOR")) {
                                    DestructorEstelar destructor = new DestructorEstelar(nombre, modelo, estado, planeta, valorEspecifico);
                                    session.persist(destructor);
                                    totalProcesadas++;
                                }
                            }
                        }
                    }
                }
                tx.commit();
                System.out.println("✔ [HoloNet] Despliegue masivo completado. Total naves incorporadas: " + totalProcesadas);
            } catch (Exception ex) {
                if (tx != null) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                }
                totalProcesadas = 0;
                System.err.println("❌ [HoloNet] Fallo crítico durante la carga masiva: " + ex.getMessage());
            }
        } else {
            System.err.println("❌ [HoloNet] No se encontró el recurso CSV especificado: " + rutaRecurso);
        }
        return totalProcesadas;
    }
}
