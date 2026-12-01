# Microservice Budget Python (Docker & Local)

L’API FastAPI utilise la base MariaDB/MySQL `budget_db` et ses tables `budget`, `expense` et `budget_alert`. Au démarrage, les tables manquantes sont créées automatiquement si `AUTO_CREATE_TABLES=true` (valeur par défaut).

## 1. Exécuter avec Docker Compose (recommandé)

Lance à la fois MySQL (`budget_db`, exposé localement sur le port `3308` pour ne pas entrer en conflit avec un MySQL déjà présent sur `3306`) et le microservice `budget-service` sur le port **`8089`** :

```powershell
cd Backend/microservices/budget-service
docker compose up --build
```

En arrière-plan :

```powershell
docker compose up -d --build
```

Pour voir les logs ou arrêter :

```powershell
docker compose logs -f budget-service
docker compose down
```

## 2. Exécuter uniquement le conteneur `budget-service` (avec votre MySQL local sur `3306`)

Si votre base `budget_db` tourne déjà sur votre machine (`localhost:3306`) :

```powershell
cd Backend/microservices/budget-service
docker build -t nexus-budget-service .
docker run --name nexus-budget-service -p 8089:8089 `
  -e DATABASE_URL="mysql+pymysql://root:@host.docker.internal:3306/budget_db?charset=utf8mb4" `
  nexus-budget-service
```

## 3. Tester l’API avec Swagger

Ouvre <http://localhost:8089/docs> (ou `GET http://localhost:8089/health` pour vérifier l’état de l’API et de la base).

Dans Swagger, ouvre **POST `/budgets/` → Try it out** et essaie :

```json
{
  "project_id": 1,
  "organization_id": 1,
  "total_amount": 1000,
  "currency": "TND"
}
```

Garde l’`id` retourné pour tester **GET `/budgets/{budget_id}`**, **PUT `/budgets/{budget_id}`**, **GET `/budgets/{budget_id}/summary`**, puis **DELETE `/budgets/{budget_id}`**.

Pour créer une dépense, utilise **POST `/expenses/`** avec `budget_id` égal à l’id du budget créé, ainsi qu’un `category`, `amount`, `expense_date` (format `YYYY-MM-DD`) et `user_id`. Pour créer une alerte, utilise **POST `/alerts/`** avec `budget_id`, `type` (par exemple `THRESHOLD_80`) et `message`.
