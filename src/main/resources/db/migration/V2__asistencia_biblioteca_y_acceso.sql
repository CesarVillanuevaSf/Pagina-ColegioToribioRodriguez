-- NULL identifica las cabeceras históricas. Sus estados anteriores se conservan.
ALTER TABLE registro_asistencia
    MODIFY estado_asistencia ENUM('presente','ausente','tarde') NULL,
    ADD COLUMN individual BOOLEAN NULL,
    ADD CONSTRAINT uq_asistencia_jornada UNIQUE (asignacion_id, fecha, individual);

ALTER TABLE detalle_asistencia
    MODIFY estado_asistencia ENUM('presente','ausente','tarde','justificado') NOT NULL;

-- Las referencias históricas se conservan hasta que se vincule un PDF por la interfaz.
ALTER TABLE libro_digital
    ADD COLUMN archivo_gestionado VARCHAR(64) NULL,
    ADD INDEX idx_libro_estado_categoria (estado, categoria_id);

ALTER TABLE consulta_libro ADD INDEX idx_consulta_fecha (fecha_hora, libro_id);

CREATE TABLE IF NOT EXISTS bloqueo_catalogo (id INT PRIMARY KEY) ENGINE=InnoDB;
INSERT IGNORE INTO bloqueo_catalogo(id) VALUES (1);

CREATE TABLE IF NOT EXISTS acceso_intentos (
    usuario_id INT NOT NULL PRIMARY KEY,
    fallos INT NOT NULL,
    vence DATETIME NOT NULL,
    CONSTRAINT fk_intentos_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS auditoria_escolar (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor VARCHAR(100) NOT NULL,
    accion VARCHAR(50) NOT NULL,
    referencia INT NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

ALTER TABLE usuario ADD COLUMN sesion_version INT NOT NULL DEFAULT 0;

INSERT IGNORE INTO categoria(nombre_categoria) VALUES ('General');
