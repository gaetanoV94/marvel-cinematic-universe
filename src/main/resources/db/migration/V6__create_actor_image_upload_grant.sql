CREATE TABLE actor_image_upload_grant (
    actor_id BIGINT PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_actor_image_upload_grant_actor
      FOREIGN KEY (actor_id)
      REFERENCES actor(id)
      ON DELETE CASCADE
);