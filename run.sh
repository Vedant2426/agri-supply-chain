#!/usr/bin/env bash
# Builds (if needed) and starts the Agriculture Supply Chain Management System.
set -euo pipefail
cd "$(dirname "$0")"

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA="$JAVA_HOME/bin/java"
else
    JAVA="java"
fi

if [ -n "${MAVEN_HOME:-}" ] && [ -x "$MAVEN_HOME/bin/mvn" ]; then
    MVN="$MAVEN_HOME/bin/mvn"
else
    MVN="mvn"
fi

if [ ! -f target/agri-supply-chain.jar ]; then
    echo "Building the project..."
    "$MVN" -B package
fi

echo "Starting the Agriculture Supply Chain Management System..."
echo "Open http://${SERVER_HOST:-127.0.0.1}:${SERVER_PORT:-8080} in your browser. Press Ctrl+C to stop."
exec "$JAVA" -jar target/agri-supply-chain.jar "$@"
