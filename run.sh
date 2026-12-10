#!/bin/sh
# Starts the Property Management System on macOS or Linux.
#   ./run.sh
set -e
cd "$(dirname "$0")"

if [ ! -f target/property-management-system.jar ]; then
    echo "No JAR found - building it now (mvn clean package) ..."
    mvn -q clean package
fi

exec java -jar target/property-management-system.jar
