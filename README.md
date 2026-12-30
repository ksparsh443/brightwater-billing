# brightwater-billing

Water billing for the Brightwater utility: meter readings come in every month, the application works out each
customer's invoice from the tariff, and customers pay online.

> **Sample legacy application for demonstrations. It must never be deployed.**
> Every host name, account, password and key in this repository is invented.

## How it runs today

Three tiers. The team started to modernise it in 2021 and stopped half-way.

| Tier | Server | What runs there |
|---|---|---|
| Presentation | `BW-WEB-01`, `BW-WEB-02` (Ubuntu 20.04, Java 8) | `billing-web`: Spring Boot 1.5 REST controllers behind a load balancer |
| Business | the same two servers, in the same process | `billing-services`: the tariff, invoices, the payment provider, the nightly invoice run |
| Data | `BW-DB-01` (Ubuntu 20.04, MySQL 5.7) | `billing-data`: `JdbcTemplate` repositories, versioned migrations in `database/` |

- Two web servers behind a load balancer; no session is kept on the server.
- The nightly invoice run starts on both servers at 01:00.
- Invoice PDFs are written to `/var/brightwater/invoices` on whichever server made them.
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

## Layout

```
billing-web/        presentation tier (the Spring Boot application)
billing-services/   business tier
billing-data/       data tier
database/           MySQL migrations
deploy/             the service unit and the release script
```

## Build

```
mvn -q verify
```
