-- Outfits the user approved. Deleting an item takes it out of them.
CREATE TABLE outfit (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id   uuid        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE outfit_item (
    outfit_id uuid NOT NULL REFERENCES outfit (id) ON DELETE CASCADE,
    item_id   uuid NOT NULL REFERENCES clothing_item (id) ON DELETE CASCADE,
    PRIMARY KEY (outfit_id, item_id)
);

CREATE INDEX outfit_owner_idx ON outfit (owner_id);
CREATE INDEX outfit_item_item_idx ON outfit_item (item_id);
