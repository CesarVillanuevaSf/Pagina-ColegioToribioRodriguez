USE ColegioToribio;

CREATE TABLE IF NOT EXISTS actividad_escolar (
    id INT AUTO_INCREMENT PRIMARY KEY,
    titulo VARCHAR(120) NOT NULL,
    inicio DATETIME NOT NULL,
    fin DATETIME NOT NULL,
    estado VARCHAR(12) NOT NULL DEFAULT 'PROGRAMADA',
    INDEX idx_actividad_estado_fin (estado, fin)
) ENGINE=InnoDB;
