CREATE TABLE publicacion_escolar (
    id INT AUTO_INCREMENT PRIMARY KEY,
    titulo VARCHAR(150) NOT NULL,
    contenido TEXT NOT NULL,
    tipo VARCHAR(12) NOT NULL,
    publicada_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_publicacion_tipo_fecha (tipo, publicada_en, id)
) ENGINE=InnoDB;

CREATE TABLE imagen_publicacion (
    id INT AUTO_INCREMENT PRIMARY KEY,
    publicacion_id INT NOT NULL,
    datos MEDIUMBLOB NOT NULL,
    CONSTRAINT fk_imagen_publicacion FOREIGN KEY (publicacion_id) REFERENCES publicacion_escolar(id) ON DELETE CASCADE
) ENGINE=InnoDB;
