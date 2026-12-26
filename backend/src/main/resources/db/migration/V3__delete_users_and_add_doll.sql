-- One-time reset: every account starts again at quest 0. Clothing items are removed by the cascade.
DELETE FROM app_user;

-- Empty until the user finishes quest 0.
ALTER TABLE app_user ADD COLUMN doll text
    CHECK (doll IN ('BLONDE_WAVES', 'RED_WAVES', 'BLACK_STRAIGHT', 'DARK_BRAID', 'BRAIDS'));
