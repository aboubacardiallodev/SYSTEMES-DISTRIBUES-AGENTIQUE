# Bank Account Service

Microservice de gestion de comptes bancaires avec Spring Boot, Spring Data JPA, MapStruct et H2. Il expose une API REST utilisant des DTO distincts des entités persistées.

## Prérequis et démarrage

- Java 21
- Accès au dépôt Maven pour télécharger les dépendances lors du premier lancement

Depuis le répertoire `bankaccountservice`, sous PowerShell :

```powershell
.\mvnw.cmd spring-boot:run
```

Le service écoute sur `http://localhost:8081`. Au démarrage, dix comptes de démonstration sont créés. La base H2 étant en mémoire, les données sont perdues à l'arrêt.

## API des comptes

L'URL de base du contrôleur est `http://localhost:8081/api/bank-accounts`.

| Méthode | Chemin | Description |
|---|---|---|
| GET | `/api/bank-accounts` | Lister les comptes |
| GET | `/api/bank-accounts/{id}` | Consulter un compte |
| POST | `/api/bank-accounts` | Créer un compte |
| PUT | `/api/bank-accounts/{id}` | Modifier les trois champs d'un compte |
| DELETE | `/api/bank-accounts/{id}` | Supprimer un compte |

Exemple de corps JSON pour un `POST` :

```json
{
  "balance": 1500.0,
  "currency": "MAD",
  "accountType": "CURRENT_ACCOUNT"
}
```

Les types disponibles sont `CURRENT_ACCOUNT` et `SAVING_ACCOUNT`. Pour la création comme pour la mise à jour, les champs `balance`, `currency` et `accountType` sont tous obligatoires et ne peuvent pas être nuls ; la devise ne peut pas non plus être vide ou composée uniquement d'espaces. Le service génère l'identifiant et la date `createdAt` lors de la création ; ils ne sont pas présents dans le DTO de création et les valeurs fournies sont ignorées. `id` et `createdAt` ne font pas partie du DTO de mise à jour et sont ignorés s'ils sont fournis.

Les opérations réussies renvoient actuellement HTTP 200. Un corps invalide ou absent renvoie HTTP 400. Pour le contrôleur, un identifiant introuvable provoque actuellement HTTP 500, même si certaines annotations OpenAPI mentionnent également HTTP 404.

Lorsque les champs obligatoires sont absents ou nuls, la réponse HTTP 400 contient leurs messages de validation :

```json
{
  "errors": {
    "balance": ["Le solde est obligatoire"],
    "currency": ["La devise est obligatoire", "La devise ne peut pas être vide"],
    "accountType": ["Le type de compte est obligatoire"]
  }
}
```

La documentation interactive est disponible sur [Swagger UI](http://localhost:8081/swagger-ui.html), et le document OpenAPI JSON sur [v3/api-docs](http://localhost:8081/v3/api-docs).

Le dépôt Spring Data REST n'est plus exposé : ses anciennes routes, dont `/bankAccounts/search/byAccountType`, ne sont donc plus disponibles. Toutes les opérations HTTP sur les comptes passent par le contrôleur et le service.

## Base de données

La configuration par défaut est dans `src\main\resources\application.properties`. La console H2 est accessible sur [h2-console](http://localhost:8081/h2-console), avec l'URL JDBC `jdbc:h2:mem:account-db`, l'utilisateur `sa` et un mot de passe vide.

## Tests

Pour exécuter tous les tests :

```powershell
.\mvnw.cmd test
```

Les tests d'intégration du contrôleur utilisent `RestClient` et le profil `test`, configuré dans `src\test\resources\application-test.yml` avec une base H2 en mémoire dédiée. Pour les exécuter seuls :

```powershell
.\mvnw.cmd "-Dtest=BankAccountControllerIntegrationTest" test
```
