-- ============================================================================
-- SCRIPT DE INICIALIZACIÓN DE BASE DE DATOS (SQLITE - ESTRATEGIA JOINED)
-- ============================================================================

PRAGMA foreign_keys = ON;

-- 1. Tabla de Planetas
CREATE TABLE IF NOT EXISTS planetas (
    planeta_id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL UNIQUE,
    clima TEXT,
    afiliacion TEXT DEFAULT 'Neutral'
);

-- 2. Tabla Raíz de Jerarquía de Naves
CREATE TABLE IF NOT EXISTS naves (
    nave_id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL,
    modelo TEXT NOT NULL,
    estado_sistema TEXT NOT NULL,
    planeta_origen_id INTEGER,
    FOREIGN KEY (planeta_origen_id) REFERENCES planetas(planeta_id) ON DELETE SET NULL
);

-- 3. Tabla Hija: Cazas Ligeros (Estrategia JOINED)
CREATE TABLE IF NOT EXISTS cazas_ligeros (
    caza_id INTEGER PRIMARY KEY,
    potencia_fuego INTEGER NOT NULL,
    FOREIGN KEY (caza_id) REFERENCES naves(nave_id) ON DELETE CASCADE
);

-- 4. Tabla Hija: Destructores Estelares (Estrategia JOINED)
CREATE TABLE IF NOT EXISTS destructores_estelares (
    destructor_id INTEGER PRIMARY KEY,
    capacidad_escudos INTEGER NOT NULL,
    FOREIGN KEY (destructor_id) REFERENCES naves(nave_id) ON DELETE CASCADE
);

-- Inserción de planetas de referencia iniciales
INSERT OR IGNORE INTO planetas (planeta_id, nombre, clima, afiliacion) VALUES
(1, 'Coruscant', 'Templado', 'Imperio'),
(2, 'Yavin IV', 'Jungla', 'Alianza Rebelde'),
(3, 'Tatooine', 'Árido', 'Neutral');
