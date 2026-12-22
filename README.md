# Wardrobe Quest

An AI wardrobe stylist built as a 2D dress-up game. Upload your clothes, let AI clean and tag them,
and approve the outfits a stylist suggests for your plans and the weather.

## Stack

Java 25, Spring Boot 4, Spring AI, PostgreSQL with pgvector, S3-compatible object storage,
TypeScript, React, PixiJS, Docker.

## Status

Phase 0: preparation.

## Run locally

Needs Docker, Java 25, Maven and Node 22.12 or newer.

```sh
./dev.sh
```

- Web: http://localhost:5173
- Backend health: http://localhost:8080/actuator/health
- PostgreSQL: `localhost:5432`
- S3-compatible storage: `localhost:8333`

`docker compose down` stops the services and keeps the data.
