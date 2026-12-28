-- All empty until the user types a city.
ALTER TABLE app_user
    ADD COLUMN city         text,
    ADD COLUMN city_country text,
    ADD COLUMN latitude     double precision,
    ADD COLUMN longitude    double precision;
