# Katalog produktów

Panel redaktora: drzewo kategorii z dziedziczonymi atrybutami, produkty DRAFT/ACTIVE, lista z filtrami (skala ~200k), formularz zależny od kategorii, async bulk na słowniki.

## Start

```bash
docker compose up --build
```

UI: http://localhost:8081/products  
API: http://localhost:8080  
DB: localhost:5432 (user/hasło/db: `catalog`)

```bash
# demo ~120
CATALOG_SEED_MODE=demo docker compose --profile seed run --rm seed

# full ~200k
docker compose --profile seed run --rm seed
```

```bash
cd backend && ./gradlew test
cd frontend && npm ci && npm test
bash scripts/verify.sh
```

## Stack

Java 21 + Spring Boot 3 + JDBC + Flyway, Postgres 16, React/TS (Vite, MUI, Query). Compose: db, api, web; seed na osobnym profilu (ten sam obraz co api).

## Decyzje

Zmiana kategorii: zostawiam atrybuty o tym samym code+typie (dla słownika też ten sam dictionary). Reszta znika. Jak ACTIVE ma luki po zmianie, API zwraca 422 (`ACTIVE_INCOMPLETE`), nie przerzucam cicho na DRAFT.

Edycja równoległa: kolumna `version`. Konflikt = 409 z aktualnym produktem; w UI Reload albo Overwrite.

Bulk: job async, lista produktów zamrożona przy starcie (`productIds` albo `filterSnapshot`). Tylko DICTIONARY. Worker idzie przez ten sam zapis atrybutu co formularz, więc completeness też działa.

Lista: filtr kategorii po path (z podkategoriami), completeness i path label denormowane na `product`. Stan filtrów w URL.

Completeness: jedna klasa na create/update, bulk i seed. Niekompletny ACTIVE = reject.

## Czego nie ma

Brak auth, Kafki i admina kategorii (seed). Bulk bez TEXT/NUMBER/BOOLEAN i bez clear. Status joba przez poll, nie SSE. Jedna replika API. Na liście filtr słownikowy pokazuje atrybuty z wybranej kategorii (albo roota przy „All”).

## AI

AI pomagało w projektowaniu, implementacji i testach. Wszystko pod moim nadzorem i w zakresie zadania.
