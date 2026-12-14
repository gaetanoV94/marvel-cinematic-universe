-- Rimozione delle colonne IDENTITY, se presenti
ALTER TABLE mcu_phase ALTER COLUMN phase_id DROP IDENTITY IF EXISTS;
ALTER TABLE actor ALTER COLUMN id DROP IDENTITY IF EXISTS;
ALTER TABLE cast_mcu ALTER COLUMN cast_id DROP IDENTITY IF EXISTS;


-- Creazione delle sequenze esplicite
CREATE SEQUENCE IF NOT EXISTS mcu_phase_phase_id_seq
    START WITH 1 INCREMENT BY 1;

CREATE SEQUENCE IF NOT EXISTS actor_id_seq
    START WITH 1 INCREMENT BY 1;

CREATE SEQUENCE IF NOT EXISTS cast_mcu_cast_id_seq
    START WITH 1 INCREMENT BY 1;


-- Allineamento delle sequenze agli ID già presenti
SELECT setval(
    'mcu_phase_phase_id_seq',
    COALESCE(MAX(phase_id), 1),
    MAX(phase_id) IS NOT NULL
)
FROM mcu_phase;

SELECT setval(
    'actor_id_seq',
    COALESCE(MAX(id), 1),
    MAX(id) IS NOT NULL
)
FROM actor;

SELECT setval(
    'cast_mcu_cast_id_seq',
    COALESCE(MAX(cast_id), 1),
    MAX(cast_id) IS NOT NULL
)
FROM cast_mcu;


-- Impostazione dei valori predefiniti
ALTER TABLE mcu_phase
    ALTER COLUMN phase_id SET DEFAULT nextval('mcu_phase_phase_id_seq');

ALTER TABLE actor
    ALTER COLUMN id SET DEFAULT nextval('actor_id_seq');

ALTER TABLE cast_mcu
    ALTER COLUMN cast_id SET DEFAULT nextval('cast_mcu_cast_id_seq');


-- Associazione delle sequenze alle rispettive colonne
ALTER SEQUENCE mcu_phase_phase_id_seq
    OWNED BY mcu_phase.phase_id;

ALTER SEQUENCE actor_id_seq
    OWNED BY actor.id;

ALTER SEQUENCE cast_mcu_cast_id_seq
    OWNED BY cast_mcu.cast_id;
