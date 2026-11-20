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
 * Controlador de persistencia para el sistema HoloNet sobre SQLite con estrategia JOINED.
 * Centraliza las operaciones CRUD, consultas polimórficas HQL y carga masiva por lotes.
 *
 * @author Ayoub Atidi Belbaz
 */
public class HoloNetControl {

    /**
     * Operación 1 (Alta Polimórfica):
     * Registra una nueva nave (CazaLigero o DestructorEstelar) mediante session.persist().
     * La estrategia JOINED inserta automáticamente en la tabla padre (naves) y en la tabla hija correspondiente.
     *
     * @param nave Instancia polimórfica de Nave a persistir.
     */
    public void registrarNuevaNave(Nave nave) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            session.persist(nave);
            tx.commit();
            System.out.println("✔ [HoloNet] Nave registrada correctamente con ID: " + nave.getId());
        } catch (Exception ex) {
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
     * Recibe una nave modificada fuera de sesión (en estado detached) y sincroniza sus cambios
     * en la base de datos utilizando session.merge().
     *
     * @param naveModificada Entidad nave con cambios en memoria fuera de sesión.
     */
    public void actualizarEstadoDesconectado(Nave naveModificada) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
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
     * Operación 3 (Consulta Polimórfica):
     * Recupera cazas ligeros que cumplan con una potencia de fuego mínima empleando HQL
     * sobre la subclase CazaLigero y forzando la carga inmediata del planeta de origen mediante JOIN FETCH.
     *
     * @param potenciaMinima Umbral mínimo de potencia de fuego.
     * @return Lista de cazas ligeros con su planeta inicializado.
     */
    public List<CazaLigero> obtenerCazasPorPotenciaMinima(int potenciaMinima) {
        List<CazaLigero> resultados = new ArrayList<>();
        String hql = "FROM CazaLigero c JOIN FETCH c.planetaOrigen WHERE c.potenciaFuego >= :potenciaMinima";
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<CazaLigero> query = session.createQuery(hql, CazaLigero.class);
            query.setParameter("potenciaMinima", potenciaMinima);
            resultados = query.getResultList();
        } catch (Exception ex) {
            System.err.println("❌ [HoloNet] Error en la consulta polimórfica: " + ex.getMessage());
        }
        return resultados;
    }

    /**
     * Operación 4 (Eliminación):
     * Busca la entidad por su clave primaria con session.find() y la elimina mediante session.remove().
     *
     * @param idNave Identificador primario de la nave a dar de baja.
     * @return true si la nave fue localizada y eliminada; false en caso contrario.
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
     * Operación 5 (Ampliación: Despliegue Masivo desde Fichero CSV):
     * Carga por lotes un archivo CSV cifrado, instanciando dinámicamente las subclases correspondientes,
     * vinculando la relación con el planeta de origen y garantizando atomicidad transaccional.
     *
     * @param rutaRecurso Ruta del recurso CSV en el classpath (ej: "refuerzos_borde_exterior.csv").
     * @return Número de naves importadas con éxito.
     */
    public int importarFlotaDesdeCSV(String rutaRecurso) {
        int totalProcesadas = 0;
        InputStream is = getClass().getClassLoader().getResourceAsStream(rutaRecurso);
        if (is != null) {
            Transaction tx = null;
            try (Session session = HibernateUtil.getSessionFactory().openSession();
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

                tx = session.beginTransaction();
                String cabecera = br.readLine();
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

                            Planeta planeta = session.getReference(Planeta.class, idPlaneta);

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
