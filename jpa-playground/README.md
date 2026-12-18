# jpa-playground

Application Spring Boot servant de bac à sable pour la formation High-Performance Java Persistence.

| Composant   | Version |
|-------------|---------|
| Java        | 25      |
| Spring Boot | 4.2.0   |
| PostgreSQL  | 19      |
| Liquibase   | géré par Spring Boot |

## Démarrage

```bash
cd jpa-playground
docker compose up -d          # Postgres sur localhost:5433
mvn spring-boot:run           # applique les migrations Liquibase puis démarre
mvn test                      # tests (base démarrée requise)
```

## Migrations

- Changelog maître : `src/main/resources/db/changelog/db.changelog-master.yaml`
- Ajouter un fichier SQL dans `db/changelog/changes/` (préfixe numéroté `002-...sql`, en-tête `--liquibase formatted sql`), puis l'inclure dans le changelog maître.
- Hibernate est en `ddl-auto: validate` : toute entité doit correspondre au schéma créé par Liquibase.

## Réinitialiser la base

```bash
docker compose down -v
```
