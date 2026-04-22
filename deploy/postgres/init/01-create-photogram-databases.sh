#!/bin/sh
set -eu

psql_base() {
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" "$@"
}

psql_base \
  -v users_db_name="$USERS_DB_NAME" \
  -v users_db_user="$USERS_DB_USER" \
  -v users_db_password="$USERS_DB_PASSWORD" \
  -v comments_db_name="$COMMENTS_DB_NAME" \
  -v comments_db_user="$COMMENTS_DB_USER" \
  -v comments_db_password="$COMMENTS_DB_PASSWORD" \
  -v images_db_name="$IMAGES_DB_NAME" \
  -v images_db_user="$IMAGES_DB_USER" \
  -v images_db_password="$IMAGES_DB_PASSWORD" <<'SQL'

SELECT format(
  'DO $$ BEGIN
     IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = %L) THEN
       CREATE ROLE %I LOGIN PASSWORD %L;
     ELSE
       ALTER ROLE %I WITH LOGIN PASSWORD %L;
     END IF;
   END $$;',
  :'users_db_user', :'users_db_user', :'users_db_password',
  :'users_db_user', :'users_db_password'
)\gexec

SELECT format(
  'DO $$ BEGIN
     IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = %L) THEN
       CREATE ROLE %I LOGIN PASSWORD %L;
     ELSE
       ALTER ROLE %I WITH LOGIN PASSWORD %L;
     END IF;
   END $$;',
  :'comments_db_user', :'comments_db_user', :'comments_db_password',
  :'comments_db_user', :'comments_db_password'
)\gexec

SELECT format(
  'DO $$ BEGIN
     IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = %L) THEN
       CREATE ROLE %I LOGIN PASSWORD %L;
     ELSE
       ALTER ROLE %I WITH LOGIN PASSWORD %L;
     END IF;
   END $$;',
  :'images_db_user', :'images_db_user', :'images_db_password',
  :'images_db_user', :'images_db_password'
)\gexec

SELECT format('CREATE DATABASE %I OWNER %I', :'users_db_name', :'users_db_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'users_db_name')
\gexec

SELECT format('CREATE DATABASE %I OWNER %I', :'comments_db_name', :'comments_db_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'comments_db_name')
\gexec

SELECT format('CREATE DATABASE %I OWNER %I', :'images_db_name', :'images_db_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'images_db_name')
\gexec

SQL
