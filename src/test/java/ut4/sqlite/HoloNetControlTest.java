package ut4.sqlite;

import java.util.List;
import org.hibernate.Session;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import ut4.sqlite.controlador.HoloNetControl;
import ut4.sqlite.modelo.CazaLigero;
import ut4.sqlite.modelo.DestructorEstelar;
import ut4.sqlite.modelo.Nave;
import ut4.sqlite.modelo.Planeta;
import ut4.sqlite.util.DatabaseInitializer;
import ut4.sqlite.util.HibernateUtil;

import static org.junit.jupiter.api.Assertions.*;

/**
 * En esta suite de pruebas unitarias y de integración valido el Sistema HoloNet SQLite.
 * Compruebo la persistencia polimórfica (InheritanceType.JOINED), integridad de claves foráneas
 * y las 5 operaciones obligatorias y de ampliación.
 *
 * @author Ayoub Atidi Belbaz
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class HoloNetControlTest {

    // Instancio mi controlador para ejecutar las operaciones de prueba
    private static final HoloNetControl control = new HoloNetControl();

    @BeforeEach
    public void setUp() {
        // Antes de cada test, garantizo que la base de datos comience limpia con los 3 planetas semilla
        DatabaseInitializer.reiniciarBaseDatos();
    }

    @AfterAll
    public static void tearDown() {
        // Al terminar toda la suite, restauro la BD y cierro la factoría de sesiones
        DatabaseInitializer.reiniciarBaseDatos();
        HibernateUtil.shutdown();
    }

    @Test
    @Order(1)
    @DisplayName("Test 1: Comprobación de planetas de referencia iniciales")
    public void testPlanetasIniciales() {
        // Verifico que los tres planetas base de Star Wars existen en la BD SQLite
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Planeta coruscant = session.find(Planeta.class, 1);
            Planeta yavin = session.find(Planeta.class, 2);
            Planeta tatooine = session.find(Planeta.class, 3);

            assertNotNull(coruscant, "El planeta Coruscant (ID 1) debe existir");
            assertNotNull(yavin, "El planeta Yavin IV (ID 2) debe existir");
            assertNotNull(tatooine, "El planeta Tatooine (ID 3) debe existir");

            assertEquals("Coruscant", coruscant.getNombre());
            assertEquals("Yavin IV", yavin.getNombre());
            assertEquals("Tatooine", tatooine.getNombre());
        }
    }

    @Test
    @Order(2)
    @DisplayName("Test 2: Operación 1 - Alta polimórfica JOINED (CazaLigero y DestructorEstelar)")
    public void testAltaPolimorfica() {
        // Recupero los planetas para asociar a las naves
        Planeta yavin;
        Planeta coruscant;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            yavin = session.find(Planeta.class, 2);
            coruscant = session.find(Planeta.class, 1);
        }

        // Instancio un caza ligero y un destructor estelar
        CazaLigero caza = new CazaLigero("Ala-X T-65", "Incom T-65B", "Estable", yavin, 90);
        DestructorEstelar destructor = new DestructorEstelar("Destructor Imperial", "Clase Imperial I", "Estable", coruscant, 15000);

        // Registro ambas naves con persist()
        control.registrarNuevaNave(caza);
        control.registrarNuevaNave(destructor);

        // Verifico que obtuvieron clave primaria autogenerada en la tabla padre 'naves'
        assertTrue(caza.getId() > 0, "El caza ligero debe recibir una clave primaria autogenerada");
        assertTrue(destructor.getId() > 0, "El destructor estelar debe recibir una clave primaria autogenerada");

        // Abro una sesión limpia para verificar que se recuperan con sus tipos polimórficos reales
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Nave n1 = session.find(Nave.class, caza.getId());
            Nave n2 = session.find(Nave.class, destructor.getId());

            assertNotNull(n1);
            assertNotNull(n2);
            assertInstanceOf(CazaLigero.class, n1);
            assertInstanceOf(DestructorEstelar.class, n2);

            CazaLigero cRecup = (CazaLigero) n1;
            assertEquals(90, cRecup.getPotenciaFuego());
            assertEquals("Ala-X T-65", cRecup.getNombre());

            DestructorEstelar dRecup = (DestructorEstelar) n2;
            assertEquals(15000, dRecup.getCapacidadEscudos());
            assertEquals("Destructor Imperial", dRecup.getNombre());
        }
    }

    @Test
    @Order(3)
    @DisplayName("Test 3: Operación 2 - Sincronización en ciclo detached con session.merge()")
    public void testCicloDetachedMerge() {
        Planeta yavin;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            yavin = session.find(Planeta.class, 2);
        }

        // Inserto una nave inicial
        CazaLigero caza = new CazaLigero("Interceptor RZ", "RZ-1", "Estable", yavin, 80);
        control.registrarNuevaNave(caza);
        int id = caza.getId();

        // Modifico sus propiedades en memoria estando fuera de sesión (estado detached)
        caza.setEstadoSistema("Critico");
        caza.setNombre("Interceptor RZ (Averiado)");
        caza.setPotenciaFuego(88);

        // Aplico merge() para sincronizar con la base de datos
        control.actualizarEstadoDesconectado(caza);

        // Verifico en una nueva sesión que los cambios se persistieron correctamente
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CazaLigero verificado = session.find(CazaLigero.class, id);
            assertNotNull(verificado);
            assertEquals("Critico", verificado.getEstadoSistema());
            assertEquals("Interceptor RZ (Averiado)", verificado.getNombre());
            assertEquals(88, verificado.getPotenciaFuego());
        }
    }

    @Test
    @Order(4)
    @DisplayName("Test 4: Operación 3 - Consulta HQL polimórfica y JOIN FETCH")
    public void testConsultaPolimorficaHQL() {
        Planeta yavin;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            yavin = session.find(Planeta.class, 2);
        }

        // Inserto tres cazas con distinta potencia de fuego
        CazaLigero c1 = new CazaLigero("Caza Débil", "M-1", "Estable", yavin, 40);
        CazaLigero c2 = new CazaLigero("Caza Fuerte 1", "M-2", "Estable", yavin, 85);
        CazaLigero c3 = new CazaLigero("Caza Fuerte 2", "M-3", "Estable", yavin, 95);

        control.registrarNuevaNave(c1);
        control.registrarNuevaNave(c2);
        control.registrarNuevaNave(c3);

        // Consulto cazas con potencia >= 80 y verifico que recupero exactamente los dos esperados
        List<CazaLigero> potentes = control.obtenerCazasPorPotenciaMinima(80);
        assertEquals(2, potentes.size(), "Debe recuperar exactamente los 2 cazas con potencia >= 80");
        for (CazaLigero c : potentes) {
            assertTrue(c.getPotenciaFuego() >= 80);
            assertNotNull(c.getPlanetaOrigen(), "El planeta de origen debe estar cargado por JOIN FETCH");
        }
    }

    @Test
    @Order(5)
    @DisplayName("Test 5: Operación 4 - Baja transaccional de entidad")
    public void testBajaNave() {
        Planeta coruscant;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            coruscant = session.find(Planeta.class, 1);
        }

        // Inserto una nave para eliminar
        DestructorEstelar destructor = new DestructorEstelar("Crucero Pruebas", "Clase Venator", "Estable", coruscant, 20000);
        control.registrarNuevaNave(destructor);
        int id = destructor.getId();

        // Ejecuto la baja física con remove()
        boolean resultado = control.darDeBajaNave(id);
        assertTrue(resultado, "La nave debe ser eliminada correctamente");

        // Verifico que la nave ya no existe en la base de datos
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Nave n = session.find(Nave.class, id);
            assertNull(n, "La nave ya no debe existir en la base de datos");
        }
    }

    @Test
    @Order(6)
    @DisplayName("Test 6: Operación 5 - Importación masiva desde CSV")
    public void testImportacionMasivaCSV() {
        // Ejecuto la importación masiva del archivo CSV y valido que importe las 5 naves
        int importadas = control.importarFlotaDesdeCSV("refuerzos_borde_exterior.csv");
        assertEquals(5, importadas, "El archivo CSV contiene exactamente 5 registros válidos");

        // Compruebo que la base de datos registra exactamente las 5 naves en la tabla general
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<Nave> todas = session.createQuery("FROM Nave", Nave.class).getResultList();
            assertEquals(5, todas.size());
        }
    }
}
