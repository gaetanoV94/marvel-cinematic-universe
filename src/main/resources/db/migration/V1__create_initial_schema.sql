-- Sequenze per gli identificativi
CREATE SEQUENCE mcu_product_seq
    START WITH 1
    INCREMENT BY 1;

CREATE SEQUENCE mcu_phase_phase_id_seq
    START WITH 1
    INCREMENT BY 1;

CREATE SEQUENCE actor_id_seq
    START WITH 1
    INCREMENT BY 1;

CREATE SEQUENCE cast_mcu_cast_id_seq
    START WITH 1
    INCREMENT BY 1;

-- Fasi MCU
CREATE TABLE mcu_phase (
                           phase_id BIGINT DEFAULT nextval('mcu_phase_phase_id_seq') PRIMARY KEY,
                           name VARCHAR(255) NOT NULL UNIQUE
);

ALTER SEQUENCE mcu_phase_phase_id_seq
    OWNED BY mcu_phase.phase_id;

-- Tabella padre dell'ereditarietà JOINED
CREATE TABLE mcu_product (
                             product_id BIGINT PRIMARY KEY,
                             title VARCHAR(255),
                             release_year INTEGER,
                             director VARCHAR(255),
                             platform VARCHAR(255),
                             budget BIGINT,
                             phase_id BIGINT,
                             metacritic_mark DOUBLE PRECISION,

                             CONSTRAINT fk_product_phase
                                 FOREIGN KEY (phase_id)
                                     REFERENCES mcu_phase(phase_id)
);

-- Tabella dei film
CREATE TABLE movie (
                       product_id BIGINT PRIMARY KEY,
                       running_time INTEGER,
                       gross BIGINT,
                       poster_key VARCHAR(255),

                       CONSTRAINT fk_movie_product
                           FOREIGN KEY (product_id)
                               REFERENCES mcu_product(product_id)
);

-- Tabella delle serie TV
CREATE TABLE tv_show (
                         product_id BIGINT PRIMARY KEY,
                         number_of_seasons INTEGER,
                         number_of_episodes INTEGER,

                         CONSTRAINT fk_tv_show_product
                             FOREIGN KEY (product_id)
                                 REFERENCES mcu_product(product_id)
);

-- Attori
CREATE TABLE actor (
                       id BIGINT DEFAULT nextval('actor_id_seq') PRIMARY KEY,
                       name VARCHAR(255),
                       surname VARCHAR(255)
);

ALTER SEQUENCE actor_id_seq
    OWNED BY actor.id;

-- Cast associato a film e serie TV
CREATE TABLE cast_mcu (
                          cast_id BIGINT DEFAULT nextval('cast_mcu_cast_id_seq') PRIMARY KEY,
                          actor_id BIGINT,
                          "character" VARCHAR(255),
                          product_id BIGINT,

                          CONSTRAINT fk_cast_actor
                              FOREIGN KEY (actor_id)
                                  REFERENCES actor(id),

                          CONSTRAINT fk_cast_product
                              FOREIGN KEY (product_id)
                                  REFERENCES mcu_product(product_id)
);

ALTER SEQUENCE cast_mcu_cast_id_seq
    OWNED BY cast_mcu.cast_id;
