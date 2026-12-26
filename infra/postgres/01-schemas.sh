#!/bin/sh
# Creates one schema and one user per service. A user can reach only its own schema.
set -eu

create() {
  schema=$1
  password=$2
  psql -v ON_ERROR_STOP=1 -U postgres -d polspeak -v name="$schema" -v password="$password" <<'SQL'
CREATE ROLE :"name" LOGIN PASSWORD :'password';
CREATE SCHEMA :"name" AUTHORIZATION :"name";
GRANT CONNECT ON DATABASE polspeak TO :"name";
ALTER ROLE :"name" SET search_path = :"name";
SQL
}

psql -v ON_ERROR_STOP=1 -U postgres -d polspeak \
  -c 'REVOKE ALL ON DATABASE polspeak FROM PUBLIC' -c 'REVOKE ALL ON SCHEMA public FROM PUBLIC'

create users "$USER_DB_PASSWORD"
create content "$CONTENT_DB_PASSWORD"
create classroom "$CLASSROOM_DB_PASSWORD"
create notification "$NOTIFICATION_DB_PASSWORD"
create ai "$AI_DB_PASSWORD"
