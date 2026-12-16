#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
BUILD_DIR="$ROOT/build"

mkdir -p "$BUILD_DIR"
javac -d "$BUILD_DIR" "$ROOT"/src/*.java "$ROOT"/test/*.java
java -cp "$BUILD_DIR" CheckersGameTest
