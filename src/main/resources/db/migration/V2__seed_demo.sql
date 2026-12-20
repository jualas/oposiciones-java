-- Usuarios y preguntas de demostración FICTICIOS (@example.com).
-- Contraseñas (solo local): DemoFormador2024! / DemoOpositor2024! / DemoAdmin2024!

INSERT INTO users (email, hashed_password, role, full_name, is_active, created_at)
VALUES
    (
        'formador@example.com',
        '$2b$12$BZX8bXG4DaUo1UxAhlESA.ImluOaoE2Es3vYATr9tVsuFc6Z0sf6W',
        'formador',
        'Formador demo',
        true,
        NOW()
    ),
    (
        'opositor@example.com',
        '$2b$12$uN0LvKNHuvrGtlcPCAHR6eGPMhiAyr1JhcRk4mwHSB.lyG4Q6DEni',
        'opositor',
        'Opositor demo',
        true,
        NOW()
    ),
    (
        'admin@example.com',
        '$2b$12$A3Dg/lpW/8Q6oheLLCabIOo0WDzx/AepKkBtZgP8.ofUTpiBGcG7S',
        'administrador',
        'Administrador demo',
        true,
        NOW()
    );

INSERT INTO groups (name, description, syllabus_label, track_id, owner_id, created_at)
SELECT
    'Grupo demo Constitución',
    'Grupo de demostración (datos ficticios)',
    'Constitución — tronco común',
    t.id,
    u.id,
    NOW()
FROM exam_tracks t
CROSS JOIN users u
WHERE t.slug = 'constitucion-tronco-comun'
  AND u.email = 'formador@example.com';

INSERT INTO memberships (user_id, group_id, joined_at)
SELECT o.id, g.id, NOW()
FROM users o
CROSS JOIN groups g
WHERE o.email = 'opositor@example.com'
  AND g.name = 'Grupo demo Constitución';

INSERT INTO trainer_track_entitlements (trainer_id, track_id, granted_at, granted_by_id)
SELECT u.id, t.id, NOW(), a.id
FROM users u
CROSS JOIN exam_tracks t
CROSS JOIN users a
WHERE u.email = 'formador@example.com'
  AND t.slug = 'constitucion-tronco-comun'
  AND a.email = 'admin@example.com';

INSERT INTO questions (text, options, correct_index, article_ref, source, pending_review, group_id, track_id, created_at)
SELECT q.text, q.options::jsonb, q.correct_index, q.article_ref, 'seed'::questionsource, false, NULL, t.id, NOW()
FROM exam_tracks t
CROSS JOIN (VALUES
    (
        '¿En qué título de la Constitución se regulan los derechos y deberes fundamentales?',
        '["Título I","Título II","Título Preliminar","Título IV"]',
        0,
        'Título I'
    ),
    (
        'La forma política del Estado español es:',
        '["República federal parlamentaria","Monarquía parlamentaria","República presidencial","Confederación"]',
        1,
        'Art. 1'
    ),
    (
        'La soberanía nacional reside en:',
        '["El Rey","El Gobierno","El pueblo español","Las Cortes Generales"]',
        2,
        'Art. 1.2'
    ),
    (
        '¿Cuál es la lengua oficial del Estado?',
        '["Catalán","Euskera","Castellano","Gallego"]',
        2,
        'Art. 3'
    )
) AS q(text, options, correct_index, article_ref)
WHERE t.slug = 'constitucion-tronco-comun';

INSERT INTO syllabi (group_id, title, track_id, created_at)
SELECT g.id, 'Temario demo', t.id, NOW()
FROM groups g
CROSS JOIN exam_tracks t
WHERE g.name = 'Grupo demo Constitución'
  AND t.slug = 'constitucion-tronco-comun';

INSERT INTO syllabus_items (syllabus_id, title, body, sort_order)
SELECT s.id, 'Título Preliminar', 'Artículos 1 a 9.', 0
FROM syllabi s
WHERE s.title = 'Temario demo';
