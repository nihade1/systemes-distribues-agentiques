# Activité Pratique N°3 — Event Driven Architecture

**Module :** Systèmes Distribués Agentiques — Master II-BDCC (Pr. Mohamed YOUSSFI)

Implémentation des patterns **Event Sourcing** et **CQRS** avec Spring Boot, Axon Framework et
Axon Server, sur une application de gestion de comptes bancaires : création d'un compte,
activation, crédit, débit, changement de statut, relevé, historique et suivi temps réel.

## Stack technique

| Élément | Choix |
|---|---|
| Framework | Spring Boot 4.1.3, Java 21 |
| CQRS / Event Sourcing | Axon Framework 4.13.2 |
| Event Store et routage | Axon Server 2025.2 (gRPC) |
| Base de lecture | PostgreSQL 16 (Spring Data JPA) |
| Temps réel | Server-Sent Events, Project Reactor (`Flux`) |
| Documentation | springdoc-openapi 3.2.1 (Swagger UI) |

## Architecture

```
                         ┌───────────────── CÔTÉ COMMANDE (écriture) ─────────────────┐
 POST /commands/...  ──▶ │ AccountCommandController ─▶ CommandGateway ─▶ AccountAggregate │
                         │                                   @CommandHandler : règles métier │
                         │                                   AggregateLifecycle.apply(event) │
                         └──────────────────────────────────────────┬──────────────────────┘
                                                                    ▼
                                              ┌──────────── Event Store (Axon Server) ───────────┐
                                              │ AccountCreated · Activated · Credited · Debited ·  │
                                              │ StatusUpdated      (source de vérité, immuable)   │
                                              └──────────────────────────┬────────────────────────┘
                                                                         ▼
                         ┌───────────────── CÔTÉ LECTURE (requêtes) ──────────────────┐
                         │ AccountEventHandler (@EventHandler) ─▶ PostgreSQL            │
                         │        │                               Account, AccountOperation │
                         │        └─▶ QueryUpdateEmitter ──▶ abonnés SSE                  │
 GET /query/...      ──▶ │ AccountQueryController ─▶ QueryGateway ─▶ AccountQueryHandler  │
                         └──────────────────────────────────────────────────────────────┘
```

- **Fonction de décision** — les `@CommandHandler` de l'agrégat valident la commande et émettent des événements.
- **Fonction d'évolution** — les `@EventSourcingHandler` reconstruisent l'état de l'agrégat à partir de ses événements.
- **Projection** — les `@EventHandler` recopient les événements dans un modèle relationnel optimisé pour la lecture.
  Elle est asynchrone : le côté lecture est cohérent *à terme* (quelques millisecondes ici).

## Travail réalisé

| # | Étape du TP | Où dans le code |
|---|---|---|
| 1 | Projet Spring Boot + Axon + Swagger | `pom.xml` (l'exclusion de `axon-server-connector` y est documentée) |
| 2 | Côté commande | `commands/controllers`, `commands/commands`, `commands/dto`, `commands/aggregates/AccountAggregate.java` |
| 3 | Événements, sérialisation JSON | `events/*`, `axon.serializer.*=jackson3` dans `application.properties` |
| 4 | PostgreSQL + Docker Compose | `compose.yml`, `application.properties` |
| 5 | Côté lecture | `query/entities`, `query/repositories`, `query/handlers`, `query/queries`, `query/controllers` |
| 6 | Temps réel (SSE) | `AccountQueryController.watch`, `QueryUpdateEmitter` dans `AccountEventHandler` |
| 7 | Axon Server | service `axonserver` de `compose.yml`, `axon.axonserver.servers` |

### Règles métier de l'agrégat

| Commande | Règles vérifiées | Événement(s) émis |
|---|---|---|
| `AddAccountCommand` | solde initial ≥ 0, devise renseignée | `AccountCreatedEvent`, puis `AccountActivatedEvent` |
| `CreditAccountCommand` | compte activé, montant > 0, même devise | `AccountCreditedEvent` |
| `DebitAccountCommand` | compte activé, montant > 0, même devise, solde suffisant | `AccountDebitedEvent` |
| `UpdateAccountStatusCommand` | statut renseigné et différent du statut actuel | `AccountStatusUpdatedEvent` |

## Lancer l'application

### Mode complet (étape 7) : PostgreSQL + Axon Server

```bash
docker compose up -d          # PostgreSQL, pgAdmin, Axon Server
mvn spring-boot:run
```

| Interface | URL |
|---|---|
| Page de démonstration (temps réel) | http://localhost:8082/ |
| Swagger UI | http://localhost:8082/swagger-ui.html |
| Console Axon Server | http://localhost:8024 |
| pgAdmin | http://localhost:8088 (`admin@enset.ma` / `admin`) — serveur `postgres`, base `accounts_db`, `admin` / `1234` |

Pour tout remettre à zéro (événements **et** base de lecture) : `docker compose down -v`.

### Mode local (étapes 1 à 6) : sans aucun conteneur

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

Le profil `local` désactive Axon Server (`axon.axonserver.enabled=false`) : l'Event Store est alors
stocké via JPA dans une base H2 en mémoire. C'est l'équivalent de l'exclusion temporaire de
`axon-server-connector` demandée à l'étape 1, sans avoir à modifier le `pom.xml`.

## API

### Commandes (`/commands/accounts`)

| Méthode | URL | Corps | Réponse |
|---|---|---|---|
| POST | `/add` | `{ "initialBalance": 1000, "currency": "MAD" }` | identifiant du compte |
| POST | `/credit` | `{ "accountId": "...", "amount": 500, "currency": "MAD" }` | identifiant du compte |
| POST | `/debit` | `{ "accountId": "...", "amount": 200, "currency": "MAD" }` | identifiant du compte |
| PUT | `/updateStatus` | `{ "accountId": "...", "status": "SUSPENDED" }` | identifiant du compte |
| GET | `/events/{accountId}` | — | historique lu dans l'Event Store |

Erreurs : **400** si une règle métier est violée, **404** si le compte n'existe pas, avec `{ "error": "..." }`.

### Requêtes (`/query/accounts`)

| Méthode | URL | Réponse |
|---|---|---|
| GET | `/all` | liste des comptes |
| GET | `/statement/{accountId}` | relevé : compte + opérations (404 si inconnu) |
| GET | `/watch/{accountId}` | flux SSE : opérations existantes, puis chaque nouvelle opération |

## Scénario exécuté (Axon Server + PostgreSQL)

```text
POST /commands/accounts/add   {1000, MAD}        → c06397ed-4bd3-4ece-854a-70b39ee776e1
POST /commands/accounts/credit  500              → 200
POST /commands/accounts/debit   200              → 200
POST /commands/accounts/debit   99999            → 400 {"error":"Solde insuffisant : 1300.0 MAD"}
POST /commands/accounts/credit  (id inconnu)     → 404 {"error":"Compte introuvable : inconnu"}
POST /commands/accounts/add   {-5, MAD}          → 400 {"error":"Le solde initial ne peut pas être négatif"}
PUT  /commands/accounts/updateStatus SUSPENDED   → 200
POST /commands/accounts/credit  10               → 400 {"error":"Le compte n'est pas activé (état actuel : SUSPENDED)"}
```

Event Store du compte (`GET /commands/accounts/events/{id}`) :

```text
0 AccountCreatedEvent   1 AccountActivatedEvent   2 AccountCreditedEvent
3 AccountDebitedEvent   4 AccountStatusUpdatedEvent
```

Relevé (`GET /query/accounts/statement/{id}`) :

```json
{
  "account": { "id": "c06397ed-…", "balance": 1300.0, "status": "SUSPENDED", "currency": "MAD",
               "createdAt": "2026-12-25T22:13:34.297Z" },
  "operations": [
    { "id": 1, "type": "CREDIT", "amount": 500.0, "currency": "MAD", "date": "2026-12-25T22:13:37.520Z" },
    { "id": 2, "type": "DEBIT",  "amount": 200.0, "currency": "MAD", "date": "2026-12-25T22:13:37.716Z" }
  ]
}
```

Flux temps réel (`GET /query/accounts/watch/{id}`), ouvert avant les opérations :

```text
:flux ouvert

data:{"id":1,"accountId":"c06397ed-…","amount":500.0,"type":"CREDIT","currency":"MAD", …}

data:{"id":2,"accountId":"c06397ed-…","amount":200.0,"type":"DEBIT","currency":"MAD", …}
```

**Redémarrage de l'application :** après arrêt puis relance, le relevé est identique et un débit
supérieur au solde est toujours refusé avec le bon solde — l'état de l'agrégat est bien
reconstruit à partir des événements conservés par Axon Server.

## Points techniques rencontrés

1. **Listes et sérialisation JSON.** Une requête dont la réponse est une `List<AccountDTO>`
   (`ResponseTypes.multipleInstancesOf`) fonctionne en local mais échoue via Axon Server :
   en JSON, la liste perd le type de ses éléments. Les réponses sont donc enveloppées dans un DTO
   (`AccountListDTO`, `AccountOperationListDTO`) demandé avec `ResponseTypes.instanceOf`.
2. **Erreurs à travers Axon Server.** L'exception levée par l'agrégat ne traverse pas le réseau :
   l'appelant reçoit une `CommandExecutionException`. Un intercepteur (`CommandErrorInterceptor`)
   y joint un code (`CommandError`) dans les « details », ce qui permet au contrôleur de
   distinguer 404 et 400 de la même façon en local et en distribué.
3. **Ouverture du flux SSE.** Sans donnée à envoyer, les en-têtes HTTP n'étaient émis qu'à la
   première opération. Un commentaire SSE initial ouvre le flux immédiatement.

## Tests automatisés

```bash
mvn test        # aucun conteneur requis (profil local)
```

| Classe | Ce qui est vérifié |
|---|---|
| `AccountAggregateTest` (11) | Règles métier de l'agrégat, au format *given events / when command / expect events* |
| `EsCqrsFlowTest` (8) | Parcours complet via HTTP : commandes, Event Store, projection, relevé, 400/404, requête d'abonnement, flux SSE |
| `MessageSerializationTest` (18) | Aller-retour JSON de chaque commande, événement, requête et réponse |

## Captures d'écran

> À compléter avec vos propres captures : Swagger UI, page de démonstration, console Axon Server
> (onglets *Overview* et *Search*), tables `account` et `account_operation` dans pgAdmin.
