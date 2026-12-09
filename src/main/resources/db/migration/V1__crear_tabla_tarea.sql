-- V1: tabla principal de la aplicación
CREATE TABLE tarea (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    titulo          VARCHAR(120)  NOT NULL,
    descripcion     VARCHAR(1000),
    modulo          VARCHAR(10)   NOT NULL,
    fecha_entrega   DATE          NOT NULL,
    estado          VARCHAR(20)   NOT NULL DEFAULT 'PENDIENTE',
    nota            NUMERIC(4, 2),
    creada_en       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    actualizada_en  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT ck_tarea_estado CHECK (estado IN ('PENDIENTE', 'EN_CURSO', 'ENTREGADA')),
    CONSTRAINT ck_tarea_nota CHECK (nota IS NULL OR (nota >= 0 AND nota <= 10))
);

CREATE INDEX ix_tarea_estado ON tarea (estado);
CREATE INDEX ix_tarea_fecha_entrega ON tarea (fecha_entrega);
