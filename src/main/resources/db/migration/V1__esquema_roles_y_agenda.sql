CREATE TABLE IF NOT EXISTS Roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50)NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS categoria (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre_categoria VARCHAR(50) NOT NULL UNIQUE
)ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS libro_digital (
    id INT AUTO_INCREMENT PRIMARY KEY,
    categoria_id INT,
    CONSTRAINT fk_lib_categoria FOREIGN KEY (categoria_id) REFERENCES categoria(id) ON DELETE SET NULL,
    titulo VARCHAR(150)NOT NULL,
    autor VARCHAR(100)NOT NULL,
    editorial VARCHAR(100) NOT NULL,
    año_publicacion SMALLINT NOT NULL,
    ruta_archivo VARCHAR(255) NOT NULL,
    estado VARCHAR(10) NOT NULL DEFAULT 'activo',
    fecha_resgistro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS usuario (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre_usuario VARCHAR(100) NOT NULL,
    correo_electronico VARCHAR(100) NOT NULL UNIQUE,
    contraseña VARCHAR(255) NOT NULL,
    estado TINYINT NOT NULL DEFAULT 1,
    rol_id INT NULL,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (rol_id) REFERENCES Roles(id)
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS consulta_libro (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT,
    libro_id INT,
    CONSTRAINT fk_consulta_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE SET NULL,
    CONSTRAINT fk_consulta_libro FOREIGN KEY (libro_id) REFERENCES libro_digital(id) ON DELETE SET NULL,
    fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS aula (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nivel VARCHAR(50) NOT NULL,
    grado TINYINT NOT NULL,
    seccion CHAR (1) NOT NULL,
    año_academico SMALLINT NOT NULL
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS alumno (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT,
    aula_id INT,
    CONSTRAINT fk_alumno_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE SET NULL,
    CONSTRAINT fk_alumno_aula FOREIGN KEY (aula_id) REFERENCES aula(id) ON DELETE SET NULL,
    codigo_alumno VARCHAR(20) NOT NULL UNIQUE,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ficha_alumno(
    id INT AUTO_INCREMENT PRIMARY KEY,
    alumno_id INT,
    CONSTRAINT fk_ficha_alumno FOREIGN KEY (alumno_id) REFERENCES alumno(id) ON DELETE CASCADE,
    dni CHAR(8) NOT NULL UNIQUE,
    fecha_nacimiento DATE NOT NULL,
    direccion VARCHAR(120) NOT NULL,
    nombre_apoderado VARCHAR(100) NOT NULL,
    telefono_apoderado VARCHAR(15) NOT NULL
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS administrador_biblioteca (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT,
    CONSTRAINT fk_administrador_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE SET NULL,
    nombres VARCHAR(60) NOT NULL,
    apellidos VARCHAR(60) NOT NULL,
    correo_electronico VARCHAR(100) NOT NULL UNIQUE
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS curso (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre_curso VARCHAR(100) NOT NULL UNIQUE
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS docente (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT,
    CONSTRAINT fk_docente_usuario FOREIGN KEY (usuario_id)REFERENCES usuario(id) ON DELETE SET NULL,
    nombres VARCHAR(60) NOT NULL,
    apellidos VARCHAR(60) NOT NULL,
    dni CHAR(8) NOT NULL UNIQUE,
    especialidad VARCHAR(100) NOT NULL,
    correo_electronico VARCHAR(100) NOT NULL UNIQUE
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS asignacion (
    id INT AUTO_INCREMENT PRIMARY KEY,
    docente_id INT,
    curso_id INT,
    aula_id INT,
    CONSTRAINT fk_asignacion_docente FOREIGN KEY (docente_id) REFERENCES docente(id) ON DELETE SET NULL,
    CONSTRAINT fk_asignacion_curso FOREIGN KEY (curso_id) REFERENCES curso(id) ON DELETE SET NULL,
    CONSTRAINT fk_asignacion_aula FOREIGN KEY (aula_id) REFERENCES aula(id) ON DELETE SET NULL
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS registro_asistencia (
    id INT AUTO_INCREMENT PRIMARY KEY,
    asignacion_id INT,
    CONSTRAINT fk_registro_asignacion FOREIGN KEY (asignacion_id) REFERENCES asignacion(id) ON DELETE SET NULL,
    fecha DATE NOT NULL,
    hora_registro TIME NOT NULL,
    estado_asistencia ENUM('presente', 'ausente', 'tarde') NOT NULL
)ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS detalle_asistencia (
    id INT AUTO_INCREMENT PRIMARY KEY,
    registro_id INT,
    alumno_id INT,
    CONSTRAINT fk_detalle_registro FOREIGN KEY (registro_id) REFERENCES registro_asistencia(id) ON DELETE CASCADE,
    CONSTRAINT fk_detalle_alumno FOREIGN KEY (alumno_id) REFERENCES alumno(id) ON DELETE CASCADE,
    estado_asistencia ENUM('presente', 'ausente', 'tarde') NOT NULL,
    observaciones VARCHAR(200) NOT NULL
)ENGINE=InnoDB;

-- CAMBIO 01 - EJECUTAR UNA SOLA VEZ O REPETIR DE FORMA SEGURA.
-- No borra tablas ni datos. Respaldar la BD antes de aplicar a una base real.
-- Compatibilidad: MySQL 8+ y MySQL 9+.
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
