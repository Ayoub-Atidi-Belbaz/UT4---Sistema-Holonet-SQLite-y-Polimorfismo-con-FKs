# Sistema HoloNet SQLite — Estrategia de Herencia JOINED con Hibernate 6 / JPA

![Java](https://img.shields.io/badge/Java-21-orange?logo=java)
![Hibernate](https://img.shields.io/badge/Hibernate-6.4.4.Final-blue?logo=hibernate)
![SQLite](https://img.shields.io/badge/SQLite-3.45-lightgrey?logo=sqlite)
![Maven](https://img.shields.io/badge/Maven-3.9-red?logo=apachemaven)
![Build](https://img.shields.io/badge/Tests-Passing%20(6%2F6)-brightgreen)

> **Módulo:** 2627 — Acceso a Datos (2º DAM)  
> **Unidad Temática:** UT4 — Herramientas de Mapeo Objeto-Relacional (ORM / JPA)  
> **Alumno:** Ayoub Atidi Belbaz  
> **Centro:** IES Alfonso X El Sabio  
> **Repositorio Oficial:** [UT4---Sistema-Holonet-SQLite-y-Polimorfismo-con-FKs](https://github.com/Ayoub-Atidi-Belbaz/UT4---Sistema-Holonet-SQLite-y-Polimorfismo-con-FKs)

---

## 1. Contexto y Objetivos del Proyecto

El Alto Mando de la Alianza Rebelde requiere el despliegue de puestos tácticos avanzados y terminales portátiles en el Borde Exterior. Para asegurar autonomía total frente a servidores de bases de datos pesados cliente-servidor (como PostgreSQL o MySQL), se implementa el subsistema de rastreo de flota (**Sistema HoloNet**) sobre un motor embebido y ultra-portátil: **SQLite** (`holonet.db`).

### Objetivos Técnicos Cumplidos:
1. **Normalización Relacional y Herencia JOINED (`InheritanceType.JOINED`):**
   - A diferencia de `SINGLE_TABLE`, este patrón normaliza la base de datos eliminando valores dispersos y columnas nulas en las tablas hijas.
   - Tabla raíz `naves` vinculada jerárquicamente a `cazas_ligeros` y `destructores_estelares` mediante claves foráneas y claves primarias compartidas.
2. **Entorno SQLite con Hibernate 6:**
   - Configuración del driver oficial `sqlite-jdbc` junto al paquete `hibernate-community-dialects` (`SQLiteDialect`).
3. **Controlador de Persistencia (`HoloNetControl`):**
   - **Operación 1 (Alta Polimórfica):** Inserción simultánea y coherente de instancias derivadas mediante `session.persist()`.
   - **Operación 2 (Ciclo Detached con Merge):** Modificación de estado en memoria fuera de sesión y sincronización mediante `session.merge()`.
   - **Operación 3 (Consulta Polimórfica HQL):** Filtrado sobre la subclase `CazaLigero` y mitigación del problema N+1 mediante `JOIN FETCH`.
   - **Operación 4 (Baja Transaccional):** Eliminación en cascada relacional mediante `session.remove()`.
4. **Ampliación de Rendimiento (Operación 5):**
   - Despliegue masivo y atómico por lotes desde fichero CSV (`refuerzos_borde_exterior.csv`), resolviendo referencias a `Planeta` mediante `session.getReference()` y rollback en caso de fallo.
5. **Autovalidación y Batería de Pruebas Automatizadas (JUnit 5):**
   - 6 pruebas unitarias y de integración que verifican cada requisito de forma reproducible.

---

## 2. Diagrama de Arquitectura y Modelo de Dominio

```
                       ┌──────────────────────┐
                       │       Planeta        │
                       ├──────────────────────┤
                       │ - id: int            │
                       │ - nombre: String     │
                       │ - clima: String      │
                       │ - afiliacion: String │
                       └──────────┬───────────┘
                                  │ 1
                                  │
                                  │ * (planetaOrigen)
                       ┌──────────┴───────────┐
                       │  <<abstract>> Nave   │  (Tabla: naves)
                       ├──────────────────────┤  @Inheritance(JOINED)
                       │ - id: int            │
                       │ - nombre: String     │
                       │ - modelo: String     │
                       │ - estado: String     │
                       └──────────┬───────────┘
                                  │
         ┌────────────────────────┴────────────────────────┐
         │                                                 │
┌────────┴──────────────┐               ┌──────────────────┴───────────────┐
│      CazaLigero       │               │        DestructorEstelar         │
├───────────────────────┤               ├──────────────────────────────────┤
│ (Tabla: cazas_ligeros)│               │ (Tabla: destructores_estelares)  │
│ - potenciaFuego: int  │               │ - capacidadEscudos: int          │
└───────────────────────┘               └──────────────────────────────────┘
```

---

## 3. Estructura del Proyecto

```
UT4---Sistema-Holonet-SQLite-y-Polimorfismo-con-FKs/
├── pom.xml                                      # Configuración Maven y dependencias
├── nbactions.xml                                # Perfiles de ejecución para Apache NetBeans
├── holonet.db                                   # Base de datos SQLite embebida
├── mvnw / mvnw.cmd                              # Maven Wrapper multiplataforma
├── .mvn/                                        # Configuración del Maven Wrapper
├── MEMORIA_TECNICA_HOLONET_SQLITE.md            # Memoria técnica completa en Markdown
├── docs/                                        # Documentación y entregables oficiales
│   ├── Memoria_Tecnica_UT4_Laboratorio4_HoloNet_SQLite_Ayoub_Atidi_Belbaz.html
│   └── SistemaHolonetSQLite_Ayoub_Atidi_Belbaz.zip
└── src/
    ├── main/
    │   ├── java/ut4/sqlite/
    │   │   ├── modelo/
    │   │   │   ├── Planeta.java                 # Entidad independiente
    │   │   │   ├── Nave.java                    # Raíz abstracta con @Inheritance(JOINED)
    │   │   │   ├── CazaLigero.java              # Subclase con tabla específica
    │   │   │   └── DestructorEstelar.java       # Subclase con tabla específica
    │   │   ├── controlador/
    │   │   │   └── HoloNetControl.java          # Controlador con operaciones CRUD y HQL
    │   │   ├── util/
    │   │   │   ├── HibernateUtil.java           # Gestor Singleton SessionFactory
    │   │   │   ├── CargadorFlotaCSV.java        # Parser y cargador de lotes CSV
    │   │   │   └── DatabaseInitializer.java    # Reinicio y sembrado de la BD
    │   │   └── main/
    │   │       └── MainHolonet.java             # Demostración paso a paso (1 a 7)
    │   └── resources/
    │       ├── hibernate.cfg.xml                # Configuración SQLiteDialect y conexión
    │       ├── refuerzos_borde_exterior.csv     # Dataset para carga masiva
    │       └── sql/
    │           ├── init_holonet_sqlite.sql      # DDL de creación de tablas
    │           └── reset_datos_holonet.sql      # Script de vaciado e inserción base
    └── test/
        └── java/ut4/sqlite/
            └── HoloNetControlTest.java          # Batería de 6 tests JUnit 5
```

---

## 4. Requisitos y Configuración

- **Java JDK:** Versión 21 o superior.
- **Gestor de Compilación:** Maven 3.9+ (o usar `./mvnw` incluido).
- **Entorno de Desarrollo:** Apache NetBeans, IntelliJ IDEA, Eclipse o VS Code.

### Dependencias Principales (`pom.xml`)
- `org.xerial:sqlite-jdbc:3.45.1.0`
- `org.hibernate.orm:hibernate-core:6.4.4.Final`
- `org.hibernate.orm:hibernate-community-dialects:6.4.4.Final`
- `org.slf4j:slf4j-simple:2.0.12`
- `org.junit.jupiter:junit-jupiter:5.10.2` (ámbito test)

---

## 5. Instrucciones de Ejecución

### 5.1. Ejecución con Maven Wrapper (Consola / Terminal)

#### Ejecutar la Demostración Principal (`MainHolonet`):
```bash
# En Windows:
.\mvnw.cmd compile exec:java

# En Linux / macOS:
./mvnw compile exec:java
```

#### Ejecutar la Batería de Pruebas Unitarias:
```bash
# En Windows:
.\mvnw.cmd test

# En Linux / macOS:
./mvnw test
```

#### Restablecer la Base de Datos al Estado Inicial:
```bash
.\mvnw.cmd exec:java -Dexec.mainClass="ut4.sqlite.util.DatabaseInitializer"
```

### 5.2. Ejecución desde Apache NetBeans
1. Abrir NetBeans (`Archivo -> Abrir Proyecto...`).
2. Seleccionar la carpeta del proyecto `SistemaHolonetSQLite`.
3. Pulsar con el botón derecho en el proyecto y seleccionar **Run** (o presionar `F6`).

---

## 6. Salida de la Demostración (`MainHolonet`)

Al ejecutar el programa, se despliega en consola la trazabilidad completa del ciclo ORM:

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
✔ [HoloNet] Nave registrada correctamente con ID: 1
✔ [HoloNet] Nave registrada correctamente con ID: 2

[PASO 3] Operación 2: Ciclo Detached y Sincronización con session.merge()...
✔ [HoloNet] Estado de nave sincronizado mediante merge: ID 1

[PASO 4] Operación 3: Consulta Polimórfica (Cazas con potencia >= 80)...
  -> Total de cazas recuperados: 1
     * Ala-A Rebelde RZ-1 (Dañado en combate) | Modelo: RZ-1 A-Wing | Potencia: 105 | Planeta: Yavin IV

[PASO 5] Operación 4: Eliminación de nave (ID: 2)...
✔ [HoloNet] Nave con ID 2 dada de baja satisfactoriamente.
  -> Resultado de darDeBajaNave(2): true

[PASO 6] Operación 5 (Ampliación): Carga masiva de flota desde refuerzos_borde_exterior.csv...
✔ [HoloNet] Despliegue masivo completado. Total naves incorporadas: 5
  -> Naves importadas desde CSV: 5

[PASO 7] Auditoría final del censo de la flota:
  -> Censo total de naves registradas: 6
     [1] Ala-A Rebelde RZ-1 (Dañado en combate) -> CAZA LIGERO (Potencia: 105)
     [3] Ala-B Rebelde -> CAZA LIGERO (Potencia: 110)
     [4] Crucero Mon Calamari -> DESTRUCTOR ESTELAR (Escudos: 32000)
     [5] Interceptor TIE Avanzado -> CAZA LIGERO (Potencia: 95)
     [6] Acorazado Estelar -> DESTRUCTOR ESTELAR (Escudos: 60000)
     [7] Caza Estelar N-1 -> CAZA LIGERO (Potencia: 75)

✔ Demostración completada con éxito sin errores.
================================================================================
```

---

## 7. Documentación Adjunta

- [Memoria Técnica en Markdown](MEMORIA_TECNICA_HOLONET_SQLITE.md)
- [Memoria Técnica en formato HTML](docs/Memoria_Tecnica_UT4_Laboratorio4_HoloNet_SQLite_Ayoub_Atidi_Belbaz.html)
- [Paquete ZIP de entrega oficial](docs/SistemaHolonetSQLite_Ayoub_Atidi_Belbaz.zip)
