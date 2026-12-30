# brightwater-billing

Water billing for the Brightwater utility: meter readings come in every month, the application works out each
customer's invoice from the tariff, and customers pay online.

> **Sample legacy application for demonstrations. It must never be deployed.**
> Every host name, account, password and key in this repository is invented.

## How it runs today

Three tiers. The team started to modernise it in 2021 and stopped half-way.

| Tier | Server | What runs there |
|---|---|---|
| Presentation | `BW-WEB-01`, `BW-WEB-02` (Java 21) | `billing-web`: Spring Boot 4 REST controllers behind a load balancer |
| Business | the same two servers, in the same process | `billing-services`: the tariff, invoices, the payment provider, the nightly invoice run |
| Data | `BW-DB-01` (MySQL 8.0) | `billing-data`: `JdbcTemplate` repositories, Flyway migrations in `billing-data/src/main/resources/db/migration` |

- Two web servers behind a load balancer; no session is kept on the server.
- The nightly invoice run is scheduled on both servers at 01:00; a database lock (ShedLock) lets only one of them run it.
- The invoice run summary is written to `/var/brightwater/invoices` (`INVOICES_OUTPUT_DIR`) on whichever server ran it.
- Payments go through `https://pay.brightwater-payments.example`.

## What the application does

- Customers see their invoices and pay them online.
- A customer can only see their own invoices.
- The invoice is worked out from the tariff bands; the first 10 cubic metres are charged at the lowest rate.
- Every customer gets exactly one invoice per month.
- A payment is recorded once, even when the provider calls back twice.

## Security

- Every database query uses parameters.
- The database password comes from the environment, not from the repository.
- Calls to the payment provider use TLS with certificate checks and a timeout.
- Passwords are stored as salted bcrypt hashes.
- The management endpoints are not open to the network.
- The application runs on supported libraries.

## Privacy

- Customer names and addresses never appear in logs.

## Quality and delivery

- Unit tests cover the tariff and the invoice rules.
- Every change is built and tested by the pipeline in `Jenkinsfile`.
- The pipeline runs a security scan before release.
- Database changes are versioned migration scripts.

## Configuration

Environment variables read by `billing-web`:

| Variable | Purpose |
|---|---|
| `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | MySQL connection (TLS with certificate and host name verification) |
| `PAYMENTS_API_KEY` | Payment provider API key |
| `PAYMENTS_CALLBACK_SECRET` | Shared secret for the HMAC-SHA256 signature of payment callbacks (`X-Signature` over `{X-Signature-Timestamp}.{body}`); callbacks are refused without it |
| `OIDC_ISSUER_URI`, `OIDC_AUDIENCE` | Issuer and audience of the bearer access tokens (for example Microsoft Entra ID) |
| `CUSTOMER_ID_CLAIM` | Access token claim that holds the customer id (default `customer_id`) |

Debug logging: start with `--spring.profiles.active=dev`.

## Layout

```
billing-web/        presentation tier (the Spring Boot application)
billing-services/   business tier
billing-data/       data tier
deploy/             the service unit and the release script
infra/azure/        Terraform for the Azure VM target
Dockerfile          container image of billing-web
```

## Build

```
mvn -q verify
mvn -P security-scan verify     # OWASP dependency-check, fails on CVSS >= 7
docker build -t brightwater-billing .
```
