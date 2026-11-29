-- Datos semilla iniciales (local y Docker de desarrollo).
-- No hardcodea IDs para no desincronizar las secuencias IDENTITY en PostgreSQL.

-- Tags del catalogo (5 activos + 1 dado de baja logica para pruebas)
INSERT INTO tags (name, deleted_at, created_at, updated_at) VALUES
    ('fotografia', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('documento', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('audio', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('derechos-humanos', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('prensa', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('clasificacion-antigua', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Piezas fisicas (incluye una sin descripcion y una sin digitalizaciones todavia)
INSERT INTO pieces (name, description, piece_date, created_at, updated_at) VALUES
    (
        'Marcha por el retorno a la democracia',
        'Registro fotografico y sonoro de la movilizacion en Plaza de Mayo.',
        DATE '1983-12-10',
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        'Carta abierta de familiares',
        'Documento mecanografiado publicado en prensa grafica.',
        DATE '1978-06-15',
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        'Entrevista de historia oral - Testimonio 042',
        'Grabacion de audio en cinta magnetica sobre hechos de 1976.',
        DATE '1985-04-22',
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        'Recorte de diario sin clasificar',
        NULL,
        DATE '1976-03-24',
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    );

-- Digitalizaciones asociadas a las piezas
INSERT INTO digitizations (piece_id, url, description, created_at, updated_at)
SELECT id,
       'https://archivo.memoriaabierta.example/media/1983-marcha-foto-01.jpg',
       'Fotografia panoramica de la columna principal',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM pieces
WHERE name = 'Marcha por el retorno a la democracia';

INSERT INTO digitizations (piece_id, url, description, created_at, updated_at)
SELECT id,
       'https://archivo.memoriaabierta.example/media/1983-marcha-audio-01.mp3',
       'Audio ambiente y discursos en la plaza',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM pieces
WHERE name = 'Marcha por el retorno a la democracia';

INSERT INTO digitizations (piece_id, url, description, created_at, updated_at)
SELECT id,
       'https://archivo.memoriaabierta.example/media/1978-carta-frente.pdf',
       'Escaneo de pagina 1 (frente)',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM pieces
WHERE name = 'Carta abierta de familiares';

INSERT INTO digitizations (piece_id, url, description, created_at, updated_at)
SELECT id,
       'https://archivo.memoriaabierta.example/media/1978-carta-dorso.pdf',
       'Escaneo de pagina 2 (dorso y firmas)',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM pieces
WHERE name = 'Carta abierta de familiares';

INSERT INTO digitizations (piece_id, url, description, created_at, updated_at)
SELECT id,
       'https://archivo.memoriaabierta.example/media/1985-testimonio-042.mp3',
       'Audio completo digitalizado de la cinta original',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM pieces
WHERE name = 'Entrevista de historia oral - Testimonio 042';

-- Catalogacion (tags en digitalizaciones; incluye tags repartidos en 2 digitalizaciones y 1 tag inactivo)
INSERT INTO digitization_tags (digitization_id, tag_id)
SELECT d.id, t.id
FROM digitizations d
JOIN tags t ON t.name IN ('fotografia', 'derechos-humanos')
WHERE d.url = 'https://archivo.memoriaabierta.example/media/1983-marcha-foto-01.jpg';

INSERT INTO digitization_tags (digitization_id, tag_id)
SELECT d.id, t.id
FROM digitizations d
JOIN tags t ON t.name IN ('audio', 'derechos-humanos')
WHERE d.url = 'https://archivo.memoriaabierta.example/media/1983-marcha-audio-01.mp3';

INSERT INTO digitization_tags (digitization_id, tag_id)
SELECT d.id, t.id
FROM digitizations d
JOIN tags t ON t.name IN ('documento', 'prensa', 'derechos-humanos')
WHERE d.url = 'https://archivo.memoriaabierta.example/media/1978-carta-frente.pdf';

INSERT INTO digitization_tags (digitization_id, tag_id)
SELECT d.id, t.id
FROM digitizations d
JOIN tags t ON t.name IN ('documento', 'clasificacion-antigua')
WHERE d.url = 'https://archivo.memoriaabierta.example/media/1978-carta-dorso.pdf';

INSERT INTO digitization_tags (digitization_id, tag_id)
SELECT d.id, t.id
FROM digitizations d
JOIN tags t ON t.name IN ('audio', 'derechos-humanos')
WHERE d.url = 'https://archivo.memoriaabierta.example/media/1985-testimonio-042.mp3';
