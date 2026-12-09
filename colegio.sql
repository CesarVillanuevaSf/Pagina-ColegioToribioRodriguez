
CREATE DATABASE IF NOT EXISTS ColegioToribio CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
use ColegioToribio;

CREATE TABLE Roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50)NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE categoria (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre_categoria VARCHAR(50) NOT NULL UNIQUE
)ENGINE=InnoDB;


CREATE TABLE libro_digital (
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

CREATE TABLE usuario (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre_usuario VARCHAR(100) NOT NULL,
    correo_electronico VARCHAR(100) NOT NULL UNIQUE,
    contraseña VARCHAR(255) NOT NULL,
    estado TINYINT NOT NULL DEFAULT 1,
    rol_id INT NULL,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (rol_id) REFERENCES Roles(id)
)ENGINE=InnoDB;

CREATE TABLE consulta_libro (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT,
    libro_id INT,
    CONSTRAINT fk_consulta_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE SET NULL,
    CONSTRAINT fk_consulta_libro FOREIGN KEY (libro_id) REFERENCES libro_digital(id) ON DELETE SET NULL,
    fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
)ENGINE=InnoDB;

CREATE TABLE aula (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nivel VARCHAR(50) NOT NULL,
    grado TINYINT NOT NULL,
    seccion CHAR (1) NOT NULL,
    año_academico SMALLINT NOT NULL
)ENGINE=InnoDB;

CREATE TABLE alumno (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT,
    aula_id INT,
    CONSTRAINT fk_alumno_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE SET NULL,
    CONSTRAINT fk_alumno_aula FOREIGN KEY (aula_id) REFERENCES aula(id) ON DELETE SET NULL,
    codigo_alumno VARCHAR(20) NOT NULL UNIQUE,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL
)ENGINE=InnoDB;

CREATE TABLE ficha_alumno(
    id INT AUTO_INCREMENT PRIMARY KEY,
    alumno_id INT,
    CONSTRAINT fk_ficha_alumno FOREIGN KEY (alumno_id) REFERENCES alumno(id) ON DELETE CASCADE,
    dni CHAR(8) NOT NULL UNIQUE,
    fecha_nacimiento DATE NOT NULL,
    direccion VARCHAR(120) NOT NULL,
    nombre_apoderado VARCHAR(100) NOT NULL,
    telefono_apoderado VARCHAR(15) NOT NULL
)ENGINE=InnoDB;

CREATE TABLE administrador_biblioteca (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT,
    CONSTRAINT fk_administrador_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE SET NULL,
    nombres VARCHAR(60) NOT NULL,
    apellidos VARCHAR(60) NOT NULL,
    correo_electronico VARCHAR(100) NOT NULL UNIQUE
)ENGINE=InnoDB;

CREATE TABLE curso (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre_curso VARCHAR(100) NOT NULL UNIQUE
)ENGINE=InnoDB;

CREATE TABLE docente (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT,
    CONSTRAINT fk_docente_usuario FOREIGN KEY (usuario_id)REFERENCES usuario(id) ON DELETE SET NULL,
    nombres VARCHAR(60) NOT NULL,
    apellidos VARCHAR(60) NOT NULL,
    dni CHAR(8) NOT NULL UNIQUE,
    especialidad VARCHAR(100) NOT NULL,
    correo_electronico VARCHAR(100) NOT NULL UNIQUE
)ENGINE=InnoDB;

CREATE TABLE asignacion (
    id INT AUTO_INCREMENT PRIMARY KEY,
    docente_id INT,
    curso_id INT,
    aula_id INT,
    CONSTRAINT fk_asignacion_docente FOREIGN KEY (docente_id) REFERENCES docente(id) ON DELETE SET NULL,
    CONSTRAINT fk_asignacion_curso FOREIGN KEY (curso_id) REFERENCES curso(id) ON DELETE SET NULL,
    CONSTRAINT fk_asignacion_aula FOREIGN KEY (aula_id) REFERENCES aula(id) ON DELETE SET NULL
)ENGINE=InnoDB;

CREATE TABLE registro_asistencia (
    id INT AUTO_INCREMENT PRIMARY KEY,
    asignacion_id INT,
    CONSTRAINT fk_registro_asignacion FOREIGN KEY (asignacion_id) REFERENCES asignacion(id) ON DELETE SET NULL,
    fecha DATE NOT NULL,
    hora_registro TIME NOT NULL,
    estado_asistencia ENUM('presente', 'ausente', 'tarde') NOT NULL
)ENGINE=InnoDB;

CREATE TABLE detalle_asistencia (
    id INT AUTO_INCREMENT PRIMARY KEY,
    registro_id INT,
    alumno_id INT,
    CONSTRAINT fk_detalle_registro FOREIGN KEY (registro_id) REFERENCES registro_asistencia(id) ON DELETE CASCADE,
    CONSTRAINT fk_detalle_alumno FOREIGN KEY (alumno_id) REFERENCES alumno(id) ON DELETE CASCADE,
    estado_asistencia ENUM('presente', 'ausente', 'tarde') NOT NULL,
    observaciones VARCHAR(200) NOT NULL
)ENGINE=InnoDB;

