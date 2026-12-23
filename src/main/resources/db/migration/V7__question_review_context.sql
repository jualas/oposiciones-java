-- Contexto para revisar una pregunta y para saber de qué examen procede.
-- Una pregunta descartada sigue pendiente: así queda fuera de práctica sin otra regla.
ALTER TABLE questions
    ADD COLUMN exam_label VARCHAR(120),
    ADD COLUMN source_quote TEXT,
    ADD COLUMN explanation TEXT,
    ADD COLUMN source_url VARCHAR(500),
    ADD COLUMN review_note VARCHAR(200),
    ADD COLUMN discarded BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT ck_questions_discarded_is_pending
        CHECK (NOT discarded OR pending_review IS TRUE);
