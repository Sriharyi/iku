# Releasing a new version on GitHub

GitHub Actions builds, signs and publishes each version when its tag is pushed.

| Tag | What it publishes |
|---|---|
| `v1.1.0-beta.1` (has a dash) | A test app, marked Pre-release |
| `v1.1.0` (no dash) | The final app, signed with the developer's key |

## Once: add the signing secrets

In the repository, open **Settings > Secrets and variables > Actions** and add two repository secrets:

| Name | Value |
|---|---|
| `KEYSTORE_BASE64` | The key file as text. This copies it: `base64 -i ~/keys/iku-upload.jks \| pbcopy` |
| `KEYSTORE_PASSWORD` | The key's password |

To check them, open **Actions > Build > Run workflow**. That signs the app but publishes nothing.

GitHub never shows a secret again after saving it, so it is not a backup. Keep your own copy of the key and password.

## Every release

1. In `app/build.gradle.kts`, raise `versionCode` by 1 and set `versionName`, such as `1.1.0`. Phones refuse an update with a lower `versionCode`.
2. Commit and push, then push the matching tag:

```bash
git tag -a v1.1.0 -m "Iku 1.1.0" && git push origin v1.1.0
```

The release stops with an error if the tag and `versionName` differ, or if the key is not the one that signed 1.0.0.
