# Activité Pratique N°2 — Architecture micro-services

**Module :** Systèmes Distribués Agentiques — Master II-BDCC (Pr. Mohamed YOUSSFI)

Application de gestion des **factures** contenant des **produits** et appartenant à un **client**,
basée sur une architecture micro-services Spring Cloud, rendue *agentique* par un agent IA
conversationnel connecté aux micro-services via **MCP**, avec des clients REST, Angular, Telegram et Discord.

## Stack technique

| Élément | Choix |
|---|---|
| Socle | Spring Boot 4.1.3, Java 21 |
| Spring Cloud 2025.1.5 | Gateway (WebFlux), Netflix Eureka, Config Server, OpenFeign |
| IA | Spring AI 2.1.1 : serveurs MCP (Streamable HTTP), client MCP, modèle OpenAI |
| Messageries | telegrambots 10.4.0, JDA 6.8.0 (Discord) |
| Client web | Angular 20 |
| Données | H2 en mémoire, Spring Data JPA / Spring Data REST |

## Architecture

```
  Angular (4200)   Telegram   Discord   Postman
        │              │         │         │
        │              └────┬────┘         │
        ▼                   ▼              ▼
  ┌─────────────────────────────────────────────┐        ┌──────────────────────┐
  │        gateway-service (8888)               │◀──────▶│ discovery-service     │
  │  routes explicites + routage dynamique      │        │ Eureka (8761)         │
  └───┬───────────┬────────────┬───────────┬────┘        └──────────────────────┘
      │           │            │           │                       ▲ enregistrement
      ▼           ▼            ▼           ▼                       │
 customer-    inventory-    billing-     agent-service (8084) ─────┘
 service      service       service      Spring AI : ChatClient + client MCP
 (8081)       (8082)        (8083)            │
   ▲             ▲            │ OpenFeign     │ outils MCP (via la passerelle)
   └─────────────┴────────────┘               ▼
        chaque service expose aussi un serveur MCP : POST /mcp

  config-service (9999) ── lit ──▶ config-repo/   (configuration centralisée des 3 services métier)
```

| Service | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Annuaire Eureka |
| `config-service` | 9999 | Configuration centralisée (dossier `config-repo`) |
| `gateway-service` | 8888 | Point d'entrée unique, CORS pour Angular |
| `customer-service` | 8081 | Clients (Spring Data REST) + outils MCP |
| `inventory-service` | 8082 | Produits (Spring Data REST) + outils MCP |
| `billing-service` | 8083 | Factures, OpenFeign vers les deux autres + outils MCP |
| `agent-service` | 8084 | Agent IA, API de chat, clients Telegram et Discord |
| `angular-client` | 4200 | Interface web |

## Travail réalisé

| # | Étape demandée | Où dans le projet |
|---|---|---|
| 1 | Micro-service `customer-service` | `customer-service/` — entité `Customer`, `CustomerRepository` (`@RepositoryRestResource`), projections |
| 2 | Micro-service `inventory-service` | `inventory-service/` — entité `Product`, `ProductRepository` |
| 3 | Gateway Spring Cloud Gateway | `gateway-service/` |
| 4 | Configuration statique du routage | `gateway-service/src/main/resources/application-static.yml` (profil `static`, adresses figées) |
| 5 | Annuaire Eureka | `discovery-service/` (`@EnableEurekaServer`) |
| 6 | Configuration dynamique des routes | `application.yml` de la passerelle : `discovery.locator.enabled=true` → `/<service>/...` |
| 7 | `billing-service` avec OpenFeign | `billing-service/` — `feign/CustomerRestClient`, `feign/ProductRestClient`, `service/BillingService` |
| 8 | Service de configuration | `config-service/` + `config-repo/` ; test : `/testConfig1`, `/testConfig2`, `/actuator/refresh` |
| 9 | Agent IA connecté via MCP | `*/mcp/*McpTools.java` (serveurs) et `agent-service/` (client MCP + `AiAgent`) |
| 10 | Clients Discord et Telegram | `agent-service/.../clients/TelegramBotClient.java`, `DiscordBotClient.java` |
| 11 | Client Angular | `angular-client/` |

## Lancer l'application

Ordre de démarrage : annuaire → configuration → services métier → passerelle → agent.

```powershell
powershell -ExecutionPolicy Bypass -File .\start-all.ps1
```

ou, service par service, dans des terminaux séparés :

```bash
cd discovery-service && mvn spring-boot:run
cd config-service    && mvn spring-boot:run
cd customer-service  && mvn spring-boot:run
cd inventory-service && mvn spring-boot:run
cd billing-service   && mvn spring-boot:run
cd gateway-service   && mvn spring-boot:run
cd agent-service     && mvn spring-boot:run     # après les autres : il se connecte à leurs serveurs MCP
cd angular-client    && npm install && npm start
```

| Interface | URL |
|---|---|
| Tableau de bord Eureka | http://localhost:8761 |
| Passerelle | http://localhost:8888 |
| Client Angular | http://localhost:4200 |

### Variables d'environnement de l'agent

| Variable | Rôle |
|---|---|
| `OPENAI_API_KEY` | Clé du modèle de langage (obligatoire pour le chatbot ; jamais écrite dans le code ni poussée sur GitHub) |
| `OPENAI_MODEL` | Nom du modèle (défaut : `gpt-4o-mini`) |
| `TELEGRAM_BOT_TOKEN` | Jeton du bot créé avec @BotFather — active le client Telegram |
| `DISCORD_BOT_TOKEN` | Jeton du bot du portail développeur Discord (intent *Message Content* activé) — active le client Discord |

Sans jeton, les clients Telegram et Discord ne sont simplement pas démarrés.

## Tests réalisés

### Annuaire et configuration

```text
Eureka         → ['BILLING-SERVICE', 'CUSTOMER-SERVICE', 'GATEWAY-SERVICE', 'INVENTORY-SERVICE'] (+ AGENT-SERVICE)
GET  :8081/testConfig1                     → {"p1":555,"p2":777}
GET  :8081/testConfig2                     → {"x":11,"y":22}
(modification de config-repo : x=4242, p1=999)
POST :8081/actuator/refresh                → ["global.params.p1","customer.params.x"]
GET  :8081/testConfig2 / testConfig1       → {"x":4242,"y":22}  {"p1":999,"p2":777}     ← sans redémarrage
GET  :9999/customer-service/dev            → customer.params.x=66, customer.params.y=29
```

### Passerelle

```text
GET :8888/api/customers                         → 200   (route explicite, lb://customer-service)
GET :8888/api/products                          → 200   (route explicite, lb://inventory-service)
GET :8888/customer-service/api/customers        → 200   (routage dynamique)
GET :8888/inventory-service/api/products/P-001  → P-001 Ordinateur portable 9500.0 12
GET :8888/nope                                  → 404
OPTIONS :8888/api/customers (Origin: localhost:4200) → Access-Control-Allow-Origin: http://localhost:4200
Profil static (port 8889) : /api/customers → 200, /bills/1 → 200, /customer-service/... → 404
```

### Facturation (OpenFeign)

`GET :8888/bills/1` — la facture ne stocke que des identifiants ; client et produits viennent des deux autres services :

```text
client : {id: 1, name: "Salma Idrissi", email: "salma@example.ma"}
lignes : Ordinateur portable x 1 @ 9500 = 9500 · Imprimante laser x 1 @ 2300 = 2300 · Smartphone x 1 @ 4200 = 4200
total  : 16000.0
```

Le produit en rupture de stock (`P-004`) n'est pas facturé.

### MCP

Appel direct d'un serveur MCP (`POST :8081/mcp`, JSON-RPC) : `initialize` → `tools/list` (3 outils) →
`tools/call searchCustomersByName {"name":"sal"}` → `[{"id":1,"name":"Salma Idrissi",…}]`.

Depuis l'agent, à travers la passerelle (`GET :8084/mcp-tools`), **9 outils** sont découverts :

```text
listCustomers · getCustomerById · searchCustomersByName
listProducts · getProductById · listProductsInStock
listBills · getBillById · listBillsOfCustomer
```

```text
POST :8084/mcp-tools/getCustomerById      {"id":2}         → {"id":2,"name":"Youssef Alami",…}
POST :8084/mcp-tools/listProductsInStock                   → P-001, P-002, P-003
POST :8084/mcp-tools/listBillsOfCustomer  {"customerId":3} → facture 3, total 48000
POST :8084/mcp-tools/getBillById          {"id":999}       → null
```

### Client Angular

Vérifié dans le navigateur avec les services démarrés : pages Clients, Produits (prix au format français,
badge « Rupture » pour P-004), Factures (détail des lignes) et Assistant IA.

### Chatbot, Telegram et Discord — à faire avec vos clés

Ces trois points nécessitent une clé `OPENAI_API_KEY` et les jetons des bots : ils n'ont **pas** pu être
exécutés lors de la réalisation. Sans clé, `POST /chat` répond `503` avec un message explicite.
Questions à essayer une fois la clé définie :

- « Quels produits sont en stock ? »
- « Donne-moi le détail de la facture 2. »
- « Quel est le total des factures de Salma ? » (l'agent enchaîne `searchCustomersByName` puis `listBillsOfCustomer`)

## Points techniques rencontrés

1. **`@ConfigurationProperties` et `/actuator/refresh`.** Déclaré comme `record` (immuable), le bean
   `CustomerConfigParams` gardait ses anciennes valeurs après un refresh. Spring Cloud ne peut re-lier
   les propriétés que sur un bean modifiable : il est donc écrit comme une classe avec setters.
2. **Réponses HAL avec OpenFeign.** Spring Data REST renvoie les listes sous `_embedded`. Plutôt que de
   dépendre du module HAL, les clients Feign utilisent de petits DTO (`CustomerPage`, `ProductPage`).
3. **MCP à travers la passerelle.** L'agent ne connaît que la passerelle : chaque connexion MCP utilise
   l'URL `http://localhost:8888` et le point d'entrée `/<service>/mcp` (routage dynamique).
4. **Tests autonomes.** Les tests désactivent explicitement le client de configuration et Eureka, pour
   donner le même résultat que les autres services soient démarrés ou non.

## Tests automatisés

```bash
mvn test        # depuis la racine ; aucun autre service requis
```

| Module | Tests | Ce qui est vérifié |
|---|---|---|
| `customer-service` | 6 | API `/api/customers` (identifiants exposés, création, projection, recherche), outils MCP, endpoints de configuration |
| `inventory-service` | 3 | API `/api/products`, 404, outil « en stock » |
| `billing-service` | 5 | Génération des factures, enrichissement et total avec clients Feign simulés, API `/bills`, outils MCP |
| `agent-service` | 6 | Découpage des réponses longues pour Telegram (4096) et Discord (2000) |

## Captures d'écran

> À compléter avec vos propres captures : tableau de bord Eureka, Postman (routes de la passerelle,
> facture complète), `/mcp-tools`, client Angular, conversations Telegram et Discord.
