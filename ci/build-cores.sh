#!/usr/bin/env bash
# Prueba y empaqueta cada Core de cores/<api>/ que tenga pom.xml (./mvnw verify).
# Lo ejecuta el Jenkinsfile; también se puede lanzar en local desde cualquier carpeta.
set -euo pipefail
cd "$(dirname "$0")/.."
shopt -s nullglob

poms=(cores/*/pom.xml)
if (( ${#poms[@]} == 0 )); then
  echo "No hay ningún Core en cores/: nada que compilar."
  exit 0
fi

# Los Cores compilan con Java 25 (cores/CLAUDE.md). Si el java del agente es más antiguo,
# descarga Temurin 25 (versión y SHA-256 fijados) a una caché fuera del workspace, que
# el Jenkinsfile borra en cada build, y la usa como JAVA_HOME.
JDK_VERSION=25.0.5.1_2
java_major() { "$1" -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.specification.version = //p'; }
java_actual=$(java_major "${JAVA_HOME:+$JAVA_HOME/bin/}java" 2>/dev/null || true)
if [[ -z "$java_actual" || "$java_actual" -lt 25 ]]; then
  case "$(uname -m)" in
    x86_64)  arch=x64;     sha=760f91b22c3efc9bd1b64ff950598231be82928cc807e30691a0e7a2995a62c0 ;;
    aarch64) arch=aarch64; sha=c37879e0d08eeb1baa69fcbb7758cd455b7b1c0ceab1e2a136ccb1713c530984 ;;
    *) echo "Arquitectura $(uname -m) sin JDK 25 fijado en ci/build-cores.sh" >&2; exit 1 ;;
  esac
  jdk_dir="${XDG_CACHE_HOME:-$HOME/.cache}/promotick-piloto/temurin-$JDK_VERSION-$arch"
  if [[ ! -x "$jdk_dir/bin/java" ]]; then
    echo "java ${java_actual:-no encontrado} < 25: descargando Temurin $JDK_VERSION ($arch)"
    tmp=$(mktemp -d)
    tgz="$tmp/jdk.tar.gz"
    curl -fsSL -o "$tgz" "https://github.com/adoptium/temurin25-binaries/releases/download/jdk-${JDK_VERSION/_/%2B}/OpenJDK25U-jdk_${arch}_linux_hotspot_${JDK_VERSION}.tar.gz"
    echo "$sha  $tgz" | sha256sum -c - >/dev/null || { echo "SHA-256 del JDK incorrecto" >&2; rm -rf "$tmp"; exit 1; }
    mkdir -p "$tmp/x" && tar xzf "$tgz" -C "$tmp/x" --strip-components=1
    mkdir -p "$(dirname "$jdk_dir")" && rm -rf "$jdk_dir" && mv "$tmp/x" "$jdk_dir"
    rm -rf "$tmp"
  fi
  export JAVA_HOME="$jdk_dir"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
java -version 2>&1 | head -1

for pom in "${poms[@]}"; do
  core=$(dirname "$pom")
  echo "== $core"
  (cd "$core" && ./mvnw -B -ntp verify)
done
