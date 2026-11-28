# Как собрать APK

## Автоматически (GitHub Actions) — рекомендую

1. Ветка `arena/285a0a26-keyboard-m3` уже сохранена в этом репозитории.
2. **Actions** → **Build APK** → **Run workflow** → ветка `arena/285a0a26-keyboard-m3` → **Run workflow**.
3. Когда сборка закончится, внизу страницы запуска будет артефакт
   **ExpressiveKeyboard-debug-apk** (и `-release-apk`) — это и есть APK.

Что делает сборка: ставит JDK 17 и NDK (quickjs собирается через ndkBuild),
прогоняет `testDebugUnitTest`, затем `assembleDebug` и `assembleRelease`.

Если `Build APK` не появляется в списке: **Settings → Actions → General →
Actions permissions → Allow all actions**, затем открой вкладку Actions ещё раз.

## Локально (на своём компьютере)

```bash
git clone https://github.com/Inkflow-Gab/Keyboard-M3.git
cd Keyboard-M3 && git checkout arena/285a0a26-keyboard-m3
# JDK 17 + Android SDK (compileSdk 35) + NDK 28.2.13676358
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Для подписи релиза — `local.properties` (в git не попадает):

```properties
RELEASE_STORE_FILE=signing/release.jks
RELEASE_STORE_PASSWORD=…
RELEASE_KEY_ALIAS=…
RELEASE_KEY_PASSWORD=…
```

Без него релиз подписывается отладочным ключом.
