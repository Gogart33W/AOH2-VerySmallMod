#!/usr/bin/env bash
set -e

# Шлях до кореня гри та папки моду
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [ -f "$SCRIPT_DIR/../../game.jar" ] || [ -f "$SCRIPT_DIR/../../game.jar.original" ]; then
    GAME_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
elif [ -d "/home/gogart/FastStorage/SteamLibrary/steamapps/common/Age of History 2 Definitive Edition" ]; then
    GAME_ROOT="/home/gogart/FastStorage/SteamLibrary/steamapps/common/Age of History 2 Definitive Edition"
else
    echo "Помилка: не знайдено папку гри (game.jar)!"
    exit 1
fi

echo "=== Збірка моду: AOH2 Very Small Mod ==="
echo "Папка гри: $GAME_ROOT"

# Знаходимо javac
JAVAC_BIN=""
if [ -x "/usr/lib/jvm/java-21-openjdk/bin/javac" ]; then
    JAVAC_BIN="/usr/lib/jvm/java-21-openjdk/bin/javac"
elif command -v javac >/dev/null 2>&1; then
    JAVAC_BIN="$(command -v javac)"
else
    echo "Помилка: javac не знайдено! Встановіть JDK."
    exit 1
fi

JAR_BIN=""
if [ -x "/usr/lib/jvm/java-21-openjdk/bin/jar" ]; then
    JAR_BIN="/usr/lib/jvm/java-21-openjdk/bin/jar"
elif command -v jar >/dev/null 2>&1; then
    JAR_BIN="$(command -v jar)"
else
    echo "Помилка: jar не знайдено! Встановіть JDK."
    exit 1
fi

echo "Використовуємо компилятор: $JAVAC_BIN"

# Переконуємось, що є актуальний бекап оригінального game.jar (і оновлюємо його, якщо Steam оновив game.jar)
if [ ! -f "$GAME_ROOT/game.jar.original" ]; then
    echo "Створюємо безпечну копію game.jar.original..."
    cp -p "$GAME_ROOT/game.jar" "$GAME_ROOT/game.jar.original"
elif [ -f "$GAME_ROOT/game.jar" ] && ! "$JAR_BIN" -tf "$GAME_ROOT/game.jar" | grep -q "EmpireStabilityManager.class"; then
    echo "Виявлено оновлений ванільний game.jar — оновлюємо game.jar.original..."
    cp -p "$GAME_ROOT/game.jar" "$GAME_ROOT/game.jar.original"
fi

# Очищуємо та готуємо папку збірки
BUILD_DIR="$SCRIPT_DIR/build/classes"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"

# Компіляція вихідних файлів під Java 8
echo "Компілюємо файли моду..."
SOURCES_FILE="$BUILD_DIR/sources.txt"
find "$SCRIPT_DIR/src" -name "*.java" | sed 's/^/"/;s/$/"/' > "$SOURCES_FILE"

"$JAVAC_BIN" --release 8 -encoding UTF-8 -Xlint:-options \
    -cp "$GAME_ROOT/game.jar.original" \
    -d "$BUILD_DIR" \
    @"$SOURCES_FILE"

echo "Компіляція пройшла успішно!"

# Патчимо Civilization.recruitArmy_AI для контролю призову ШІ гравця
TOOLS_DIR="$SCRIPT_DIR/build/tools"
rm -rf "$TOOLS_DIR"
mkdir -p "$TOOLS_DIR"
"$JAVAC_BIN" --release 8 -encoding UTF-8 -d "$TOOLS_DIR" "$SCRIPT_DIR/tools/PatchRecruitAI.java"
(cd "$TOOLS_DIR" && $JAR_BIN -xf "$GAME_ROOT/game.jar.original" age/of/civilizations2/jakowski/lukasz/Civilization.class)
/usr/lib/jvm/java-21-openjdk/bin/java -cp "$TOOLS_DIR" PatchRecruitAI \
    "$TOOLS_DIR/age/of/civilizations2/jakowski/lukasz/Civilization.class" \
    "$BUILD_DIR/age/of/civilizations2/jakowski/lukasz/Civilization.class"

# Патчимо Menu_CreateNewGame_Options2 для кнопок пресетів та автозавантаження
"$JAVAC_BIN" --release 8 -encoding UTF-8 -d "$TOOLS_DIR" "$SCRIPT_DIR/tools/PatchNewGameOptions.java"
(cd "$TOOLS_DIR" && $JAR_BIN -xf "$GAME_ROOT/game.jar.original" age/of/civilizations2/jakowski/lukasz/Menus/Options/Menu_CreateNewGame_Options2.class)
/usr/lib/jvm/java-21-openjdk/bin/java -cp "$TOOLS_DIR" PatchNewGameOptions \
    "$TOOLS_DIR/age/of/civilizations2/jakowski/lukasz/Menus/Options/Menu_CreateNewGame_Options2.class" \
    "$BUILD_DIR/age/of/civilizations2/jakowski/lukasz/Menus/Options/Menu_CreateNewGame_Options2.class"

# Відновлюємо ванільний game.jar перед накладанням патчу, щоб уникнути нашарування
cp -p "$GAME_ROOT/game.jar.original" "$GAME_ROOT/game.jar"

# Інжектуємо скомпільовані класи моду в game.jar
echo "Впроваджуємо модифіковані класи в game.jar..."
(cd "$BUILD_DIR" && $JAR_BIN -uf "$GAME_ROOT/game.jar" .)

echo "=== Готово! Мод успішно встановлено в гру! ==="
echo "Для повного відкату до чистої гри запусти ./restore.sh"
