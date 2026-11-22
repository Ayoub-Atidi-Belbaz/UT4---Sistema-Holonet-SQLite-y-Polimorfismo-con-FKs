package ut4.sqlite.util;

import org.hibernate.SessionFactory;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;

/**
 * Clase utilitaria donde aplico el patrón Singleton para crear y distribuir
 * una única instancia pesada de SessionFactory para toda la aplicación.
 *
 * @author Ayoub Atidi Belbaz
 */
public class HibernateUtil {

    // Instancia única inicializada al cargar la clase
    private static final SessionFactory sessionFactory = buildSessionFactory();

    /**
     * Construyo la factoría de sesiones leyendo hibernate.cfg.xml y registrando los metadatos.
     */
    private static SessionFactory buildSessionFactory() {
        SessionFactory sf = null;
        try {
            StandardServiceRegistry standardRegistry = new StandardServiceRegistryBuilder()
                    .configure("hibernate.cfg.xml")
                    .build();

            Metadata metadata = new MetadataSources(standardRegistry)
                    .getMetadataBuilder()
                    .build();

            sf = metadata.getSessionFactoryBuilder().build();
        } catch (Exception ex) {
            System.err.println("❌ Error en la inicialización de SessionFactory: " + ex.getMessage());
            ex.printStackTrace();
        }
        return sf;
    }

    public static SessionFactory getSessionFactory() {
        SessionFactory resultado = sessionFactory;
        return resultado;
    }

    /**
     * Cierro la factoría al finalizar para liberar el pool de conexiones de SQLite.
     */
    public static void shutdown() {
        if (sessionFactory != null) {
            if (!sessionFactory.isClosed()) {
                sessionFactory.close();
            }
        }
    }
}
