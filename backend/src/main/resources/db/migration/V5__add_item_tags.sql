CREATE EXTENSION IF NOT EXISTS vector;

-- All empty until an item is tagged. The embedding is of the description.
ALTER TABLE clothing_item
    ADD COLUMN type            text,
    ADD COLUMN colors          text[],
    ADD COLUMN material        text,
    ADD COLUMN pattern         text,
    ADD COLUMN seasons         text[]
        CHECK (seasons <@ ARRAY['SPRING', 'SUMMER', 'AUTUMN', 'WINTER']),
    ADD COLUMN weather         text[]
        CHECK (weather <@ ARRAY['HOT', 'WARM', 'MILD', 'COLD', 'RAIN', 'SNOW']),
    ADD COLUMN style           text,
    ADD COLUMN formality       text
        CHECK (formality IN ('LOUNGE', 'CASUAL', 'SMART_CASUAL', 'BUSINESS', 'FORMAL')),
    ADD COLUMN description     text,
    ADD COLUMN embedding       vector(1536),
    ADD COLUMN embedding_model text;
