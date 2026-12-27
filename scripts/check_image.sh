#!/usr/bin/env bash
# Starts the Docker image, calls every endpoint and stops it.
# Usage: scripts/check_image.sh <image>
set -euo pipefail

image=$1
container=$(docker run --detach --publish 127.0.0.1::8080 "$image")
trap 'docker logs "$container"; docker rm --force "$container" >/dev/null' EXIT

url="http://$(docker port "$container" 8080/tcp)"
call() { curl --silent --show-error --fail-with-body "$@"; echo; }

curl --silent --fail --retry 30 --retry-delay 1 --retry-all-errors \
  --output /dev/null "$url/health"

call "$url/health"
call "$url/v1/validate/PT299999998" | grep '"valid":true'
call "$url/v1/validate/PT299999999" | grep '"valid":false'
call "$url/v1/generate" --json '{"country":"PT","seed":42}' | grep '"numbers"'
call "$url/v1/countries" | grep --only-matching '"country":"PT"'
call "$url/openapi.yaml" | diff - <(cat openapi.yaml; echo)

user=$(docker exec "$container" id -u)
if [ "$user" = 0 ]; then
  echo "The service must not run as root"
  exit 1
fi

docker stop --timeout 10 "$container" >/dev/null
code=$(docker inspect --format '{{.State.ExitCode}}' "$container")
echo "Stopped with exit code $code"
[ "$code" != 137 ] # 137 means that it didn't stop when asked
