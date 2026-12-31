#!/usr/bin/env bash
# Publishes core 1.0.0 and 1.0.1 to build/two-mods/repo, builds alphamod and betamod around them, then starts a
# dedicated server for each loader with both finished jars. Needs JDK 21. Run: tools/two-mods/check.sh
# Running it accepts the Minecraft EULA for those throwaway servers.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
OUT="$ROOT/build/two-mods"
REPO="$OUT/repo"
CONSUMER="$ROOT/tools/two-mods"
CACHE="${XDG_CACHE_HOME:-$HOME/Library/Caches}/yusufcore-two-mods"
JAVA="${JAVA_HOME:?set JAVA_HOME to a JDK 21}/bin/java"

prop() { sed -n "s/^$1=//p" "$ROOT/gradle.properties"; }
MC=$(prop minecraft_version)
FABRIC_LOADER=$(prop fabric_loader_version)
FABRIC_API=$(prop fabric_version)
NEO=$(prop neo_version)
FORGE=$MC-$(prop forge_version)

gradle() {
    "$ROOT/gradlew" --max-workers=2 --console=plain -q "$@" > "$OUT/gradle.log" 2>&1 \
        || { cat "$OUT/gradle.log"; echo "FAIL: gradle $*"; exit 1; }
}

fetch() { # url file
    [ -f "$2" ] && return
    curl -fsSL --retry 3 -o "$2.part" "$1"
    mv "$2.part" "$2"
}

mkdir -p "$OUT" "$CACHE"
rm -rf "$REPO"
for version in 1.0.0 1.0.1; do
    gradle -p "$ROOT" publishToMavenLocal -Pmod_version="$version" -Dmaven.repo.local="$REPO"
done
for mod in alphamod betamod; do
    gradle -p "$CONSUMER" build -Pmod="$mod" -PcoreRepo="$REPO"
done

install() { # loader dir
    local dir=$2
    mkdir -p "$dir"
    case $1 in
        fabric)
            fetch "https://meta.fabricmc.net/v2/versions/loader/$MC/$FABRIC_LOADER/1.0.3/server/jar" "$dir/server.jar"
            fetch "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$FABRIC_API/fabric-api-$FABRIC_API.jar" \
                "$dir/fabric-api.jar"
            ;;
        neoforge | forge)
            [ -f "$dir/.installed" ] && return
            local url="https://maven.neoforged.net/releases/net/neoforged/neoforge/$NEO/neoforge-$NEO-installer.jar"
            [ "$1" = forge ] && url="https://maven.minecraftforge.net/net/minecraftforge/forge/$FORGE/forge-$FORGE-installer.jar"
            fetch "$url" "$dir/installer.jar"
            (cd "$dir" && "$JAVA" -jar installer.jar --installServer > installer.out 2>&1) \
                || { tail -20 "$dir/installer.out"; return 1; }
            touch "$dir/.installed"
            ;;
    esac
}

start() { # loader, run from the server folder
    case $1 in
        fabric) exec "$JAVA" -Xmx1G -jar server.jar nogui ;;
        neoforge) exec "$JAVA" -Xmx1G @libraries/net/neoforged/neoforge/"$NEO"/unix_args.txt nogui ;;
        forge) exec "$JAVA" -Xmx1G @libraries/net/minecraftforge/forge/"$FORGE"/unix_args.txt nogui ;;
    esac
}

check() { # loader
    local loader=$1 version
    case $loader in fabric) version=$FABRIC_LOADER ;; neoforge) version=$NEO ;; forge) version=$FORGE ;; esac
    local dir="$CACHE/$loader-$MC-$version" log="$OUT/$loader-server.log"
    install "$loader" "$dir" || { echo "$loader: FAIL, could not install the server"; return 1; }

    rm -rf "$dir/mods" "$dir/world" "$dir/logs" "$dir/console"
    mkdir "$dir/mods"
    local suffix=''
    [ "$loader" = forge ] && suffix=-all
    for mod in alphamod betamod; do
        cp "$CONSUMER/build/$mod/$loader/libs/$mod-$loader-1.0.0$suffix.jar" "$dir/mods/"
    done
    [ "$loader" = fabric ] && cp "$dir/fabric-api.jar" "$dir/mods/"
    echo eula=true > "$dir/eula.txt"
    # A one layer world starts fastest. Without the layers the game logs an error.
    printf '%s\n' server-ip=127.0.0.1 server-port=0 online-mode=false view-distance=2 simulation-distance=2 \
        level-type=minecraft:flat \
        'generator-settings={"layers":[{"block":"minecraft:bedrock","height":1}],"biome":"minecraft:plains"}' \
        > "$dir/server.properties"

    mkfifo "$dir/console"
    exec 3<> "$dir/console"
    (cd "$dir" && start "$loader" < console > "$log" 2>&1) &
    local pid=$! waited=0
    while kill -0 $pid 2> /dev/null && [ $waited -lt 300 ]; do
        grep -q 'Done (' "$log" && grep -q 'two-mods alphamod' "$log" && grep -q 'two-mods betamod' "$log" && break
        sleep 1
        waited=$((waited + 1))
    done
    echo stop >&3
    waited=0
    while kill -0 $pid 2> /dev/null && [ $waited -lt 60 ]; do
        sleep 1
        waited=$((waited + 1))
    done
    local stopped=yes
    kill -0 $pid 2> /dev/null && { kill -9 $pid; stopped=no; }
    local status=0
    wait $pid || status=$?
    exec 3>&-

    local problems=''
    grep -q 'Done (' "$log" || problems+=' never-ready'
    for mod in alphamod betamod; do
        grep -q "two-mods $mod core=\[1.0.1\] item=true mixin=true" "$log" || problems+=" $mod-check"
    done
    grep -qE '/(ERROR|FATAL)\]' "$log" && problems+=' errors-in-log'
    { [ $stopped = yes ] && [ $status = 0 ]; } || problems+=" unclean-stop($status)"

    if [ -n "$problems" ]; then
        grep -E 'two-mods|/(ERROR|FATAL)\]|Exception' "$log" | head -30
        echo "$loader: FAIL:$problems (log: $log)"
        return 1
    fi
    echo "$loader: PASS, alphamod and betamod on one core 1.0.1, items registered, mixins applied, clean stop"
}

failed=0
for loader in fabric neoforge forge; do
    check $loader || failed=1
done
exit $failed
