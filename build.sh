#!/usr/bin/env bash
set -e

SRC=src/main/java/taskcli
OUT=out/classes

echo "Compiling sources..."
mkdir -p "$OUT"
javac --release 17 -d "$OUT" "$SRC"/*.java

echo "Packaging JAR..."
cat > out/MANIFEST.MF << 'EOF'
Manifest-Version: 1.0
Main-Class: taskcli.Main
EOF

jar cfm task-cli.jar out/MANIFEST.MF -C "$OUT" .

echo ""
echo "Build successful! Run with:"
echo "  java -jar task-cli.jar <command>"
echo "  or: chmod +x task-cli && ./task-cli <command>"