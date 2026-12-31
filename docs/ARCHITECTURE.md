# Architecture

```mermaid
flowchart LR
    client[Postman] -->|JWT| rest
    subgraph offers-api
        rest[REST resource] --> service[FindBestDealService]
        service --> port{{ExchangeRateProvider}}
        port --> a1[Api1Provider]
        port --> a2[Api2Provider]
        port --> a3[Api3Provider]
    end
    a1 -->|JSON, Basic| api1[API1]
    a2 -->|XML, Basic| api2[API2]
    a3 -->|JSON, Basic| api3[API3]
```

## Modules

- `offers-api`: the comparison.
- `provider-simulator`: the three sample APIs. It is one application; `SIMULATOR_SERVED` chooses which API an
  instance answers for, so Docker Compose runs it three times.

## Layers of `offers-api`

| Package | Holds | May use |
|---|---|---|
| `domain` | Request, offer, best deal and their rules | Nothing |
| `application` | The use case and the provider port | `domain` |
| `infrastructure` | REST, HTTP clients, security, wiring | Everything |

`ArchitectureTest` fails the build if a dependency points outwards or if the first two layers use Quarkus.

**To add a provider**, write its HTTP client and a class that implements `ExchangeRateProvider`. CDI finds it;
no existing class changes.

## Decisions

**All providers are called at once, on virtual threads.** The best offer is only known when everybody has
answered, so the time is that of the slowest provider instead of the sum of all.

**There is a deadline of 2 seconds.** Whoever has not answered by then is cancelled and reported as `TIMEOUT`.
Each HTTP call gives up at 1.5 seconds, so it normally ends by itself first.

**There is a circuit breaker and no retry.** A provider that keeps failing is skipped for 10 seconds and stops
slowing down every request. A retry would add waiting time, and the other providers already cover the failure.
A pair the provider does not trade is not counted as a failure.

**Provider addresses are looked up without blocking, and remembered for 2 seconds.** With the default resolver,
the lookup of a provider that is down takes seconds and holds back the calls to the healthy ones. The short
memory matters because containers can change IP when they are recreated.

**Amounts are compared after rounding** to the decimals of the target currency, because that is what the client
receives. Equal amounts are ordered by provider name, so the same input always gives the same answer. Money is
always `BigDecimal`.

**API3 carries its own status code**, which can differ from the HTTP one. Both are checked.

**Two kinds of authentication.** The comparison uses short-lived JWTs with the roles inside. The simulators use
HTTP Basic, each with its own credentials, as external providers would. The caller's role decides if it may
compare; it does not limit which providers are asked, since the service calls them with its own credentials.

## Limits

- Users and passwords come from configuration. A real deployment would use an identity provider.
- The circuit breaker state lives in memory, so each instance has its own.
- Rates are fixed values in the simulator's `application.properties`.

## Pipeline

Each pull request and each push to `main` checks format, tests and coverage, and runs the Postman collections
against the containers, including the failure scenario. A push to `main` that passes publishes both images to
GitHub Container Registry. CodeQL and Dependabot watch the code and the dependencies.
