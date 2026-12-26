# Projet — Systèmes Distribués Agentiques : E-Bank

**Module :** Systèmes Distribués Agentiques — Master II-BDCC (Pr. Mohamed YOUSSFI)

Banque en ligne construite sur une architecture micro-services Spring Cloud (clients et comptes
bancaires), tolérante aux pannes grâce à un disjoncteur Resilience4J, et pilotable par un **agent IA**
qui accède aux micro-services via **MCP**, avec des clients REST, Angular, Telegram et Discord.

## Stack technique

| Élément | Choix |
|---|---|
| Socle | Spring Boot 4.1.3, Java 21 |
| Spring Cloud 2025.1.5 | Gateway (WebFlux), Netflix Eureka, OpenFeign, CircuitBreaker Resilience4J |
| IA | Spring AI 2.1.1 : serveurs MCP (Streamable HTTP), client MCP, modèle OpenAI |
| Messageries | telegrambots 10.4.0, JDA 6.8.0 (Discord) |
| Documentation des API | springdoc-openapi 3.2.1 (Swagger UI) |
| Client web | Angular 20 |
| Données | H2 en mémoire, Spring Data JPA |

## Architecture

```
  Angular (4200)   Telegram   Discord   Postman / Swagger UI
        │              │         │              │
        │              └────┬────┘              │
        ▼                   ▼                   ▼
  ┌──────────────────────────────────────────────────┐      ┌──────────────────────┐
  │           gateway-service (8888)                 │◀────▶│ discovery-service     │
  │  /customers/**  /accounts/**  + routage dynamique │      │ Eureka (8761)         │
  └──────┬──────────────────┬─────────────────┬──────┘      └──────────────────────┘
         ▼                  ▼                 ▼
  customer-service     ebank-service     agent-service (8084)
  (8081)               (8082)            Spring AI : ChatClient + client MCP
     ▲                    │                   │
     │   OpenFeign        │                   │ outils MCP (via la passerelle)
     └──[ disjoncteur ]───┘                   ▼
        Resilience4J              POST /customer-service/mcp · POST /ebank-service/mcp
```

| Service | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Annuaire Eureka |
| `gateway-service` | 8888 | Point d'entrée unique, CORS pour Angular |
| `customer-service` | 8081 | Clients de la banque : API REST, Swagger UI, outils MCP |
| `ebank-service` | 8082 | Comptes et opérations : API REST, OpenFeign + Resilience4J, Swagger UI, outils MCP |
| `agent-service` | 8084 | Agent IA, API de chat, client MCP de test, clients Telegram et Discord |
| `angular-client` | 4200 | Interface web |

## Travail réalisé

### Partie 1 — Micro-services

| Demandé | Où dans le projet |
|---|---|
| Service Customer-Service | `customer-service/` — `Customer`, `CustomerRepository`, `CustomerRestController` |
| Service EBank-Service | `ebank-service/` — `BankAccount`, `AccountOperation`, `EBankService`, `AccountRestController` |
| Communication avec OpenFeign | `ebank-service/.../feign/CustomerRestClient.java` |
| Tolérance aux pannes Resilience4J | `feign/CustomerRestClientFallbackFactory.java`, `config/ResilienceConfig.java`, `GET /circuit-breakers` |
| Gateway | `gateway-service/` |
| Discovery Service | `discovery-service/` |
| Tests Postman et Swagger UI | `requests.http`, http://localhost:8081/swagger-ui.html, http://localhost:8082/swagger-ui.html |

### Partie 2 — Agent IA

| Demandé | Où dans le projet |
|---|---|
| Agent IA basé sur Spring AI | `agent-service/.../agent/AiAgent.java` |
| Fonctionnalités exposées via MCP | `customer-service/.../mcp/CustomerMcpTools.java`, `ebank-service/.../mcp/EBankMcpTools.java` |
| Test des micro-services via un client MCP | `agent-service/.../web/McpExplorerController.java` (`GET /mcp-tools`, `POST /mcp-tools/{outil}`) |
| Chatbot connecté aux micro-services | client MCP configuré dans `agent-service/.../application.properties` |
| Client REST du chatbot | `agent-service/.../web/ChatRestController.java` (`GET /chat?query=`, `POST /chat`) |
| Client Telegram | `agent-service/.../clients/TelegramBotClient.java` |
| Client Discord | `agent-service/.../clients/DiscordBotClient.java` |
| Client Angular | `angular-client/` |

### Règles métier de la banque

| Opération | Règles |
|---|---|
| Ouverture de compte | client existant, solde initial ≥ 0, devise et type obligatoires ; refusée (503) si customer-service ne répond pas |
| Crédit | montant > 0 |
| Débit | montant > 0, solde suffisant |
| Virement | comptes différents et de même devise, solde suffisant ; débit et crédit dans la même transaction |

## Lancer l'application

```powershell
powershell -ExecutionPolicy Bypass -File .\start-all.ps1
```

ou, dans des terminaux séparés : `discovery-service`, `customer-service`, `ebank-service`,
`gateway-service`, puis `agent-service` (en dernier : il se connecte aux serveurs MCP), avec `mvn spring-boot:run`.
Client web : `cd angular-client && npm install && npm start`.

### Variables d'environnement de l'agent

| Variable | Rôle |
|---|---|
| `OPENAI_API_KEY` | Clé du modèle de langage (obligatoire pour le chatbot ; jamais écrite dans le code ni poussée sur GitHub) |
| `OPENAI_MODEL` | Nom du modèle (défaut : `gpt-4o-mini`) |
| `TELEGRAM_BOT_TOKEN` | Jeton du bot créé avec @BotFather — active le client Telegram |
| `DISCORD_BOT_TOKEN` | Jeton du bot du portail développeur Discord (intent *Message Content* activé) — active le client Discord |

## Tests réalisés

### API à travers la passerelle

```text
GET  /accounts                         → 7 comptes, chacun avec son titulaire (Salma Idrissi, Youssef Alami, Imane Tazi)
GET  /accounts?customerId=2            → [CURRENT_ACCOUNT 20000.0, SAVING_ACCOUNT 50000.0]
POST /accounts/{id}/credit  500        → {"type":"CREDIT","amount":500.0,"description":"Salaire"}
POST /accounts/{id}/debit   1200       → {"type":"DEBIT","amount":1200.0,"description":"Retrait"}
POST /accounts/{id}/debit   9999999    → 400 {"error":"Solde insuffisant : 9300.0 MAD"}
POST /accounts/{id}/credit  0          → 400 {"error":"Le montant doit être strictement positif"}
POST /accounts/transfer     300        → 204 ; soldes : 9000.0 et 25300.0
POST /accounts/transfer (MAD → EUR)    → 400 {"error":"Virement impossible entre deux devises différentes (MAD et EUR)"}
GET  /accounts/inconnu                 → 404 {"error":"Compte introuvable : inconnu"}
POST /accounts (client 999)            → 400 {"error":"Client introuvable : 999"}
POST /customers (e-mail invalide)      → 400 {"error":"L'e-mail n'est pas valide"}
GET  /ebank-service/accounts           → 200 (routage dynamique)
```

### Tolérance aux pannes (Resilience4J)

customer-service est arrêté, puis `GET /accounts/{id}` est appelé 8 fois :

```text
avant      : getCustomerById → CLOSED, failed=0, blocked=0
appel 1    → 200, titulaire « Client indisponible », 2367 ms     ← tentative réelle, puis repli
appel 2..5 → 200, titulaire « Client indisponible », ~2300 ms
appel 6    → 200, titulaire « Client indisponible »,  422 ms     ← circuit OUVERT : appel court-circuité
appel 7..8 → 200, titulaire « Client indisponible », ~250 ms
après      : getCustomerById → OPEN, failed=5, blocked=3
```

Pendant la panne : le solde reste consultable, un débit fonctionne (200), mais l'ouverture d'un compte
est refusée — `503 {"error":"Le service clients est momentanément indisponible, réessayez dans quelques instants"}` —
car elle exige une réponse fiable de customer-service.

Après redémarrage de customer-service et 10 s d'attente, le disjoncteur passe en semi-ouvert, les appels
d'essai réussissent et il revient à l'état `CLOSED` ; le titulaire réel (« Salma Idrissi ») réapparaît.

### MCP

Depuis l'agent, à travers la passerelle (`GET /mcp-tools`), **10 outils** sont découverts :

```text
listCustomers · getCustomerById · searchCustomers
listAccounts · listAccountsOfCustomer · getAccount · listAccountOperations · creditAccount · debitAccount · transfer
```

```text
POST /mcp-tools/searchCustomers         {"keyword":"alami"}        → Youssef Alami
POST /mcp-tools/listAccountsOfCustomer  {"customerId":2}           → CURRENT_ACCOUNT 20000.0, SAVING_ACCOUNT 50000.0
POST /mcp-tools/creditAccount           {"accountId":…,"amount":250} → opération CREDIT enregistrée, solde 8900 → 9150
POST /mcp-tools/debitAccount            {"amount":99999999}        → erreur d'outil : « Solde insuffisant : 9150.0 MAD »
POST /mcp-tools/getAccount              {"accountId":"nope"}       → erreur d'outil : « Compte introuvable : nope »
```

### Client Angular

Vérifié dans le navigateur avec les services démarrés : liste des comptes, détail des opérations,
débit depuis l'interface (solde 9 150,00 → 9 050,00 MAD), ajout et recherche de clients.
Avec customer-service arrêté, la page Comptes affiche le bandeau de mode dégradé et les titulaires « Indisponible ».

### Chatbot, Telegram et Discord — à faire avec vos clés

Ces points nécessitent une clé `OPENAI_API_KEY` et les jetons des bots : ils n'ont **pas** pu être exécutés
lors de la réalisation. Sans clé, `/chat` répond `503` avec un message explicite. Questions à essayer :

- « Quels sont les comptes de Youssef Alami et leurs soldes ? »
- « Quelles sont les dernières opérations du compte courant de Salma ? »
- « Vire 1000 MAD du compte courant de Youssef vers son compte épargne. » (l'agent demande confirmation)

## Points techniques rencontrés

1. **Repli et 404.** Avec un repli simple, un client inexistant (404) et une panne donnaient la même réponse.
   La `FallbackFactory` reçoit la cause de l'échec : un 404 renvoie « pas de client », une panne renvoie le client
   de repli ; le 404 est aussi exclu des statistiques du disjoncteur (`ignoreExceptions`).
2. **Ne pas agir sur une réponse de repli.** La consultation tolère un titulaire « indisponible », mais
   l'ouverture d'un compte est refusée tant que customer-service n'a pas réellement confirmé le client.
3. **Premier appel après le démarrage.** La passerelle rafraîchit sa copie de l'annuaire toutes les 30 s :
   un service qui vient de s'enregistrer peut répondre 503 pendant ce délai.
4. **Erreurs d'outils MCP.** Une règle métier violée dans un outil remonte à l'agent comme une erreur d'outil
   portant le message métier, que le modèle peut expliquer à l'utilisateur.

## Tests automatisés

```bash
mvn test        # depuis la racine ; aucun autre service requis
```

| Module | Tests | Ce qui est vérifié |
|---|---|---|
| `customer-service` | 5 | CRUD, recherche, validation, corps des erreurs, outils MCP |
| `ebank-service` | 15 | Ouverture de compte, crédit, débit, virement (échecs sans effet), enrichissement, API REST, réponses de repli |
| `agent-service` | 6 | Découpage des réponses longues pour Telegram (4096) et Discord (2000) |

## Captures d'écran

> À compléter avec vos propres captures : tableau de bord Eureka, Swagger UI des deux services, Postman,
> `/circuit-breakers` avant et après la panne, `/mcp-tools`, client Angular, conversations Telegram et Discord.
