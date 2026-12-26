# Client Angular

Application Angular 20 (composants autonomes, signaux) qui consomme les micro-services
**uniquement à travers la passerelle** `http://localhost:8888`.

| Page | Source des données |
|---|---|
| Clients | `GET /api/customers` → customer-service |
| Produits | `GET /api/products` → inventory-service |
| Factures | `GET /bills` → billing-service (client et produits via OpenFeign) |
| Assistant IA | `POST /agent-service/chat` → agent-service |

```bash
npm install
npm start        # http://localhost:4200
```

Prérequis : Node.js 22.12 ou plus récent. La passerelle autorise l'origine `http://localhost:4200` (CORS).
