#!/bin/sh
set -eu

: "${DB_URL:?Set DB_URL to the hosted MariaDB JDBC URL.}"
: "${DB_USER:?Set DB_USER to the hosted database user.}"
: "${DB_PASSWORD:?Set DB_PASSWORD in the deployment environment.}"
: "${STAFF_INVITE_CODE:?Set a private STAFF_INVITE_CODE before deployment.}"

if [ "$STAFF_INVITE_CODE" = "qwerty123" ]; then
    echo "STAFF_INVITE_CODE must not use the local demo value." >&2
    exit 1
fi

# The host can pause the app between requests, so wait for emails before answering.
export EMAIL_WAIT_SECONDS="${EMAIL_WAIT_SECONDS:-25}"

http_port="${PORT:-80}"
case "$http_port" in
    *[!0-9]*|'')
        echo "PORT must be a valid number." >&2
        exit 1
        ;;
esac

sed -i "s/port=\"8080\"/port=\"$http_port\"/" "$CATALINA_HOME/conf/server.xml"
exec "$CATALINA_HOME/bin/catalina.sh" run
