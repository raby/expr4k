# Publishing expr4k to Maven Central

The build is configured to publish to **Maven Central via the Sonatype Central Portal** using the
[`com.vanniktech.maven.publish`](https://vanniktech.github.io/gradle-maven-publish-plugin/) plugin.
The configuration lives in [`build.gradle.kts`](build.gradle.kts) (`mavenPublishing { … }`). Releases
publish from CI when a version tag is pushed (below); publishing from a laptop still works as a
fallback.

## One-time setup

1. **Sonatype Central account** — sign up at <https://central.sonatype.com/>.
2. **Verify the namespace** — register and verify `com.digitalbluebird` as a namespace (a DNS TXT
   record on `digitalbluebird.com` proves ownership). Central Portal will not accept artifacts under
   an unverified namespace.
3. **Generate a user token** — in the Central Portal account settings, generate a token; it gives a
   username and password used below (not the login password).
4. **GPG signing key** — create a key (`gpg --gen-key`), publish the public half to a keyserver
   (`gpg --keyserver keyserver.ubuntu.com --send-keys <KEYID>`), and note the key id and passphrase.
   Central Portal requires every artifact to be signed.

## Credentials

Put these in `~/.gradle/gradle.properties` (never in the repo):

```properties
mavenCentralUsername=<central-portal-token-username>
mavenCentralPassword=<central-portal-token-password>

signing.keyId=<last 8 chars of the GPG key id>
signing.password=<GPG key passphrase>
signing.secretKeyRingFile=/Users/<you>/.gnupg/secring.gpg
# (or use the in-memory form: signingInMemoryKey / signingInMemoryKeyPassword)
```

## Releasing from CI (the normal route)

Pushing a version tag runs [`.github/workflows/release.yml`](.github/workflows/release.yml): it checks
the tag matches the version in `build.gradle.kts` and that `CHANGELOG.md` has an entry for it, builds
and tests, signs and publishes to Maven Central, then creates a GitHub Release with that CHANGELOG
entry as its notes. A version already on Maven Central is skipped, so re-running is safe.

**One-time:** add four repository secrets (Settings → Secrets and variables → Actions), the same
values as the credentials below:

| Secret | Value |
|---|---|
| `MAVEN_CENTRAL_USERNAME` | the Central Portal user token's username |
| `MAVEN_CENTRAL_PASSWORD` | the Central Portal user token's password |
| `SIGNING_KEY` | the private key, ASCII-armoured: the whole output of `gpg --export-secret-keys --armor <KEYID>` |
| `SIGNING_KEY_PASSWORD` | that key's passphrase |

With the GitHub CLI, from the repo: `gpg --export-secret-keys --armor <KEYID> | gh secret set SIGNING_KEY`,
and `gh secret set <NAME>` (it prompts) for the other three.

**Each release:**

1. Set the version off `-SNAPSHOT` in `build.gradle.kts` (e.g. `0.2.0`), move `CHANGELOG.md`'s
   **Unreleased** entries into a dated `## [0.2.0] - YYYY-MM-DD` section, and commit.
2. Tag that commit and push the tag: `git tag v0.2.0 && git push origin v0.2.0`.
3. Bump to the next `-SNAPSHOT` and commit.

## Publishing from a laptop (fallback)

Central Portal accepts **releases only**, so first bump the version off `-SNAPSHOT` in
`build.gradle.kts` (e.g. `0.1.0`), then:

```bash
./gradlew publishAndReleaseToMavenCentral --no-configuration-cache
```

That builds, signs, and uploads all three publications (`kotlinMultiplatform`, `jvm`, `js`) and
releases them. To upload but review in the portal before releasing manually, use
`./gradlew publishToMavenCentral` instead.

Move the `CHANGELOG.md` entries from **Unreleased** into a dated version section first. After a
successful release, tag it and push the tag (`git tag v0.1.0 && git push origin v0.1.0`): the
release workflow then skips publishing and only creates the GitHub Release. Wait until the version
shows on Maven Central first (it can take half an hour), or the workflow will try to publish it
again and fail. Then bump the version to the next `-SNAPSHOT`.

## Sanity checks that need no credentials

```bash
./gradlew publishToMavenLocal              # needs signing keys; publishes to ~/.m2
./gradlew generatePomFileForJvmPublication # writes the POM, no signing, no upload
```
