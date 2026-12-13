#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
javac --add-modules jdk.httpserver -d out src/main/java/app/Main.java
exec java --add-modules jdk.httpserver -cp out app.Main "$@"
