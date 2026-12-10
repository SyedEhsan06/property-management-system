#!/bin/sh
# Builds a double-clickable macOS application and a .dmg installer.
#   ./package-mac.sh
#
# Needs: JDK 17+ (jpackage) and Maven.
# Output:
#   dist/Property Management System.app      double-clickable app
#   dist/Property Management System-1.0.0.dmg  installer image
set -e
cd "$(dirname "$0")"

APP="Property Management System"

echo "1/3 Building the JAR (mvn clean package) ..."
mvn -q clean package

echo "2/3 Creating the application bundle ..."
rm -rf "dist/input" "dist/$APP.app"
mkdir -p dist/input
cp target/property-management-system.jar dist/input/

jpackage --type app-image \
    --name "$APP" \
    --app-version 1.0.0 \
    --vendor "BCA Final Year Project" \
    --description "Offline property office management system" \
    --input dist/input \
    --main-jar property-management-system.jar \
    --main-class com.pms.Main \
    --dest dist

echo "3/3 Creating the installer image ..."
rm -f "dist/$APP-1.0.0.dmg"
jpackage --type dmg \
    --name "$APP" \
    --app-version 1.0.0 \
    --vendor "BCA Final Year Project" \
    --description "Offline property office management system" \
    --input dist/input \
    --main-jar property-management-system.jar \
    --main-class com.pms.Main \
    --dest dist

echo
echo "Done."
echo "  App:       dist/$APP.app"
echo "  Installer: dist/$APP-1.0.0.dmg"
echo
echo "The app carries its own Java runtime - it runs on any Mac without Java."
