-- Compatibilidad con el esquema Alembic y con bases creadas por V1.
-- ADD VALUE no se usa en esta misma migración.
ALTER TYPE questionsource ADD VALUE IF NOT EXISTS 'generated';
ALTER TYPE questionsource ADD VALUE IF NOT EXISTS 'dify_generated';
ALTER TYPE questionsource ADD VALUE IF NOT EXISTS 'official';
