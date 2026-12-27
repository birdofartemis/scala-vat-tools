#!/usr/bin/env bash
# Builds the Docker image for amd64 and arm64, and publishes it.
# Needs `sbt server/stage` and `docker login` first.
# Usage: scripts/publish_image.sh <image name> <version>
set -euo pipefail

image=$1
version=$2

docker buildx create --name release >/dev/null
trap 'docker buildx rm release >/dev/null' EXIT

docker buildx build . \
  --builder release \
  --platform linux/amd64,linux/arm64 \
  --label org.opencontainers.image.title=scala-vat-tools \
  --label org.opencontainers.image.version="$version" \
  --label org.opencontainers.image.licenses=Apache-2.0 \
  --label org.opencontainers.image.source=https://github.com/birdofartemis/scala-vat-tools \
  --tag "$image:$version" \
  --push
