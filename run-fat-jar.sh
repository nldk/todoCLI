#!/bin/bash
# Run the fat JAR with proper JVM arguments to suppress JNA warnings

JAR_FILE="build/libs/todo-cli-1.0.0.jar"

if [ ! -f "$JAR_FILE" ]; then
    echo "Error: $JAR_FILE not found. Please run './gradlew fatJar' first."
    exit 1
fi

java --enable-native-access=ALL-UNNAMED -jar "$JAR_FILE" "$@"

