ALTER TABLE actor_image_upload_grant
    ADD COLUMN absolute_expires_at TIMESTAMP WITH TIME ZONE;

UPDATE actor_image_upload_grant
SET absolute_expires_at = expires_at + INTERVAL '23 hours 30 minutes';

ALTER TABLE actor_image_upload_grant
    ALTER COLUMN absolute_expires_at SET NOT NULL;