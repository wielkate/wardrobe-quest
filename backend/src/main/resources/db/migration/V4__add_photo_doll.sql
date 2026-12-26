ALTER TABLE app_user DROP CONSTRAINT app_user_doll_check;
ALTER TABLE app_user ADD CONSTRAINT app_user_doll_check
    CHECK (doll IN ('BLONDE_WAVES', 'RED_WAVES', 'BLACK_STRAIGHT', 'DARK_BRAID', 'BRAIDS', 'PHOTO'));

ALTER TABLE app_user
    ADD COLUMN photo_doll_key   text,
    ADD COLUMN photo_consent_at timestamptz,
    ADD COLUMN photo_attempts   integer NOT NULL DEFAULT 0;
