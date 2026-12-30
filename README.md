# Reservas Integration Hub

Asks several exchange rate APIs for the same remittance at the same time and returns the offer that
delivers the most money. It keeps working when some of them are down or answer garbage.

[![CI/CD](https://github.com/Jeysson123/reservas-integration-hub/actions/workflows/ci.yml/badge.svg)](https://github.com/Jeysson123/reservas-integration-hub/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Quarkus 3.33.2 LTS](https://img.shields.io/badge/Quarkus-3.33.2%20LTS-4695EB?logo=quarkus&logoColor=white)
![Maven 3.9.11](https://img.shields.io/badge/Maven-3.9.11-C71A36?logo=apachemaven&logoColor=white)
![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

> Technical test. Not an official Banreservas product.

## Technologies

| Area | Technology |
|---|---|
| Language | Java 21 (virtual threads) |
| Framework | Quarkus 3.33.2 LTS: REST, REST Client, Jackson, JAXB, Hibernate Validator |
| Security | SmallRye JWT (HS256), HTTP Basic, role-based access |
| Resilience | SmallRye Fault Tolerance (circuit breaker) |
| API docs and health | SmallRye OpenAPI, SmallRye Health |
| Tests | JUnit, REST Assured, AssertJ 3.27.7, WireMock 3.13.3, ArchUnit 1.5.1, Newman 6 |
| Quality | JaCoCo 0.8.16, Spotless 3.12.0 (Google Java Style), CodeQL, Dependabot |
| Build and delivery | Maven 3.9.11, Docker Compose, GitHub Actions, GitHub Container Registry |

## Run it

You only need Docker.

```sh
docker compose up -d --build --wait
```

| Service | URL | Input → output |
|---|---|---|
| Best deal | `POST http://localhost:8080/api/v1/offers/best` | JSON → JSON |
| Token | `POST http://localhost:8080/api/v1/auth/token` | JSON → JSON |
| API1 | `POST http://localhost:8081/api1/rates` | `{from, to, value}` → `{rate}` |
| API2 | `POST http://localhost:8082/api2/conversions` | `<XML><From/><To/><Amount/></XML>` → `<XML><Result/></XML>` |
| API3 | `POST http://localhost:8083/api3/exchanges` | `{exchange: {sourceCurrency, targetCurrency, quantity}}` → `{statusCode, message, data: {total}}` |

API1, API2 and API3 are simulators included in this repository, each in its own container.
The OpenAPI document is at `http://localhost:8080/q/openapi`.

Stop everything with `docker compose down`.

## Test it with Postman

Import [the collection](postman/reservas-integration-hub.postman_collection.json) and run its folders in
order. It needs no environment: the first folder gets the tokens and stores them. Or run it from a terminal
(needs Node.js):

```sh
npx newman@6 run postman/reservas-integration-hub.postman_collection.json
```

Or with curl:

```sh
TOKEN=$(curl -s localhost:8080/api/v1/auth/token -H "Content-Type: application/json" \
  -d '{"username":"teller","password":"teller-demo"}' | sed 's/.*"access_token":"\([^"]*\)".*/\1/')

curl -s localhost:8080/api/v1/offers/best -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"sourceCurrency":"USD","targetCurrency":"DOP","amount":1000}'
```

```json
{
  "sourceCurrency": "USD",
  "targetCurrency": "DOP",
  "amount": 1000,
  "bestOffer": { "provider": "API2", "convertedAmount": 62350.00 },
  "offers": [
    { "provider": "API2", "convertedAmount": 62350.00 },
    { "provider": "API3", "convertedAmount": 62250.00 },
    { "provider": "API1", "convertedAmount": 62100.00 }
  ],
  "failedProviders": []
}
```

## Users and roles

| User | Password | Signs in with | Can call |
|---|---|---|---|
| `teller` | `teller-demo` | Token | Best deal |
| `guest` | `guest-demo` | Token | Nothing: best deal answers 403 |
| `api1-client` | `api1-demo` | HTTP Basic | API1 |
| `api2-client` | `api2-demo` | HTTP Basic | API2 |
| `api3-client` | `api3-demo` | HTTP Basic | API3 |
| `partner` | `partner-demo` | HTTP Basic | API1 and API3, not API2 |

These are demo values. To replace them, copy `.env.example` to `.env`. Outside dev and test the
applications do not start without them.

## See it survive failures

Stop API2 and make API3 answer garbage:

```sh
docker compose stop api2
API3_FAULT=INVALID docker compose up -d --wait --no-deps api3
npx newman@6 run postman/resilience.postman_collection.json
```

In PowerShell, the second line is `$env:API3_FAULT='INVALID'; docker compose up -d --wait --no-deps api3; $env:API3_FAULT=$null`.

API1 wins, and the answer names the two that failed and why. `API1_FAULT`, `API2_FAULT` and `API3_FAULT`
accept `NONE`, `ERROR`, `INVALID` and `SLOW`. Restore everything with `docker compose up -d --wait`.

After repeated failures a provider is skipped for 10 seconds, so a restored one can take that long to return.

## Errors

Errors with a body use `application/problem+json` (RFC 9457).

| Status | When |
|---|---|
| 400 | Invalid field, unknown currency, same source and target |
| 401 / 403 | No valid credentials / role not allowed |
| 422 | Every provider answered, and none trades the pair |
| 503 | No provider made an offer |

## Develop

Needs JDK 21 or later. Maven comes with the wrapper.

```sh
./mvnw verify                             # format, tests and 80% coverage gate
./mvnw spotless:apply                     # fix the format (Google Java Style)
./mvnw quarkus:dev -pl provider-simulator # the three APIs on port 8081
./mvnw quarkus:dev -pl offers-api         # in another terminal, port 8080
git config core.hooksPath .githooks       # run the checks before each push
```

The design and its reasons are in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
