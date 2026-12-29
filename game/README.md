# Autograd Tetris — Android game (`game/`)

Bu klasör **Autograd Tetris**'in Android oyun modülüdür. Tam tanıtım, ekran görüntüleri, hız/dil seçenekleri ve lisans bilgisi için kök dizindeki [README](../README.md) dosyasına bakın.

This folder is the Android **game** module of Autograd Tetris. For the full showcase, screenshots, speed/language options and license, see the root [README](../README.md).

---

## 🇹🇷 Türkçe

- **Paket:** `com.goktug.tetris` · **minSdk:** 24 (Android 7.0) · **compileSdk / targetSdk:** 36
- **Dil:** Kotlin 2.0.21, tek Activity, SurfaceView + Canvas ile özel arayüz
- **Bağımlılık:** Yalnızca `:bot` modülü (AUTO oyuncusu) ve Kotlin stdlib
- **Özellikler:** 5 hız, TR/EN dil, AUTO ∞, SRS duvar tekmesi, 7-bag, HOLD, 3 sonraki parça, hayalet parça, kilit gecikmesi, kalıcı `Long` rekor, jestler, titreşim, uyarlanabilir simge

### Derle ve kur

```bash
./gradlew :game:assembleDebug
adb install -r game/build/outputs/apk/debug/game-debug.apk
adb shell am start -n com.goktug.tetris/.MainActivity
```

APK çıktısı: `game/build/outputs/apk/debug/game-debug.apk`

`local.properties` içinde `sdk.dir` (veya `ANDROID_HOME`) tanımlı olmalıdır. Bu dosya git'e dahil edilmez. Android Studio'da proje kökünü açıp `game` çalıştırma yapılandırmasını da kullanabilirsiniz.

### Oyun içi seçimler

- Üst paneldeki **`TR` / `EN`** düğmesi dili değiştirir.
- **`HIZ 1x`** düğmesi 5 seçenekli hız menüsünü açar ve oyunu duraklatır.
- Alt çubuktaki **`∞ AUTO`** düğmesi sonsuz oto-oyunu başlatır/durdurur.
- Seçimler `goktug_prefs` içinde (`lang`, `game_speed`, `high_score`) kalıcıdır.

Test bayrakları (`autoplay`, `endless`, `autotarget`, `speed`, `lang`) kök README'deki tabloda açıklanmıştır.

## 🇬🇧 English

- **Package:** `com.goktug.tetris` · **minSdk:** 24 (Android 7.0) · **compileSdk / targetSdk:** 36
- **Language:** Kotlin 2.0.21, single Activity, custom SurfaceView + Canvas UI
- **Dependency:** Only the `:bot` module (auto player) and Kotlin stdlib
- **Features:** 5 speeds, TR/EN language, AUTO ∞, SRS wall kicks, 7-bag, HOLD, 3-piece next preview, ghost piece, lock delay, persistent `Long` best score, gestures, haptics, adaptive icon

### Build and install

```bash
./gradlew :game:assembleDebug
adb install -r game/build/outputs/apk/debug/game-debug.apk
adb shell am start -n com.goktug.tetris/.MainActivity
```

APK output: `game/build/outputs/apk/debug/game-debug.apk`

`local.properties` must point to your SDK (`sdk.dir`, or set `ANDROID_HOME`). It is not tracked by git. You can also open the repository root in Android Studio and run the `game` configuration.

### In-game choices

- The **`TR` / `EN`** pill in the header switches the language.
- The **`SPD 1x`** pill opens the 5-option speed menu and pauses the game.
- The **`∞ AUTO`** button in the bottom bar starts/stops endless autoplay.
- Choices are persisted in `goktug_prefs` (`lang`, `game_speed`, `high_score`).

Launch extras (`autoplay`, `endless`, `autotarget`, `speed`, `lang`) are documented in the root README.
