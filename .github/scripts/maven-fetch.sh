#!/usr/bin/env bash
# Downloads a Maven Central file, falling back to Google's Central mirror when
# repo1.maven.org rate-limits GitHub runners (HTTP 429), and checks its SHA-256.
# Usage: maven-fetch.sh <path under maven2/> <sha256> <destination>
set -euo pipefail
path=$1 sha256=$2 dest=$3
mirrors=(
  https://repo1.maven.org/maven2
  https://maven-central.storage-download.googleapis.com/maven2
)
mkdir -p "$(dirname "$dest")"
for round in 1 2 3; do
  for mirror in "${mirrors[@]}"; do
    if curl -fsSL --retry 2 --retry-delay 5 --retry-all-errors -o "$dest.part" "$mirror/$path"; then
      if echo "$sha256  $dest.part" | sha256sum -c --status; then
        mv "$dest.part" "$dest"
        echo "Fetched $path from $mirror"
        exit 0
      fi
      echo "::warning::$mirror/$path does not match the expected SHA-256; trying the next mirror"
    else
      echo "::warning::$mirror/$path failed; trying the next mirror"
    fi
    rm -f "$dest.part"
  done
  sleep $((round * 15))
done
echo "::error::Could not download $path from any mirror"
exit 1
