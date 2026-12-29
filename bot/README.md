# Autograd Bot (`bot/`)

**Autograd Bot**, Autograd Tetris'in oto-oyun motorudur. Bu modül hem oyunun kullandığı Kotlin/JVM kütüphanesi hem de aynı yapay zekâyı cihazsız test eden çevrimdışı bir simülatördür.

**Autograd Bot** is the auto-play engine of Autograd Tetris. This module is both the Kotlin/JVM library used by the game and an offline simulator that exercises the exact same AI without a device.

> İsim "Autograd" olsa da burada sinir ağı veya otomatik türev yoktur; deterministik bir sezgisel arama motoru vardır. / Despite the name, there is no neural network or automatic differentiation here — just a deterministic heuristic search engine.

---

## 🇹🇷 Türkçe

### Nasıl çalışır?

- **Sezgisel değerlendirme:** El-Tetris ağırlıklarıyla iniş yüksekliği, temizlenen satır sayısı, satır geçişleri, sütun geçişleri, delikler ve kuyu toplamları puanlanır. Amaç, tahtayı düz ve deliksiz tutmaktır.
- **2 adım ileriye bakış:** Mevcut parça ve sıradaki parça için olası tüm dönüş/konumlar denenir; HOLD kullanma seçeneği de değerlendirilir. Her turda en yüksek toplam puanlı yerleşim seçilir.
- **Bitmask tahta:** Her satır 10 bitlik bir `Int`'tir. Kopyalama, satır silme ve çakışma kontrolü çok hızlıdır.
- **SRS:** Dönüşler oyunla aynı duvar-tekmesi tablolarını kullanır.
- **Tek kaynak:** Oyun `implementation project(':bot')` ile bu modülü kullanır; simülatör de aynı `AutoPlayer.plan(...)` çağrısını yapar.

### API

```kotlin
val mv: AutoPlayer.Move? = AutoPlayer.plan(
    board = board,        // IntArray(20), satır başına 10 bit
    active = currentType, // 0=I, 1=O, 2=T, 3=S, 4=Z, 5=J, 6=L
    queue = nextQueue,    // sıradaki parçalar
    hold = holdType,      // -1 = boş
    canHold = canHold,
)
```

`Move` alanları: `useHold`, `rot`, `tx`, `full` (temizlenen satır sayısı), `landingY`, `drop` (düşüş mesafesi), `nb` (uygulama sonrası tahta). `AutoPlayer.spawnCollides(board, type)` doğma anında çakışma olup olmadığını söyler. Oyun bu planı alıp parçayı HOLD, döndürme, yatay hareket ve sert düşüşle uygular.

### Simülatör

```bash
./gradlew :bot:run --args="5000 4"
# PowerShell: .\gradlew.bat :bot:run --args="5000 4"
```

| Argüman | Varsayılan | Anlamı |
|---|---|---|
| 1. argüman | `5000` | Tohum başına parça sayısı |
| 2. argüman | `4` | Tohum sayısı |

Simülatör oyunla aynı 7-bag rastgeleleştiricisini ve puanlamayı kullanır: 100/300/500/800 × seviye satır puanı, sert düşüşte hücre başına 2 puan, seviye = satır / 10 + 1. Tohumlar deterministiktir (`java.util.Random`).

Örnek çıktı (2 tohum × 2.500 parça):

```text
Autograd Tetris bot - offline simulation
pieces/seed = 2500, seeds = 2
  seed  0:  OK   pieces=2500  lines=998  level=100  score=5944924
  seed  1:  OK   pieces=2500  lines=998  level=100  score=5887944
Summary: deaths=0/2  pieces=5000  lines=1996  avgScore=5916434  time=6.8s
```

### Doğrulama

- **16 tohum × 12.000 parça = 192.000 parça, 0 ölüm** (yerel simülasyon).
- Cihazda AUTO ∞ tek oyunda 0 ölümle 121.436.612 skora ulaştı; kayıtlı rekor 178.755.998.

## 🇬🇧 English

### How it works

- **Heuristic evaluation:** El-Tetris weights score landing height, cleared lines, row transitions, column transitions, holes and well sums. The goal is to keep the board flat and hole-free.
- **2-ply lookahead:** Every rotation/position of the current and next piece is tried, including the HOLD option. Each turn picks the placement with the best total score.
- **Bitmask board:** Each row is a 10-bit `Int`, making copies, row clearing and collision checks fast.
- **SRS:** Rotations use the same wall-kick tables as the game.
- **One source of truth:** The game depends on this module via `implementation project(':bot')`; the simulator calls the same `AutoPlayer.plan(...)`.

### API

```kotlin
val mv: AutoPlayer.Move? = AutoPlayer.plan(
    board = board,        // IntArray(20), 10 bits per row
    active = currentType, // 0=I, 1=O, 2=T, 3=S, 4=Z, 5=J, 6=L
    queue = nextQueue,    // upcoming pieces
    hold = holdType,      // -1 = empty
    canHold = canHold,
)
```

`Move` fields: `useHold`, `rot`, `tx`, `full` (rows cleared), `landingY`, `drop` (drop distance), `nb` (board after applying the move). `AutoPlayer.spawnCollides(board, type)` reports a spawn collision. The game takes this plan and applies HOLD, rotation, horizontal moves and the hard drop.

### Simulator

```bash
./gradlew :bot:run --args="5000 4"
# Windows PowerShell: .\gradlew.bat :bot:run --args="5000 4"
```

| Argument | Default | Meaning |
|---|---|---|
| 1st | `5000` | Pieces per seed |
| 2nd | `4` | Number of seeds |

The simulator uses the game's 7-bag randomizer and scoring: 100/300/500/800 × level per line clear, 2 points per cell for a hard drop, level = lines / 10 + 1. Seeds are deterministic (`java.util.Random`).

Sample output (2 seeds × 2,500 pieces):

```text
Autograd Tetris bot - offline simulation
pieces/seed = 2500, seeds = 2
  seed  0:  OK   pieces=2500  lines=998  level=100  score=5944924
  seed  1:  OK   pieces=2500  lines=998  level=100  score=5887944
Summary: deaths=0/2  pieces=5000  lines=1996  avgScore=5916434  time=6.8s
```

### Verification

- **16 seeds × 12,000 pieces = 192,000 pieces, 0 deaths** (local simulation).
- On-device AUTO ∞ reached a score of 121,436,612 in a single game with 0 deaths; stored best score is 178,755,998.

---

## Module layout

```text
bot/
├── build.gradle                         # kotlin("jvm") + application; mainClass = SimulatorKt
└── src/main/kotlin/com/goktug/tetris/bot/
    ├── AutoPlayer.kt                    # heuristic + 2-ply search + HOLD
    └── Simulator.kt                     # 7-bag simulation CLI
```

Full project documentation, screenshots, build instructions and license: [root README](../README.md).

**Kafamız güzelken, tamamen eğlencesine yapılmıştır.** 😄 / **Made completely for fun while we were feeling good.** 😄
