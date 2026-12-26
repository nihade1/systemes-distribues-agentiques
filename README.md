# Systèmes Distribués Agentiques — Master II-BDCC

Travaux du module **Systèmes Distribués Agentiques** (Pr. Mohamed YOUSSFI), ENSET Mohammedia, 2026-2027.

Chaque dossier est un projet autonome, avec son propre `README.md` (compte rendu : architecture,
étapes réalisées, tests exécutés) et ses tests automatisés.

| Travail | Dossier | Sujet |
|---|---|---|
| Activité Pratique N°1 | [`ap1-bank-account-service`](ap1-bank-account-service/) | Implémentation d'un micro-service : REST, Swagger, Spring Data REST, DTO/mappers, GraphQL |
| Activité Pratique N°2 | [`ap2-micro-services-app`](ap2-micro-services-app/) | Architecture micro-services : Gateway, Eureka, Config, OpenFeign, agent IA via MCP, clients Telegram/Discord/Angular |
| Activité Pratique N°3 | [`ap3-es-cqrs-axon`](ap3-es-cqrs-axon/) | Event Driven Architecture : Event Sourcing et CQRS avec Axon Framework et Axon Server |
| Projet | [`projet-ebank-agentic`](projet-ebank-agentic/) | E-Bank : micro-services, Resilience4J, agent IA Spring AI + MCP, clients Telegram/Discord/Angular |

## Technologies

| Travail | Socle |
|---|---|
| AP N°1 | Spring Boot 3.5, Java 17, H2, Spring for GraphQL |
| AP N°2 | Spring Boot 4.1, Spring Cloud 2025.1, Spring AI 2.1, Angular 20 |
| AP N°3 | Spring Boot 4.1, Axon Framework 4.13, Axon Server, PostgreSQL, Docker Compose |
| Projet | Spring Boot 4.1, Spring Cloud 2025.1 (Resilience4J), Spring AI 2.1, Angular 20 |

## Prérequis

- JDK 21 ou plus récent, Maven 3.9
- Node.js 22.12 ou plus récent (clients Angular)
- Docker (AP N°3 : PostgreSQL et Axon Server)

## Tests

Dans chaque dossier :

```bash
mvn test
```

Les tests n'ont besoin d'aucun service externe (base en mémoire, clients distants simulés).

## Clés et jetons

Aucune clé n'est versionnée. L'agent IA lit ses secrets dans des variables d'environnement :
`OPENAI_API_KEY`, `TELEGRAM_BOT_TOKEN`, `DISCORD_BOT_TOKEN`.
