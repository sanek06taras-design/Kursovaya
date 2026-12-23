#!/bin/zsh
cd "$(dirname "$0")/.." || exit 1

JAVA_BIN="/Users/sasha/.local/tools/jdk-17/Contents/Home/bin/java"
if [ ! -x "$JAVA_BIN" ]; then
  JAVA_BIN="java"
fi

echo "Запуск сервера Сапёр на порту 5555 (данные: ./data)..."
"$JAVA_BIN" -jar server/target/server.jar 5555 ./data
