-- Empty for items added before generation existed. Those rows point at original photos.
ALTER TABLE clothing_item ADD COLUMN category text
    CHECK (category IN ('TOP', 'BOTTOM', 'DRESS', 'OUTERWEAR', 'SHOES', 'ACCESSORY'));
