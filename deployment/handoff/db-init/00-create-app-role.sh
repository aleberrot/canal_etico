#!/bin/sh
set -eu
: "${APP_DB_PASSWORD:?APP_DB_PASSWORD is required}"
psql --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --set ON_ERROR_STOP=1 --set app_password="$APP_DB_PASSWORD" <<'SQL'
CREATE ROLE webetiko_app LOGIN PASSWORD :'app_password';
GRANT CONNECT ON DATABASE webetiko TO webetiko_app;
GRANT USAGE ON SCHEMA public TO webetiko_app;
SQL
