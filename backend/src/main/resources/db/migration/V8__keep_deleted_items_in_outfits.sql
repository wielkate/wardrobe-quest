-- A deleted item leaves an empty place in its outfits, so they can be shown as unavailable.
ALTER TABLE outfit_item DROP CONSTRAINT outfit_item_pkey;
ALTER TABLE outfit_item ALTER COLUMN item_id DROP NOT NULL;
ALTER TABLE outfit_item ADD CONSTRAINT outfit_item_unique UNIQUE (outfit_id, item_id);
ALTER TABLE outfit_item DROP CONSTRAINT outfit_item_item_id_fkey;
ALTER TABLE outfit_item ADD CONSTRAINT outfit_item_item_id_fkey
    FOREIGN KEY (item_id) REFERENCES clothing_item (id) ON DELETE SET NULL;
