# Activité Pratique N°1 — Implémentation d'un micro-service

**Module :** Systèmes Distribués Agentiques — Master II-BDCC (Pr. Mohamed YOUSSFI)

Micro-service Spring Boot de gestion de comptes bancaires, exposé de trois façons :
API REST « manuelle », API générée par Spring Data REST, et web service GraphQL.

## Stack technique

| Élément | Choix |
|---|---|
| Framework | Spring Boot 3.5.16 (Java 17+) |
| Persistance | Spring Data JPA + H2 (en mémoire) |
| API | Spring Web, Spring Data REST, Spring for GraphQL |
| Documentation | springdoc-openapi-starter-webmvc-ui 2.8.13 (Swagger UI) |
| Divers | Lombok |

## Architecture

```
Client (Postman / Swagger UI / GraphiQL)
        │
        ▼
web          AccountRestController (/api)   BankAccountGraphQLController (/graphql)
        │
        ▼
service      AccountService / AccountServiceImpl      ← logique métier, transactions
        │                    ▲
        ▼                    │ mappers.AccountMapper (Entité ⇄ DTO)
repositories BankAccountRepository, CustomerRepository  ← Spring Data JPA (+ Spring Data REST)
        │
        ▼
entities     BankAccount ──ManyToOne──▶ Customer        ← base H2
```

## Travail réalisé

| # | Étape demandée | Où dans le code |
|---|---|---|
| 1 | Projet Spring Boot (Web, JPA, H2, Lombok) | `pom.xml` |
| 2 | Entité JPA Compte | `entities/BankAccount.java` (+ `enums/AccountType.java`) |
| 3 | Interface Repository Spring Data | `repositories/BankAccountRepository.java` |
| 4 | Test de la couche DAO | `DataInitializer.java` (données de démo) et `BankAccountRepositoryTest.java` |
| 5 | Web service RESTful | `web/AccountRestController.java` |
| 6 | Test avec un client REST | `requests.http` (ou Postman) et `AccountRestApiTest.java` |
| 7 | Documentation Swagger | dépendance springdoc → `/swagger-ui.html`, `/v3/api-docs` |
| 8 | Spring Data REST + projections | `@RepositoryRestResource`, `entities/AccountProjection.java` |
| 9 | DTOs et Mappers | `dto/*`, `mappers/AccountMapper.java` |
| 10 | Couche service | `service/AccountService.java`, `AccountServiceImpl.java` |
| 11 | Web service GraphQL | `resources/graphql/schema.graphqls`, `web/BankAccountGraphQLController.java` |

## Lancer l'application

```bash
mvn spring-boot:run
```

L'application démarre sur le port **8081** avec 4 clients et 20 comptes de démonstration.

| Interface | URL |
|---|---|
| API REST | http://localhost:8081/api/bankAccounts |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| Spring Data REST | http://localhost:8081/bankAccounts |
| GraphiQL | http://localhost:8081/graphiql |
| Console H2 | http://localhost:8081/h2-console (JDBC URL : `jdbc:h2:mem:account-db`, utilisateur `sa`) |

## API REST (`/api`)

| Méthode | URL | Rôle | Statut |
|---|---|---|---|
| GET | `/api/bankAccounts` | Liste des comptes | 200 |
| GET | `/api/bankAccounts/{id}` | Détail d'un compte | 200 / 404 |
| POST | `/api/bankAccounts` | Création | 201 |
| PUT | `/api/bankAccounts/{id}` | Mise à jour (partielle) | 200 / 404 |
| DELETE | `/api/bankAccounts/{id}` | Suppression | 204 / 404 |

Exemple de création :

```http
POST /api/bankAccounts
Content-Type: application/json

{ "balance": 2500, "currency": "MAD", "type": "SAVING_ACCOUNT" }
```

```json
{
  "id": "e72577f9-ed32-4e26-a9f4-323ecc69a454",
  "createdAt": "2026-12-25T20:40:56.818Z",
  "balance": 2500.0,
  "currency": "MAD",
  "type": "SAVING_ACCOUNT"
}
```

L'identifiant et la date de création sont générés par la couche service : le client n'envoie
qu'un `BankAccountRequestDTO` et reçoit un `BankAccountResponseDTO`, l'entité JPA n'est jamais
exposée directement.

## Spring Data REST

L'annotation `@RepositoryRestResource` génère automatiquement une API HATEOAS complète :

- `GET /bankAccounts?page=0&size=5` — pagination
- `GET /bankAccounts?projection=p1` — projection (`id`, `type`, `balance` uniquement)
- `GET /bankAccounts/search/byType?t=CURRENT_ACCOUNT` — méthode de recherche du repository
- `GET /customers`, `GET /customers/{id}/bankAccounts` — navigation par les associations

## GraphQL

Schéma : `src/main/resources/graphql/schema.graphqls`. Exemples à exécuter dans GraphiQL :

```graphql
query {
  customers {
    name
    bankAccounts { id balance type }
  }
}
```

```graphql
mutation {
  addAccount(bankAccount: { balance: 999, currency: "EUR", type: CURRENT_ACCOUNT }) {
    id createdAt balance currency type
  }
}
```

```graphql
query {
  bankAccountById(id: "inconnu") { id }   # → erreur GraphQL de type NOT_FOUND
}
```

Contrairement à REST, le client choisit exactement les champs retournés et peut naviguer
`Customer → bankAccounts → customer` en une seule requête.

## Tests automatisés

```bash
mvn test
```

| Classe | Ce qui est vérifié |
|---|---|
| `BankAccountRepositoryTest` | Enregistrement/lecture, `findByType`, `findByCustomerId` |
| `AccountRestApiTest` | CRUD REST complet, 404, projection et recherche Spring Data REST, documentation OpenAPI |
| `BankAccountGraphQLTest` | Mutations, requêtes, erreur NOT_FOUND, navigation client ⇄ comptes |

## Captures d'écran

> À compléter avec vos propres captures : Postman, Swagger UI, Spring Data REST, GraphiQL, console H2.
