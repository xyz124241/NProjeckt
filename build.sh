#!/usr/bin/env bash
# Baut alle Plugins lokal und sammelt die Jars in ./dist
set -e
mvn -B clean package
mkdir -p dist
find . -path '*/target/*.jar' ! -name 'original-*' ! -name '*-sources.jar' -exec cp {} dist/ \;
echo; echo "Fertig. Jars in ./dist:"; ls -la dist
