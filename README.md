# tenant-service

Registro dei **tenant** (negozi) della piattaforma ecommerce bj: chi sono i negozi, con quali domini
si raggiungono e se sono attivi. E' la base del multitenant: gli altri microservizi chiedono qui
"questa richiesta, per quale negozio e'?".

| | |
|---|---|
| Porta | `8084` (`SERVER_PORT`) |
| Database | PostgreSQL `ecommerce_bj_tenants` su `5437`, schema `tenant_service` |
| Tenant n.1 | **Bea Jaimes**, id fisso `00000000-0000-0000-0000-000000000001` (non cambiarlo mai) |

## Avvio in locale

```bat
reset-db.bat
set JWT_SECRET_KEY=<stesso valore degli altri servizi>
set INTERNAL_API_KEY=<stesso valore degli altri servizi>
mvn spring-boot:run
```

`JWT_SECRET_KEY` e `INTERNAL_API_KEY` **non hanno default** nel codice, di proposito: senza
`JWT_SECRET_KEY` il servizio non parte, senza `INTERNAL_API_KEY` le API interne rispondono 401.

In sviluppo (Liquibase context `dev`, il default) `localhost` porta a Bea Jaimes.
In produzione imposta `LIQUIBASE_CONTEXTS=prod`.

## API

Contratto completo: `src/main/resources/openapi/tenant-openapi.yaml`.

| Metodo | Percorso | Chi |
|---|---|---|
| GET / POST | `/api/v1/tenants` | `PLATFORM_ADMIN` |
| GET / PATCH | `/api/v1/tenants/{tenantId}` | `PLATFORM_ADMIN` |
| POST | `/api/v1/tenants/{tenantId}/domains` | `PLATFORM_ADMIN` |
| DELETE | `/api/v1/tenants/{tenantId}/domains/{domainId}` | `PLATFORM_ADMIN` |
| GET | `/api/v1/internal/tenants/resolve?host=` | altri servizi (`X-Internal-Api-Key`) |

`PLATFORM_ADMIN` e' il gestore della piattaforma; `ADMIN` e' l'amministratore di **un** negozio e
qui non ha accesso.

## Regole

- **Slug**: 3-50 caratteri, minuscole/cifre/trattini, immutabile; alcuni nomi sono riservati (`admin`, `api`, `www`, ...).
- **Domini**: salvati normalizzati (minuscolo, senza porta, senza punto finale); un dominio appartiene a un solo tenant; al massimo un primario per tenant.
- **Sospensione**: un tenant `SUSPENDED` continua a risolversi (con lo stato), decide il chiamante cosa fare.

## Test

```bat
mvn test
```

I test d'integrazione usano Testcontainers: serve Docker avviato.
