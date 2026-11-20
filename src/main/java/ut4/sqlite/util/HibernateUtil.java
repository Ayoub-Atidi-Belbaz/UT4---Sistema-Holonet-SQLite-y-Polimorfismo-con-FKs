package ut4.sqlite.util;

import org.hibernate.SessionFactory;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;

/**
 * Gestor singleton para la creación y distribución de la SessionFactory de Hibernate.
 *
 * @author Ayoub Atidi Belbaz
 */
public class HibernateUtil {

    private static final SessionFactory sessionFactory = buildSessionFactory();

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

    public static void shutdown() {
        if (sessionFactory != null) {
            if (!sessionFactory.isClosed()) {
                sessionFactory.close();
            }
        }
    }
}
