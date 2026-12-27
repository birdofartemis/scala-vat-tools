#!/usr/bin/env bash
# Writes the start of the release notes. GitHub adds the list of changes.
# Usage: scripts/release_notes.sh <image name> <version>
set -euo pipefail

image=$1
version=$2
docs=https://github.com/birdofartemis/scala-vat-tools/blob/v$version/docs/countries

echo "## Supported countries"
echo
for spec in specs/??.yaml; do
  country=$(basename "$spec" .yaml)
  echo "- [$country]($docs/$country.md)"
done
cat <<END

## Docker image

\`\`\`shell
docker run --rm --publish 8080:8080 $image:$version
\`\`\`

The attached jars are the Scala library, which is not on Maven Central yet.
END
