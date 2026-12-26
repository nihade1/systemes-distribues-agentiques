# Client Angular — E-Bank

Application Angular 20 (composants autonomes, signaux) qui consomme les micro-services
**uniquement à travers la passerelle** `http://localhost:8888`.

| Page | Source des données |
|---|---|
| Comptes | `GET /accounts`, `GET /accounts/{id}/operations`, `POST /accounts/{id}/credit\|debit` → ebank-service |
| Clients | `GET /customers?keyword=`, `POST /customers` → customer-service |
| Assistant IA | `POST /agent-service/chat` → agent-service |

Quand customer-service est en panne, la page Comptes affiche un bandeau et les titulaires
apparaissent comme « Indisponible » : les soldes et les opérations restent consultables.

```bash
npm install
npm start        # http://localhost:4200
```

Prérequis : Node.js 22.12 ou plus récent. La passerelle autorise l'origine `http://localhost:4200` (CORS).
