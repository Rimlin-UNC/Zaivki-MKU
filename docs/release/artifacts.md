# Артефакты сборки (`dist/`)

Сюда `scripts/build-apk.sh` и CI складывают готовые артефакты:

```
yamaster-<version>-debug.apk      debug-сборка (applicationId: com.yamaster.manager.debug)
yamaster-<version>-release.apk    release (R8, подпись release-ключом или debug)
yamaster-<version>-release.aab    bundle для Google Play
SHA256SUMS.txt                    контрольные суммы
```

Сами APK/AAB в git **не коммитятся** (см. `.gitignore`): они скачиваются из
GitHub Actions → Artifacts или из GitHub Release по тегу `vX.Y.Z`.

Сборка: `./scripts/build-apk.sh [--release [--signed]]` — см. `docs/02-build-local-and-ci.md`.

Каталог `dist/` создаётся скриптом автоматически; в git от него хранится только `.gitkeep`,
поэтому описание артефактов вынесено в этот файл (`docs/release/`).
