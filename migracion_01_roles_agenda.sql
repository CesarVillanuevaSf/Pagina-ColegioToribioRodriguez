-- CAMBIO 01 - EJECUTAR UNA SOLA VEZ O REPETIR DE FORMA SEGURA.
-- No borra tablas ni datos. Respaldar la BD antes de aplicar a una base real.
-- Compatibilidad: MySQL 8+ y MySQL 9+.
USE ColegioToribio;

CREATE TABLE IF NOT EXISTS Roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- Agrega rol_id SOLO si la columna todavía no existe.
SET @columna_existe = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'rol_id'
);
SET @sentencia = IF(@columna_existe = 0,
    'ALTER TABLE usuario ADD COLUMN rol_id INT NULL',
    'SELECT ''La columna usuario.rol_id ya existe'' AS informacion');
PREPARE migracion_columna FROM @sentencia;
EXECUTE migracion_columna;
DEALLOCATE PREPARE migracion_columna;

-- Si todavía no existe una FK para usuario.rol_id, la crea.
SET @fk_existe = (
    SELECT COUNT(*) FROM information_schema.KEY_COLUMN_USAGE
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
      AND COLUMN_NAME = 'rol_id' AND REFERENCED_TABLE_NAME IS NOT NULL
);
SET @sentencia = IF(@fk_existe = 0,
    'ALTER TABLE usuario ADD CONSTRAINT fk_usuario_rol FOREIGN KEY (rol_id) REFERENCES Roles(id)',
    'SELECT ''La relación de usuario.rol_id ya existe'' AS informacion');
PREPARE migracion_fk FROM @sentencia;
EXECUTE migracion_fk;
DEALLOCATE PREPARE migracion_fk;

-- Inserta roles que no existan. No cambia automáticamente el rol de ningún usuario.
INSERT IGNORE INTO Roles (nombre) VALUES
    ('ADMIN'), ('DOCENTE'), ('ALUMNO'), ('BIBLIOTECA'), ('DIRECTOR'), ('USUARIO');

CREATE TABLE IF NOT EXISTS actividad_escolar (
    id INT AUTO_INCREMENT PRIMARY KEY,
    titulo VARCHAR(120) NOT NULL,
    inicio DATETIME NOT NULL,
    fin DATETIME NOT NULL,
    estado VARCHAR(12) NOT NULL DEFAULT 'PROGRAMADA',
    INDEX idx_actividad_estado_fin (estado, fin)
) ENGINE=InnoDB;

-- Verificaciones: deben mostrar rol_id, roles y la tabla de agenda.
SHOW COLUMNS FROM usuario LIKE 'rol_id';
SELECT id, nombre FROM Roles ORDER BY nombre;
SHOW TABLES LIKE 'actividad_escolar';
SELECT u.id, u.correo_electronico, r.nombre AS rol_actual
FROM usuario u LEFT JOIN Roles r ON r.id = u.rol_id;

-- Para asignar UN rol a una cuenta, revisa el correo y ejecuta manualmente:
-- UPDATE usuario SET rol_id = (SELECT id FROM Roles WHERE nombre = 'ADMIN')
-- WHERE correo_electronico = 'correo-confirmado@ejemplo.local';
