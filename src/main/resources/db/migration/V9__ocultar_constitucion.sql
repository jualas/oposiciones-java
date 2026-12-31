-- La Constitución es un tema de cada oposición, no una oposición.
-- Solo se oculta si ningún grupo la usa: la demo y los grupos existentes siguen igual. No se borra nada.
UPDATE exam_tracks
SET is_published = false
WHERE slug = 'constitucion-tronco-comun'
  AND NOT EXISTS (SELECT 1 FROM groups WHERE groups.track_id = exam_tracks.id);
