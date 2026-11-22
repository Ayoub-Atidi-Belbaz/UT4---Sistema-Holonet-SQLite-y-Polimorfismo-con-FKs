package ut4.sqlite.main;

import java.util.List;
import org.hibernate.Session;
import ut4.sqlite.controlador.HoloNetControl;
import ut4.sqlite.modelo.CazaLigero;
import ut4.sqlite.modelo.DestructorEstelar;
import ut4.sqlite.modelo.Nave;
import ut4.sqlite.modelo.Planeta;
import ut4.sqlite.util.HibernateUtil;

/**
 * En esta clase principal organizo la demostración y validación integral del Sistema HoloNet SQLite.
 * Ejecuto y documento paso a paso las 5 operaciones obligatorias y la ampliación por consola.
 *
 * @author Ayoub Atidi Belbaz
 */
public class MainHolonet {

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println("   SISTEMA DE INTELIGENCIA TÁCTICA HOLONET - SQLITE (HERENCIA JOINED)           ");
        System.out.println("   Módulo: 2627 - Acceso a Datos (2º DAM) | Alumno: Ayoub Atidi Belbaz          ");
        System.out.println("================================================================================");

        // Inicializo mi controlador de lógica de negocio
        HoloNetControl control = new HoloNetControl();

        // ---------------------------------------------------------------------
        // PASO 1: VERIFICACIÓN INICIAL DEL ENTORNO Y PLANETAS BASE
        // ---------------------------------------------------------------------
        System.out.println("\n[PASO 1] Comprobando planetas de referencia en holonet.db...");
        Planeta coruscant = null;
        Planeta yavin = null;
        Planeta tatooine = null;

        // Abro sesión para verificar si los planetas semilla existen en la base de datos
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            coruscant = session.find(Planeta.class, 1);
            yavin = session.find(Planeta.class, 2);
            tatooine = session.find(Planeta.class, 3);

            // Si falta alguno, inserto los datos semilla de forma segura
            if (coruscant == null || yavin == null || tatooine == null) {
                System.out.println("  -> Inicializando planetas base de referencia...");
                session.beginTransaction();
                session.createNativeMutationQuery(
                    "INSERT OR IGNORE INTO planetas (planeta_id, nombre, clima, afiliacion) VALUES " +
                    "(1, 'Coruscant', 'Templado', 'Imperio'), " +
                    "(2, 'Yavin IV', 'Jungla', 'Alianza Rebelde'), " +
                    "(3, 'Tatooine', 'Árido', 'Neutral')"
                ).executeUpdate();
                session.getTransaction().commit();

                coruscant = session.find(Planeta.class, 1);
                yavin = session.find(Planeta.class, 2);
                tatooine = session.find(Planeta.class, 3);
            }

            System.out.println("  -> Planeta 1: " + (coruscant != null ? coruscant.getNombre() : "No existe"));
            System.out.println("  -> Planeta 2: " + (yavin != null ? yavin.getNombre() : "No existe"));
            System.out.println("  -> Planeta 3: " + (tatooine != null ? tatooine.getNombre() : "No existe"));
        } catch (Exception e) {
            System.err.println("❌ Error en la verificación inicial: " + e.getMessage());
        }

        // ---------------------------------------------------------------------
        // PASO 2: OPERACIÓN 1 - ALTA POLIMÓRFICA (session.persist)
        // ---------------------------------------------------------------------
        System.out.println("\n[PASO 2] Operación 1: Alta Polimórfica de CazaLigero y DestructorEstelar...");
        // Instancio las subclases concretas con sus atributos polimórficos
        CazaLigero nuevoCaza = new CazaLigero("Ala-A Rebelde RZ-1", "RZ-1 A-Wing", "Estable", yavin, 105);
        DestructorEstelar nuevoDestructor = new DestructorEstelar("Destructor Estelar Venator", "Clase Venator", "Estable", coruscant, 28000);

        // Registro ambas naves usando el método polimórfico de mi controlador
        control.registrarNuevaNave(nuevoCaza);
        control.registrarNuevaNave(nuevoDestructor);

        int idCazaPrueba = nuevoCaza.getId();
        int idDestructorPrueba = nuevoDestructor.getId();
        System.out.println("  -> Caza Ligero insertado con ID: " + idCazaPrueba);
        System.out.println("  -> Destructor Estelar insertado con ID: " + idDestructorPrueba);

        // ---------------------------------------------------------------------
        // PASO 3: OPERACIÓN 2 - CICLO DETACHED CON MERGE (session.merge)
        // ---------------------------------------------------------------------
        System.out.println("\n[PASO 3] Operación 2: Ciclo Detached y Sincronización con session.merge()...");
        Nave naveDetached = null;
        // Recupero la entidad y cierro la sesión para que pase a estado desasociado (detached)
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            naveDetached = session.find(Nave.class, idCazaPrueba);
            System.out.println("  -> Entidad recuperada en sesión: " + naveDetached);
        }

        if (naveDetached != null) {
            System.out.println("  -> Modificando estado de la nave fuera de sesión (DETACHED)...");
            // Modifico los campos en memoria fuera del contexto de persistencia
            naveDetached.setEstadoSistema("Critico");
            naveDetached.setNombre("Ala-A Rebelde RZ-1 (Dañado en combate)");

            // Vuelvo a sincronizar los cambios con la base de datos mediante merge()
            control.actualizarEstadoDesconectado(naveDetached);

            // Verifico en una nueva sesión que los cambios realmente se han guardado en SQLite
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Nave verificada = session.find(Nave.class, idCazaPrueba);
                System.out.println("  -> Entidad tras merge en BD: " + verificada);
            }
        }

        // ---------------------------------------------------------------------
        // PASO 4: OPERACIÓN 3 - CONSULTA POLIMÓRFICA HQL (JOIN FETCH)
        // ---------------------------------------------------------------------
        System.out.println("\n[PASO 4] Operación 3: Consulta Polimórfica (Cazas con potencia >= 80)...");
        // Consulto los cazas con potencia suficiente evitando el problema del N+1 con JOIN FETCH
        List<CazaLigero> cazasPotentes = control.obtenerCazasPorPotenciaMinima(80);
        System.out.println("  -> Total de cazas recuperados: " + cazasPotentes.size());
        for (CazaLigero caza : cazasPotentes) {
            System.out.println("     * " + caza.getNombre() + " | Modelo: " + caza.getModelo() 
                    + " | Potencia: " + caza.getPotenciaFuego() 
                    + " | Planeta: " + (caza.getPlanetaOrigen() != null ? caza.getPlanetaOrigen().getNombre() : "N/A"));
        }

        // ---------------------------------------------------------------------
        // PASO 5: OPERACIÓN 4 - ELIMINACIÓN CON session.remove()
        // ---------------------------------------------------------------------
        System.out.println("\n[PASO 5] Operación 4: Eliminación de nave (ID: " + idDestructorPrueba + ")...");
        // Elimino la nave seleccionada asegurando el borrado físico tanto en la tabla hija como en la tabla padre
        boolean bajaOk = control.darDeBajaNave(idDestructorPrueba);
        System.out.println("  -> Resultado de darDeBajaNave(" + idDestructorPrueba + "): " + bajaOk);

        // ---------------------------------------------------------------------
        // PASO 6: OPERACIÓN 5 - AMPLIACIÓN: IMPORTACIÓN MASIVA DESDE CSV
        // ---------------------------------------------------------------------
        System.out.println("\n[PASO 6] Operación 5 (Ampliación): Carga masiva de flota desde refuerzos_borde_exterior.csv...");
        // Cargo e inserto las naves adicionales del archivo CSV usando procesamiento por lotes
        int importadas = control.importarFlotaDesdeCSV("refuerzos_borde_exterior.csv");
        System.out.println("  -> Naves importadas desde CSV: " + importadas);

        // ---------------------------------------------------------------------
        // PASO 7: RECUENTO FINAL DE LA FLOTA EN SQLITE
        // ---------------------------------------------------------------------
        System.out.println("\n[PASO 7] Auditoría final del censo de la flota:");
        // Consulto la tabla base 'FROM Nave' para demostrar el polimorfismo completo de Hibernate
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<Nave> todasLasNaves = session.createQuery("FROM Nave", Nave.class).getResultList();
            System.out.println("  -> Censo total de naves registradas: " + todasLasNaves.size());
            for (Nave n : todasLasNaves) {
                String tipo = "Nave Base";
                if (n instanceof CazaLigero) {
                    tipo = "CAZA LIGERO (Potencia: " + ((CazaLigero) n).getPotenciaFuego() + ")";
                } else {
                    if (n instanceof DestructorEstelar) {
                        tipo = "DESTRUCTOR ESTELAR (Escudos: " + ((DestructorEstelar) n).getCapacidadEscudos() + ")";
                    }
                }
                System.out.println("     [" + n.getId() + "] " + n.getNombre() + " (" + n.getModelo() + ") -> Tipo: " + tipo);
            }
        }

        // Cierro de forma limpia la factoría de sesiones de Hibernate
        HibernateUtil.shutdown();
        System.out.println("\n✔ Demostración completada con éxito sin errores.");
        System.out.println("================================================================================");
    }
}
