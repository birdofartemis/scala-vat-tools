# Releasing

Pushing a version tag publishes everything. The
[Release workflow](.github/workflows/release.yml) then:

1. checks the tag and runs all the checks of a pull request;
2. publishes the Docker image for amd64 and arm64, with the exact version only;
3. starts the published image on both and calls every endpoint;
4. points `latest` and the short version, such as `0.1`, to it;
5. creates the GitHub release, with the changes and the library jars.

It stops at the first failure, so `latest` never points to an image that wasn't
checked.

## Set up, only once

1. Create an account on [Docker Hub](https://hub.docker.com/signup).
2. In Docker Hub, create a
   [personal access token](https://app.docker.com/settings/personal-access-tokens)
   with the permission **Read & Write**.
3. In this repository, open
   [Settings > Secrets and variables > Actions](https://github.com/birdofartemis/scala-vat-tools/settings/secrets/actions)
   and add:

   | Tab | Name | Value |
   | --- | --- | --- |
   | Secrets | `DOCKERHUB_TOKEN` | The token |
   | Variables | `DOCKERHUB_USERNAME` | Your Docker Hub user name |

Never write the token anywhere else.

## Release a version

The library and the image share one version number.

| Change | Example |
| --- | --- |
| New country, or something new such as an SDK | 0.1.0 to 0.2.0 |
| Fix to something that exists | 0.2.0 to 0.2.1 |
| Change that breaks existing users, after 1.0 | 1.4.0 to 2.0.0 |

Once the changes are merged:

```shell
git switch main
git pull
git tag v0.2.0
git push origin v0.2.0
```

Follow it in the
[Actions tab](https://github.com/birdofartemis/scala-vat-tools/actions/workflows/release.yml).

To rehearse, use a tag such as `v0.2.0-rc.1`. It publishes the image and marks
the release as a pre-release, but doesn't move `latest` or `0.2`.

## When something goes wrong

- **A step failed for an outside reason**, such as Docker Hub being down: use
  "Re-run failed jobs" in the Actions tab.
- **The code or the workflow is wrong, and there is no GitHub release yet**: fix
  it with a pull request, and release the next version, such as `v0.2.1`. Don't
  move a tag, because someone may already use its image.
- **A published release is broken**: fix it and release the next version. Until
  then, point `latest` back to the last good version, after `docker login`:

  ```shell
  docker buildx imagetools create \
    --tag <user name>/scala-vat-tools:latest <user name>/scala-vat-tools:0.1.0
  ```

  Do the same for the short version, such as `0.2`, if an earlier version of it
  works. Then write at the top of the broken release's notes which version to
  use instead.
