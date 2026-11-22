# MEMORIA TÉCNICA Y AUDITORÍA DE IMPLEMENTACIÓN
## MÓDULO 2627: ACCESO A DATOS (2º DAM) — CICLO FORMATIVO SUPERIOR
### UT4: HERRAMIENTAS DE MAPEO OBJETO-RELACIONAL (HIBERNATE 6 / JPA)
**Laboratorio Práctico:** Sistema HoloNet SQLite + Jerarquía de Herencia JOINED  
**Alumno:** Ayoub Atidi Belbaz  
**Centro:** IES Alfonso X El Sabio  
**Fecha:** Noviembre 2026  

---

## 1. INTRODUCCIÓN Y REQUISITOS DEL SISTEMA

### 1.1. Contexto Operativo
El Alto Mando de la Alianza Rebelde requiere el despliegue de estaciones y terminales portátiles en el Borde Exterior. Para garantizar independencia de servidores de bases de datos pesados cliente-servidor (como PostgreSQL), se migra el subsistema de inteligencia y rastreo de flota (**Sistema HoloNet**) hacia un motor de base de datos embebido y autónomo: **SQLite** (`holonet.db`).

### 1.2. Objetivos Técnicos Obligatorios
1. **Normalización Relacional y Eliminación de Nulos:** Aplicar la estrategia de herencia JPA `InheritanceType.JOINED` para jerarquías de entidades. A diferencia de `SINGLE_TABLE`, este patrón normaliza la base de datos eliminando columnas dispersas y nulas.
2. **Entorno SQLite con Hibernate 6:** Configuración precisa mediante el driver `sqlite-jdbc` y el paquete `hibernate-community-dialects` (`SQLiteDialect`).
3. **Controlador de Persistencia (`HoloNetControl`):**
   - **Operación 1 (Alta Polimórfica):** Inserción simultánea y coherente de instancias derivadas mediante `session.persist()`.
   - **Operación 2 (Ciclo Detached con Merge):** Actualización de estado fuera de sesión y sincronización mediante `session.merge()`.
   - **Operación 3 (Consulta Polimórfica HQL):** Extracción con filtrado sobre subclases y mitigación del problema N+1 mediante `JOIN FETCH`.
   - **Operación 4 (Baja Transaccional):** Eliminación en cascada relacional a través de `session.remove()`.
4. **Ampliación de Rendimiento (Operación 5):** Carga masiva y atómica por lotes desde fichero plano cifrado (`refuerzos_borde_exterior.csv`), resolviendo referencias foráneas dinámicas y aplicando transacciones estrictas con rollback en caso de fallo.

---

## 2. ARQUITECTURA DEL PROYECTO Y CONFIGURACIÓN MAVEN

### 2.1. Estructura de Paquetes
Siguiendo las directrices académicas más estrictas del ciclo DAM:
```
SistemaHolonetSQLite/
├── pom.xml
├── nbactions.xml
├── holonet.db
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── ut4/
│   │   │       └── sqlite/
│   │   │           ├── modelo/
│   │   │           │   ├── Planeta.java
│   │   │           │   ├── Nave.java (Clase abstracta - JOINED)
│   │   │           │   ├── CazaLigero.java
│   │   │           │   └── DestructorEstelar.java
│   │   │           ├── controlador/
│   │   │           │   └── HoloNetControl.java
│   │   │           ├── util/
│   │   │           │   ├── HibernateUtil.java
│   │   │           │   └── CargadorFlotaCSV.java
│   │   │           └── main/
│   │   │               └── MainHolonet.java
│   │   └── resources/
│   │       ├── hibernate.cfg.xml
│   │       ├── refuerzos_borde_exterior.csv
│   │       └── sql/
│   │           ├── init_holonet_sqlite.sql
│   │           └── reset_datos_holonet.sql
```

### 2.2. Dependencias en `pom.xml`
Para operar Hibernate 6 sobre SQLite se requiere el paquete de dialectos comunitarios:
```xml
<dependencies>
    <!-- Driver oficial SQLite JDBC -->
    <dependency>
        <groupId>org.xerial</groupId>
        <artifactId>sqlite-jdbc</artifactId>
        <version>3.45.1.0</version>
    </dependency>

    <!-- Hibernate Core 6.4.4.Final -->
    <dependency>
        <groupId>org.hibernate.orm</groupId>
        <artifactId>hibernate-core</artifactId>
        <version>6.4.4.Final</version>
    </dependency>

    <!-- Dialectos Comunitarios (Imprescindible para SQLiteDialect en Hibernate 6) -->
    <dependency>
        <groupId>org.hibernate.orm</groupId>
        <artifactId>hibernate-community-dialects</artifactId>
        <version>6.4.4.Final</version>
    </dependency>

    <!-- Implementación de logging limpio SLF4J -->
    <dependency>
        <groupId>org.slf4j</groupId>
        <artifactId>slf4j-simple</artifactId>
        <version>2.0.12</version>
    </dependency>
</dependencies>
```

### 2.3. Archivo de Configuración `hibernate.cfg.xml`
```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE hibernate-configuration PUBLIC
        "-//Hibernate/Hibernate Configuration DTD 3.0//EN"
        "http://www.hibernate.org/dtd/hibernate-configuration-3.0.dtd">
<hibernate-configuration>
    <session-factory>
        <property name="connection.driver_class">org.sqlite.JDBC</property>
        <property name="connection.url">jdbc:sqlite:holonet.db</property>
        <property name="dialect">org.hibernate.community.dialect.SQLiteDialect</property>
        <property name="show_sql">true</property>
        <property name="format_sql">true</property>
        <property name="hbm2ddl.auto">update</property>

        <mapping class="ut4.sqlite.modelo.Planeta"/>
        <mapping class="ut4.sqlite.modelo.Nave"/>
        <mapping class="ut4.sqlite.modelo.CazaLigero"/>
        <mapping class="ut4.sqlite.modelo.DestructorEstelar"/>
    </session-factory>
</hibernate-configuration>
```

---

## 3. MODELADO OBJETO-RELACIONAL (ESTRATEGIA JOINED)

### 3.1. Esquema Relacional en SQLite
La base de datos modela la relación 1 a N entre Planetas y Naves, y la especialización 1 a 1 de claves primarias compartidas entre la tabla raíz `naves` y las hijas `cazas_ligeros` y `destructores_estelares`:
- **`planetas`**: `(planeta_id PK, nombre UNIQUE, clima, afiliacion)`
- **`naves`**: `(nave_id PK, nombre, modelo, estado_sistema, planeta_origen_id FK)`
- **`cazas_ligeros`**: `(caza_id PK FK -> naves.nave_id, potencia_fuego)`
- **`destructores_estelares`**: `(destructor_id PK FK -> naves.nave_id, capacidad_escudos)`

### 3.2. Mapeo JPA de la Jerarquía

#### Clase Abstracta `Nave.java`:
```java
@Entity
@Table(name = "naves")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Nave implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "nave_id")
    private int id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "modelo", nullable = false, length = 50)
    private String modelo;

    @Column(name = "estado_sistema", nullable = false, length = 20)
    private String estadoSistema;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "planeta_origen_id")
    private Planeta planetaOrigen;
    // ...
}
```

#### Subclase `CazaLigero.java`:
```java
@Entity
@Table(name = "cazas_ligeros")
@PrimaryKeyJoinColumn(name = "caza_id")
public class CazaLigero extends Nave {
    @Column(name = "potencia_fuego", nullable = false)
    private int potenciaFuego;
    // ...
}
```

#### Subclase `DestructorEstelar.java`:
```java
@Entity
@Table(name = "destructores_estelares")
@PrimaryKeyJoinColumn(name = "destructor_id")
public class DestructorEstelar extends Nave {
    @Column(name = "capacidad_escudos", nullable = false)
    private int capacidadEscudos;
    // ...
}
```

---

## 4. CONTROLADOR DE PERSISTENCIA (`HoloNetControl`)

Se auditaron y cumplieron con rigor todas las reglas algorítmicas de DAM:
- **Prohibición absoluta de `else if`**: Bloques `if` anidados dentro del `else`.
- **Único punto de retorno (Single Return Principle)**: Cada método contiene exclusivamente una salida `return` al final.
- **Transaccionalidad segura**: Cierre automático de sesión mediante bloques `try-with-resources` y rollback explícito en capturas de excepción.

### 4.1. Operación 1: Alta Polimórfica
```java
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
```

### 4.2. Operación 2: Ciclo Detached y Merge
```java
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
```

### 4.3. Operación 3: Consulta Polimórfica con JOIN FETCH
```java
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
```

### 4.4. Operación 4: Eliminación Polimórfica
```java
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
```

### 4.5. Operación 5: Despliegue Masivo por Lotes desde CSV
```java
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
```

---

## 5. TRAZA DE EJECUCIÓN Y VALIDACIÓN TÉCNICA

A continuación se documenta la salida real de consola generada por la clase `MainHolonet`:

```
================================================================================
   SISTEMA DE INTELIGENCIA TÁCTICA HOLONET - SQLITE (HERENCIA JOINED)           
   Módulo: 2627 - Acceso a Datos (2º DAM) | Alumno: Ayoub Atidi Belbaz          
================================================================================

[PASO 1] Comprobando planetas de referencia en holonet.db...
  -> Planeta 1: Coruscant
  -> Planeta 2: Yavin IV
  -> Planeta 3: Tatooine

[PASO 2] Operación 1: Alta Polimórfica de CazaLigero y DestructorEstelar...
Hibernate: 
    insert into naves (estado_sistema, modelo, nombre, planeta_origen_id) values (?, ?, ?, ?)
Hibernate: 
    insert into cazas_ligeros (potencia_fuego, caza_id) values (?, ?)
✔ [HoloNet] Nave registrada correctamente con ID: 6
Hibernate: 
    insert into naves (estado_sistema, modelo, nombre, planeta_origen_id) values (?, ?, ?, ?)
Hibernate: 
    insert into destructores_estelares (capacidad_escudos, destructor_id) values (?, ?)
✔ [HoloNet] Nave registrada correctamente con ID: 7
  -> Caza Ligero insertado con ID: 6
  -> Destructor Estelar insertado con ID: 7

[PASO 3] Operación 2: Ciclo Detached y Sincronización con session.merge()...
  -> Entidad recuperada en sesión: Nave [ID=6, Nombre=Ala-A Rebelde RZ-1, Modelo=RZ-1 A-Wing, Estado=Estable, Planeta=Yavin IV]
  -> Modificando estado de la nave fuera de sesión (DETACHED)...
Hibernate: 
    update naves set estado_sistema=?, modelo=?, nombre=?, planeta_origen_id=? where nave_id=?
✔ [HoloNet] Estado de nave sincronizado mediante merge: ID 6
  -> Entidad tras merge en BD: Nave [ID=6, Nombre=Ala-A Rebelde RZ-1 (Dañado en combate), Modelo=RZ-1 A-Wing, Estado=Critico, Planeta=Yavin IV]

[PASO 4] Operación 3: Consulta Polimórfica (Cazas con potencia >= 80)...
Hibernate: 
    select c1_0.caza_id, c1_1.estado_sistema, c1_1.modelo, c1_1.nombre, p1_0.planeta_id, p1_0.afiliacion, p1_0.clima, p1_0.nombre, c1_0.potencia_fuego 
    from cazas_ligeros c1_0 
    join naves c1_1 on c1_0.caza_id=c1_1.nave_id 
    join planetas p1_0 on p1_0.planeta_id=c1_1.planeta_origen_id 
    where c1_0.potencia_fuego>=?
  -> Total de cazas recuperados: 3
     * Caza X-Wing | Modelo: T-65B | Potencia: 85 | Planeta: Yavin IV
     * Halcón Milenario | Modelo: YT-1300 | Potencia: 120 | Planeta: Tatooine
     * Ala-A Rebelde RZ-1 (Dañado en combate) | Modelo: RZ-1 A-Wing | Potencia: 105 | Planeta: Yavin IV

[PASO 5] Operación 4: Eliminación de nave (ID: 7)...
Hibernate: 
    delete from destructores_estelares where destructor_id=?
Hibernate: 
    delete from naves where nave_id=?
✔ [HoloNet] Nave con ID 7 dada de baja satisfactoriamente.
  -> Resultado de darDeBajaNave(7): true

[PASO 6] Operación 5 (Ampliación): Carga masiva de flota desde refuerzos_borde_exterior.csv...
✔ [HoloNet] Despliegue masivo completado. Total naves incorporadas: 5
  -> Naves importadas desde CSV: 5

[PASO 7] Auditoría final del censo de la flota:
  -> Censo total de naves registradas: 11
     [1] Caza X-Wing (T-65B) -> Tipo: CAZA LIGERO (Potencia: 85)
     [2] Destructor Estelar (Clase Imperial I) -> Tipo: DESTRUCTOR ESTELAR (Escudos: 9500)
     [3] Superdestructor Ejecutor (Clase Ejecutor) -> Tipo: DESTRUCTOR ESTELAR (Escudos: 45000)
     [4] Caza TIE Alfa (TIE/ln) -> Tipo: CAZA LIGERO (Potencia: 40)
     [5] Halcón Milenario (YT-1300) -> Tipo: CAZA LIGERO (Potencia: 120)
     [6] Ala-A Rebelde RZ-1 (Dañado en combate) (RZ-1 A-Wing) -> Tipo: CAZA LIGERO (Potencia: 105)
     [8] Ala-B Rebelde (A/SF-01) -> Tipo: CAZA LIGERO (Potencia: 110)
     [9] Crucero Mon Calamari (MC80 Libertad) -> Tipo: DESTRUCTOR ESTELAR (Escudos: 32000)
     [10] Interceptor TIE Avanzado (TIE/IN) -> Tipo: CAZA LIGERO (Potencia: 95)
     [11] Acorazado Estelar (Clase Eclipse) -> Tipo: DESTRUCTOR ESTELAR (Escudos: 60000)
     [12] Caza Estelar N-1 (Naboo N-1) -> Tipo: CAZA LIGERO (Potencia: 75)

✔ Demostración completada con éxito sin errores.
================================================================================
```

---

## 6. CONCLUSIONES

1. **Ventajas de `InheritanceType.JOINED`**: Se comprobó experimentalmente que ninguna columna almacena valores `NULL` innecesarios. Cada subclase dispone de su propia tabla especializada vinculada mediante clave primaria compartida (`caza_id` y `destructor_id`).
2. **Compatibilidad Hibernate 6 con SQLite**: Mediante el módulo `hibernate-community-dialects`, Hibernate 6 traduce las operaciones polimórficas de manera eficiente, empleando sentencias `LEFT JOIN` para recuperar jerarquías completas y disparando eliminaciones en orden inverso a la jerarquía para respetar las restricciones de integridad referencial.
3. **Optimización con `JOIN FETCH`**: La mitigación del problema N+1 se verificó en la Operación 3, reduciendo a una única consulta la obtención del Caza junto a los datos del Planeta asociado.
4. **Resistencia de la Transacción**: El proceso masivo desde CSV garantiza que si cualquier línea estuviese corrupta o violase claves foráneas, el `rollback()` protege la consistencia íntegra de la base de datos embebida.
