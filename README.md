<p align="center">
  <img src="screenshots/banner.png" alt="Autograd Tetris — Android game + autonomous bot" width="100%">
</p>

<h1 align="center">Autograd Tetris</h1>

<p align="center">
  <strong>Kafamız güzelken, tamamen eğlencesine yapılmıştır.</strong> 😄<br>
  <strong>Made completely for fun while we were feeling good.</strong> 😄
</p>

<p align="center">
  Aynı repoda iki ayrı modül: <code>game/</code> Android oyunu · <code>bot/</code> otonom Tetris botu<br>
  One repo, two separate modules: <code>game/</code> Android game · <code>bot/</code> autonomous Tetris bot
</p>

<p align="center">
  <a href="https://github.com/Edipcm-hash/Autograd-Tetris/releases/latest"><img src="https://img.shields.io/badge/APK-Releases-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Download APK from Releases"></a>
  <img src="https://img.shields.io/badge/Android-API%2024%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 24+">
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.0.21">
  <img src="https://img.shields.io/badge/dil%20%2F%20language-TR%20%7C%20EN-e30a17?style=flat-square" alt="TR / EN">
  <img src="https://img.shields.io/badge/license-MIT-blue?style=flat-square" alt="MIT License">
</p>

## 🎬 Yapım videosu / Making-of video

[![Autograd Tetris — 3 dakikalık yapım videosu](https://github.com/Edipcm-hash/Autograd-Tetris/releases/download/v1.0/video-thumbnail.png)](https://github.com/Edipcm-hash/Autograd-Tetris/releases/download/v1.0/Autograd-Tetris-Yapim-Videosu-1080p.mp4)

**TR:** Oyunun ve botun nasıl yapıldığını anlatan 3 dakikalık video: Türkçe seslendirme, gömülü Türkçe altyazı, gerçek ekran görüntüleri ve kod parçaları.  
[▶ Videoyu izle / indir — MP4, 1080p, 30 MB](https://github.com/Edipcm-hash/Autograd-Tetris/releases/download/v1.0/Autograd-Tetris-Yapim-Videosu-1080p.mp4) · [Altyazı (SRT)](https://github.com/Edipcm-hash/Autograd-Tetris/releases/download/v1.0/Autograd-Tetris-Yapim-Videosu.tr.srt)

**EN:** A 3-minute making-of with Turkish voice-over, burned-in Turkish subtitles, real screenshots and code snippets.  
[▶ Watch / download — MP4, 1080p, 30 MB](https://github.com/Edipcm-hash/Autograd-Tetris/releases/download/v1.0/Autograd-Tetris-Yapim-Videosu-1080p.mp4) · [Subtitles (SRT)](https://github.com/Edipcm-hash/Autograd-Tetris/releases/download/v1.0/Autograd-Tetris-Yapim-Videosu.tr.srt)

---

## 🇹🇷 Türkçe

### Nedir?

**Autograd Tetris**, aynı depoda iki ayrı parçadan oluşan bir hayran projesi:

- **`game/` — Android oyunu:** Kotlin ile yazılmış, tek Activity'li, arayüzünü kendisi çizen (SurfaceView + Canvas) tam bir Tetris oyunu. Paket adı `com.goktug.tetris`.
- **`bot/` — Autograd Bot:** Oyunun AUTO / AUTO ∞ modunu çalıştıran saf Kotlin/JVM kütüphanesi ve çevrimdışı simülatör. Oyun, `implementation project(':bot')` ile bu modülü kullanır; bot kodu oyunda kopyalanmaz, tek bir kaynaktan gelir.

> **İsim notu:** "Autograd" burada havalı durduğu için var. Bot öğrenen bir sinir ağı ya da otomatik türev kullanmıyor; El-Tetris tarzı düzeltilmiş bir sezgisel değerlendirme ve 2 adım ileriye bakışla çalışıyor. Yani içeride autograd yok, bolca eğlence var. 😄

### Oyun

- **5 hız seçeneği:** YAVAŞ (0.5x) · NORMAL (1x) · HIZLI (2x) · ÇOK HIZLI (3x) · TURBO (5x). Üst paneldeki `HIZ 1x` düğmesi menüyü açar ve oyunu duraklatır. Seçim hem parça düşüşünü hem de AUTO modunun temposunu etkiler; `game_speed` olarak kalıcı kaydedilir.
- **TR / EN dili:** Üst paneldeki `TR` / `EN` düğmesi dili anında değiştirir. Skor, rekor, seviye, satır, sonraki parça, hız menüsü, duraklatma, oyun sonu, ipuçları ve 7 alt butonun tamamı iki dilde. Seçim `lang` olarak kaydedilir.
- **AUTO ∞:** Alt çubuktaki 7. düğme (`∞ AUTO`) mevcut oyundan kesintisiz oto-oyun başlatır; tekrar dokununca bot durur ve kontrol size geçer. Aktifken buton vurgulanır, üst panelde `AUTO ∞` yazar. Bot herhangi bir anda tavan yaparsa yaklaşık 350 ms içinde yeni oyun açar, böylece gerçekten durmadan oynar.
- **Tetris mekanikleri:** SRS duvar tekmesi, 7-bag rastgeleleştirici, HOLD, 3 sonraki parça önizlemesi, hayalet parça, 480 ms kilit gecikmesi (15 yeniden deneme), seviye başına hızlanan yer çekimi, 100/300/500/800 × seviye satır puanı, yumuşak ve sert düşüş bonusları.
- **Skor taşmasına dayanıklı:** Skor ve rekor `Long`; eski `int` rekor otomatik taşınır. Çok uzun skorlarda yazı boyutu kendiliğinden küçülür. Rekor her 500 AUTO hamlesinde ve oyun sonunda/duraklatmada kaydedilir.
- **Dokunmatik + jestler:** 7 butonlu alt çubuk (SAKLA, SOL, DÖN, SAĞ, İN, BIRAK, AUTO), basılı tutunca tekrar, titreşim geri bildirimi, uyarlanabilir uygulama simgesi ve koyu tema.

#### Hız seçenekleri

| Seçenek (TR) | Option (EN) | Çarpan | Etki |
|---|---|:---:|---|
| **YAVAŞ** | SLOW | 0.5x | Yarı hız; rahat başlangıç |
| **NORMAL** | NORMAL | 1x | Varsayılan hız |
| **HIZLI** | FAST | 2x | 2 kat hızlı düşüş |
| **ÇOK HIZLI** | VERY FAST | 3x | 3 kat hızlı düşüş |
| **TURBO** | TURBO | 5x | 5 kat hızlı düşüş |

> İpucu: TURBO'da AUTO modu da hızlanır. Referans cihazda AUTO 1x'te yaklaşık 23 hamle/sn, 5x'te yaklaşık 85–90 hamle/sn hızında çalışıyor.

#### Kontroller

| Düğme (TR) | Button (EN) | İşlev |
|---|---|---|
| **SAKLA** | HOLD | Parçayı tut / tutulan parçayla değiştir (her parçada bir kez) |
| **SOL** | LEFT | Parçayı sola kaydır (basılı tutunca tekrarlar) |
| **DÖN** | ROTATE | Saat yönünde döndür (SRS duvar tekmesi) |
| **SAĞ** | RIGHT | Parçayı sağa kaydır (basılı tutunca tekrarlar) |
| **İN** | DOWN | Yumuşak iniş (basılı tutunca tekrarlar) |
| **BIRAK** | DROP | Sert düşüş |
| **∞ AUTO** | ∞ AUTO | Sonsuz oto-oyunu başlat / durdur |

Tahtada jestler: parmağı yatay sürükle → sağa/sola kaydır; aşağı sürükle → yumuşak iniş; kısa dokun → döndür; hızlı aşağı kaydır → sert düşüş. Oyun sonu veya duraklatma ekranına dokununca devam eder.

### Bot

**Autograd Bot**, oyunun AUTO / AUTO ∞ modunu çalıştıran motor. `bot/` modülü hem kütüphane hem komut satırı simülatörüdür; oyundan bağımsız olarak da derlenip çalıştırılabilir.

- **Değerlendirme:** El-Tetris'ten uyarlanmış düzeltilmiş sezgisel puanlama; iniş yüksekliği, temizlenen satırlar, satır/sütun geçişleri, delikler ve kuyu toplamları. Amaç, tahtayı düz ve deliksiz tutmak.
- **Arama:** 2 adım ileriye bakış (mevcut parça + sıradaki parça), HOLD seçeneğiyle birlikte. Her turda en iyi yerleşim seçilir.
- **Tahta gösterimi:** Satır başına 10 bitlik bitmask; hızlı kopyalama ve çakışma kontrolü.
- **Tek kaynak:** Oyun `:bot` modülünü kütüphane olarak kullanır. Simülatör de aynı `AutoPlayer.plan(...)` fonksiyonunu çağırır; yani test edilen bot, oyunda oynayan botun ta kendisidir.
- **Simülatör:** 7-bag ve oyunla aynı puanlama ile çalışır. Kullanım: `./gradlew :bot:run --args="5000 4"` → tohum başına 5.000 parça, 4 tohum. Ayrıntılar için [bot/README.md](bot/README.md).

**Doğrulanan sonuç:** 16 tohum × 12.000 parça = **192.000 parça, 0 ölüm**. Cihazda tek oyunda AUTO ∞ ile 121 milyonun üzerine çıkıldı; kayıtlı rekor 178.755.998. (Ayrıntılar aşağıdaki **Results / Sonuçlar** bölümünde.)

---

## 🇬🇧 English

### What is it?

**Autograd Tetris** is a fan project made of two separate parts in one repository:

- **`game/` — Android game:** A complete Tetris game written in Kotlin, with a single Activity and a custom-drawn SurfaceView + Canvas UI. Package name: `com.goktug.tetris`.
- **`bot/` — Autograd Bot:** A pure Kotlin/JVM library and an offline simulator that powers the game's AUTO / AUTO ∞ mode. The game depends on it via `implementation project(':bot')`; the bot is not copied into the game — there is one source of truth.

> **About the name:** "Autograd" is here because it sounds cool. The bot is not a neural network and does not use automatic differentiation; it uses a corrected El-Tetris-style heuristic evaluation with a 2-ply lookahead. So there is no autograd inside — just plenty of fun. 😄

### The game

- **5 speed options:** SLOW (0.5x) · NORMAL (1x) · FAST (2x) · VERY FAST (3x) · TURBO (5x). Tap the `SPD 1x` pill in the header to pause and open the menu. The selection scales both piece gravity and AUTO pacing, and is persisted as `game_speed`.
- **TR / EN language:** The `TR` / `EN` pill switches language instantly. Score, best score, level, lines, next queue, speed menu, pause, game over, hints and all seven bottom buttons are localized. The choice is persisted as `lang`.
- **AUTO ∞:** The 7th button (`∞ AUTO`) starts continuous autoplay from the current game; tap again and the bot stops and control returns to you. While active, the button is highlighted and the header shows `AUTO ∞`. If the bot ever tops out, a fresh game starts after about 350 ms, so it really keeps going.
- **Tetris mechanics:** SRS wall kicks, 7-bag randomizer, HOLD, 3-piece next preview, ghost piece, 480 ms lock delay (15 resets), gravity that increases with level, 100/300/500/800 × level line scoring, soft/hard drop bonuses.
- **Overflow-safe scoring:** Score and best score are `Long`; a legacy `int` best score migrates automatically. Long scores shrink to fit the header. The best score is committed every 500 AUTO moves and on game over/pause.
- **Touch + gestures:** 7-button control bar (HOLD, LEFT, ROTATE, RIGHT, DOWN, DROP, AUTO), hold-to-repeat, haptic feedback, adaptive app icon and a dark theme.

#### Speed options

| Option (EN) | Seçenek (TR) | Multiplier | Effect |
|---|---|:---:|---|
| **SLOW** | YAVAŞ | 0.5x | Half speed; a relaxed start |
| **NORMAL** | NORMAL | 1x | Default speed |
| **FAST** | HIZLI | 2x | 2× fall speed |
| **VERY FAST** | ÇOK HIZLI | 3x | 3× fall speed |
| **TURBO** | TURBO | 5x | 5× fall speed |

> Tip: AUTO speeds up too on TURBO. On the reference device, AUTO runs at roughly 23 moves/s at 1x and roughly 85–90 moves/s at 5x.

#### Controls

| Button (EN) | Düğme (TR) | Action |
|---|---|---|
| **HOLD** | SAKLA | Hold the current piece / swap with the held piece (once per piece) |
| **LEFT** | SOL | Move the piece left (hold to repeat) |
| **ROTATE** | DÖN | Rotate clockwise (SRS wall kicks) |
| **RIGHT** | SAĞ | Move the piece right (hold to repeat) |
| **DOWN** | İN | Soft drop (hold to repeat) |
| **DROP** | BIRAK | Hard drop |
| **∞ AUTO** | ∞ AUTO | Start / stop endless autoplay |

Board gestures: drag horizontally → move left/right; drag down → soft drop; tap → rotate; quick swipe down → hard drop. Tap the game over or pause overlay to continue.

### The bot

**Autograd Bot** is the engine behind AUTO / AUTO ∞. The `bot/` module is both a library and a command-line simulator; it can be built and run independently of the game.

- **Evaluation:** A corrected El-Tetris-style heuristic — landing height, lines cleared, row transitions, column transitions, holes and well sums — to keep the stack flat and hole-free.
- **Search:** 2-ply lookahead (current piece + next piece) with HOLD as an option. It picks the best placement each turn.
- **Board representation:** 10-bit row bitmasks for fast copying and collision checks.
- **One source of truth:** The game uses `:bot` as a library, and the simulator calls the very same `AutoPlayer.plan(...)` function. The bot you test is the bot that plays.
- **Simulator:** Uses the same 7-bag randomizer and scoring rules as the game. Usage: `./gradlew :bot:run --args="5000 4"` → 5,000 pieces per seed, 4 seeds. See [bot/README.md](bot/README.md) for details.

**Verified result:** 16 seeds × 12,000 pieces = **192,000 pieces, 0 deaths**. On-device, a single endless AUTO ∞ game passed 121 million; the stored best score is 178,755,998. (See the **Results / Sonuçlar** section below.)

---

## 📸 Gallery / Galeri

### TR / EN gameplay — Oyun ekranı

| Türkçe | English |
|:---:|:---:|
| <img src="screenshots/gameplay-tr.png" width="330" alt="Autograd Tetris gameplay in Turkish, NORMAL 1x"> | <img src="screenshots/gameplay-en.png" width="330" alt="Autograd Tetris gameplay in English, NORMAL 1x"> |
| SKOR / REKOR, TR/EN ve HIZ 1x düğmeleri; 7 butonlu alt çubuk. | SCORE / BEST, TR/EN and SPD 1x pills; 7-button control bar. |

### Speed menu — Oyun hızı menüsü

| Türkçe | English |
|:---:|:---:|
| <img src="screenshots/speed-menu-tr.png" width="330" alt="Turkish game speed menu with five options"> | <img src="screenshots/speed-menu-en.png" width="330" alt="English game speed menu with five options"> |
| YAVAŞ 0.5x · NORMAL 1x · HIZLI 2x · ÇOK HIZLI 3x · TURBO 5x | SLOW 0.5x · NORMAL 1x · FAST 2x · VERY FAST 3x · TURBO 5x |

### AUTO ∞ and game over — AUTO ∞ ve oyun sonu

| AUTO ∞ | Game over / Oyun sonu |
|:---:|:---:|
| <img src="screenshots/endless-auto.png" width="330" alt="Endless autoplay in progress with AUTO indicator highlighted"> | <img src="screenshots/gameover-tr.png" width="330" alt="Game over overlay in Turkish on the current UI"> |
| Bot tek oyunda 1.257.068 skorda; kayıtlı rekor 178.755.998, `AUTO ∞` ve vurgulu AUTO butonu görünüyor. | Güncel arayüzde oyun sonu katmanı (elle hızlı test). / Game over overlay on the current UI (quick manual test). |

<p align="center">
  <img src="screenshots/icon.png" width="96" alt="Autograd Tetris app icon"><br>
  <sub>Uygulama simgesi / App icon</sub>
</p>

---

## 🚀 Build & Run / Kurulum & Çalıştırma

### Requirements / Gereksinimler

- **JDK 17+** (tested with JDK 21)
- **Android SDK Platform 36** (`compileSdk 36`, `minSdk 24`) for the game
- `ANDROID_HOME` / `ANDROID_SDK_ROOT` defined, or a `local.properties` file with `sdk.dir=...` (ignored by git)
- The Gradle wrapper (8.14.3) downloads Gradle and dependencies on first run
- Android Studio is optional; the command line is enough

#### Android game / Android oyunu

```bash
./gradlew :game:assembleDebug
adb install -r game/build/outputs/apk/debug/game-debug.apk
adb shell am start -n com.goktug.tetris/.MainActivity
```

Windows PowerShell / CMD:

```powershell
.\gradlew.bat :game:assembleDebug
adb install -r game\build\outputs\apk\debug\game-debug.apk
adb shell am start -n com.goktug.tetris/.MainActivity
```

#### Bot simulator / Bot simülatörü

```bash
./gradlew :bot:run --args="5000 4"
```

Windows:

```powershell
.\gradlew.bat :bot:run --args="5000 4"
```

`5000 4` = 5,000 pieces per seed, 4 seeds. No Android device or emulator is needed for the bot.

### Ready-made APK / Hazır APK

Download from **[Releases](https://github.com/Edipcm-hash/Autograd-Tetris/releases/latest)** (the v1.0 asset is a debug-signed, sideloadable build). / **[Releases](https://github.com/Edipcm-hash/Autograd-Tetris/releases/latest)** sayfasından indirilebilir (v1.0, debug imzalı, doğrudan kurulabilir derleme).

### Optional launch extras / İsteğe bağlı başlatma bayrakları

Normalde her şey oyun içi düğmelerle yapılır. Test/otomasyon için `MainActivity` şu intent ekstralarını da kabul eder:

| Extra | Value / Değer | Description / Açıklama |
|---|---|---|
| `autoplay` | `--ez autoplay true` | Start the bot immediately (default target: 10,000,000) / Botu hemen başlatır (varsayılan hedef: 10.000.000) |
| `endless` | `--ez endless true` | With `autoplay`: endless AUTO ∞, target ignored / `autoplay` ile: sonsuz AUTO ∞, hedef yok sayılır |
| `autotarget` | `--ei autotarget 50000000` (or `--el`) | Target score for autoplay / oto-oyun hedef skoru |
| `speed` | `--ei speed 4` | `0`=0.5x, `1`=1x, `2`=2x, `3`=3x, `4`=5x |
| `lang` | `--es lang en` | `tr` or `en` / `tr` veya `en` |

```bash
adb shell am start -n com.goktug.tetris/.MainActivity --ez autoplay true --ez endless true --ei speed 4 --es lang en
```

> `endless` only has an effect together with `autoplay`; without `autoplay` the game starts normally. / `endless` yalnızca `autoplay` ile birlikte çalışır; `autoplay` yoksa oyun normal başlar.

---

## 📁 Repository Layout / Depo Yapısı

```text
Autograd-Tetris/
├── game/                       # Android game / Android oyunu
│   ├── README.md
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/goktug/tetris/
│       │   ├── GameView.kt     # game loop, rendering, input, TR/EN, speeds
│       │   └── MainActivity.kt # fullscreen host + intent extras
│       └── res/                # adaptive icon, colors, theme
├── bot/                        # Autograd Bot (standalone Kotlin/JVM module)
│   ├── README.md
│   ├── build.gradle
│   └── src/main/kotlin/com/goktug/tetris/bot/
│       ├── AutoPlayer.kt       # heuristic evaluation + 2-ply search + HOLD
│       └── Simulator.kt        # offline CLI simulator
├── screenshots/                # README visuals / README görselleri
├── build.gradle                # plugin versions
├── settings.gradle             # includes :game and :bot
├── gradle.properties
├── gradlew / gradlew.bat
├── LICENSE
└── README.md
```

`game/` is an Android application module; `bot/` is a Kotlin/JVM library with an `application` plugin for the simulator. The only build-time link is `game` → `bot`.

---

## 📊 Results / Sonuçlar

Tests were run on a real Android device (Pixel 10 Pro XL, Android 17) and with the standalone simulator. / Testler gerçek bir Android cihazda (Pixel 10 Pro XL, Android 17) ve bağımsız simülatörle yapıldı.

| Test | Result / Sonuç |
|---|---|
| Bot simulation — 16 seeds × 12,000 pieces | **192,000 pieces, 0 deaths**; avg score **132,860,384**, 263.2 s / **192.000 parça, 0 ölüm**; ort. **132.860.384**, 263,2 sn |
| 10M target run (device) | Target passed in **142 s**; the run ended at **10,021,622** / Hedef **142 sn**'de aşıldı; koşu **10.021.622** ile bitti |
| AUTO ∞ (device, single game) | Screen: **1,257,068**; long run reached **121,436,612**; `games=1` (0 deaths) / Ekran: **1.257.068**; uzun koşu **121.436.612**'ye ulaştı; `games=1` (0 ölüm) |
| Stored high score / Kayıtlı rekor | **178,755,998** (`Long`, device) |
| AUTO pace / AUTO temposu | ≈ 23 moves/s at 1x · ≈ 85–90 moves/s at 5x |

The rebuilt repo was also installed on the device: AUTO started and stopped correctly from the separate `:bot` module, with no crash. / Yeniden yapılandırılmış depo da cihaza kuruldu: AUTO, ayrı `:bot` modülünden doğru şekilde başlayıp durdu, çökme olmadı.

---

## ⚖️ License & Disclaimer / Lisans & Sorumluluk Reddi

Kod **MIT** lisanslıdır — ayrıntılar için [LICENSE](LICENSE).

Bu proje **hayran projesidir**; Tetris Holding veya herhangi bir hak sahibiyle bağlantılı değildir. "Tetris" adı ve ilgili markalar ilgili hak sahiplerine aittir. Ticari bir ürün değildir; tamamen eğlence ve öğrenme amacıyla yapılmıştır. Tetris'in ticari bir klonunu yayınlamak istiyorsanız kendi hukuki ve marka kontrolünüzü yapmalısınız.

The code is licensed under the **MIT** license — see [LICENSE](LICENSE).

This is an unofficial **fan project**, not affiliated with Tetris Holding or any rights holder. "Tetris" and related marks belong to their respective owners. It is not a commercial product; it was built purely for fun and learning. If you plan to publish a commercial Tetris clone, do your own legal and trademark review.

**Credits / Emeği geçenler:** Code, design and bot by **Edip** ([@Edipcm-hash](https://github.com/Edipcm-hash)). The heuristic is inspired by El-Tetris / Pierre Dellacherie's evaluation ideas; this implementation is written from scratch and extended with 2-ply lookahead and HOLD.

<p align="center">
  <strong>Kafamız güzelken, tamamen eğlencesine yapılmıştır.</strong> 😄<br>
  <strong>Made completely for fun while we were feeling good.</strong> 😄<br>
  <sub>Beğendiyseniz bir yıldız bırakın; bot da mutlu olur. ⭐ / If you like it, leave a star — the bot will be happy too. ⭐</sub>
</p>
