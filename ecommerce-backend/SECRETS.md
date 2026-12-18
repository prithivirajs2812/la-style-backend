# Secrets setup

Secrets are no longer stored in `application-dev.properties`.

## Run locally (pick one)
1. Environment variables:
   ```
   export DB_PASSWORD='your-mysql-password'
   export JWT_SECRET="$(openssl rand -base64 64)"
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   ```
2. Or copy `src/main/resources/application-local.properties.example` to `application-local.properties`
   (gitignored) and fill it in.

## Rotate what was committed before
- The old MySQL root password (`root`) and the old JWT secret are still in your git history.
  Change the MySQL password and use a new JWT secret. Changing the JWT secret logs everyone out.
- If the repo was ever public, treat the old values as leaked.
- Optional: remove them from history with `git filter-repo`.

## Production
`application-prod.properties` already reads DATABASE_URL, DATABASE_USERNAME, DATABASE_PASSWORD and JWT_SECRET
from the environment.
