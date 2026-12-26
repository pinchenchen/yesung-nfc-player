# YESUNG NFC Player

極簡透明背景 Android App（Kotlin）＋ GitHub Pages 通用網頁播放器 ＋ 單一根目錄 `links.json` 音樂資料庫（支援 **YouTube** 與 **Spotify**）。  
專為 **SUPER JUNIOR 藝聲（YESUNG）10 週年 9 張迷你 CD NFC 標籤** 打造，同一張 NFC 標籤可同時兼顧「有裝 App」與「沒裝 App」兩種體驗：

| 手機狀態 | 感應 NFC 標籤後的行為 |
| :--- | :--- |
| **已安裝本 App（Android）** | 系統透過 `NDEF_DISCOVERED` 直接喚起透明無畫面 `NfcDispatchActivity` → 抓取最新 `links.json` → **自動播放 YouTube 或 Spotify（免點擊、無確認視窗）** |
| **未安裝本 App（Android / iPhone）** | 如一般 NFC 標籤開啟瀏覽器 → 載入 GitHub Pages 播放頁 → 動態讀取最新 `links.json` → **點擊播放按鈕即可前往 YouTube 或 Spotify 播放** |

> **關鍵設計**：NFC 標籤**只需寫入單一 GitHub Pages 網址（不要附加 AAR）**。若附加 AAR，未安裝本 App 的 Android 手機會被強制導向 Google Play 商店而無法開啟網頁；不附加 AAR 時，已安裝本 App 的手機仍會由 `NDEF_DISCOVERED` 直接攔截自動播放，未安裝的手機（含 iPhone）則自動改開網頁點擊播放。

---

## 核心功能

### 1. 感應 NFC 透明背景自動播歌（YouTube / Spotify）
- 由獨立透明 Activity（`NfcDispatchActivity`，繼承 `Theme.Translucent.NoTitleBar`，關閉視窗動畫、`excludeFromRecents="true"`、`noHistory="true"`、獨立 `taskAffinity=""`）處理感應，不會把主工具畫面帶到前景。
- 攔截 `https://pinchenchen.github.io/yesung-nfc-player/#01`～`#09`（同時向下相容舊版 `raw.githubusercontent.com/.../links.json#01`～`#09`）。
- 抓取 `links.json` 時自動加上 `?t=<timestamp>` 與 `Cache-Control: no-cache` 避開 GitHub CDN 快取。
- **雙平台播放支援**：
  - **YouTube / YouTube Music**：透過 `ACTION_VIEW` 直接開啟 App 自動播放。
  - **Spotify**（支援 `https://open.spotify.com/track/...`、`album`、`playlist` 或 `spotify:...` URI）：自動轉為 `spotify:<type>:<id>:play` 喚起 Spotify App 直接播放（若未安裝 Spotify 則自動退回網頁版連結）。
- 啟動播放後立即呼叫 `finish()` 自動關閉自身。

### 2. GitHub Pages 通用網頁播放器（無 App 手機適用）
- 網址：`https://pinchenchen.github.io/yesung-nfc-player/`
- 透過根目錄 [`index.html`](./index.html) 提供行動裝置友善播放頁：讀取網址 `#01`～`#09`（或 `?id=01`），即時從 GitHub 載入最新 `links.json`，自動辨識 YouTube／Spotify 並顯示封面縮圖與「點擊前往播放」按鈕；直接開啟首頁時亦會列出完整曲目清單。

### 3. 內建 NFC 標籤寫入／讀取工具
- 開啟桌面 **YESUNG NFC** 即可直接選取 `01`～`09`（或自訂 Key）一鍵寫入 GitHub Pages 網址（預設**不勾選 AAR**，每張標籤僅約 **50 bytes**，相容 NTAG213 / 215 / 216 等所有 NDEF 標籤）。
- 支援已格式化（`Ndef`）與全新空白標籤（`NdefFormatable`）、唯讀檢查、容量檢查、震動回饋，以及「讀取 / 檢查標籤」與「試播此曲」功能。

### 4. App 內建線上更新（GitHub Releases）
- 開啟時自動檢查、亦可手動點擊「檢查更新」，偵測到新版 APK 後可直接於 App 內下載並透過 `FileProvider` 喚起系統安裝器原地覆蓋升級（CI 採用固定發布簽章金鑰與自動遞增版號）。

---

## App 資訊與安裝

- **Package Name**：`com.pinchenchen.yesungnfc`
- **網頁版播放器（GitHub Pages）**：https://pinchenchen.github.io/yesung-nfc-player/
- **最新 APK 下載**：前往 [Releases (Latest)](https://github.com/pinchenchen/yesung-nfc-player/releases/latest) 下載 `yesung-nfc-player.apk`（若已安裝 `v1.0.2` 以上，直接於 App 內點「檢查更新 → 下載並安裝」即可自動升級）。
- **支援環境**：Android 8.0+（`minSdk 26` / `targetSdk 35`）

---

## 9 張專輯 NFC 標籤對照表

每張 NFC 標籤**只需寫入 1 筆 URL 紀錄（免 AAR）**：

| 編號 | 專輯與主打歌 | 目前 `links.json` 音樂連結 | 要寫入 NFC 的 GitHub 網址（含 `#01`～`#09`） |
| :---: | :--- | :--- | :--- |
| **01** | 《Here I Am》 (2016) — 문 열어봐 (Here I am) | https://www.youtube.com/watch?v=SNVxS7DPADI | `https://pinchenchen.github.io/yesung-nfc-player/#01` |
| **02** | 《Spring Falling》 (2017) — 봄날의 소나기 (Paper Umbrella) | https://www.youtube.com/watch?v=sH0jdWpPv7o | `https://pinchenchen.github.io/yesung-nfc-player/#02` |
| **03** | 《Pink Magic》 (2019) — Pink Magic | https://www.youtube.com/watch?v=Tel9LEfAzwI | `https://pinchenchen.github.io/yesung-nfc-player/#03` |
| **04** | 《Beautiful Night》 (2021) — Beautiful Night | https://www.youtube.com/watch?v=lzTAdIAneKA | `https://pinchenchen.github.io/yesung-nfc-player/#04` |
| **05** | 《Sensory Flows》 (2023) — Small Things | https://www.youtube.com/watch?v=-g8BzILb4pM | `https://pinchenchen.github.io/yesung-nfc-player/#05` |
| **06** | 《Floral Sense》 (2023) — Floral Sense (Feat. 윈터 of aespa) | https://www.youtube.com/watch?v=dK7a9rDgU3g | `https://pinchenchen.github.io/yesung-nfc-player/#06` |
| **07** | 《Unfading Sense》 (2023) — Scented Things | https://www.youtube.com/watch?v=HaKvX3tZDHo | `https://pinchenchen.github.io/yesung-nfc-player/#07` |
| **08** | 《It's Complicated》 (2024) — It's Complicated | https://www.youtube.com/watch?v=VvRoUfd2F_o | `https://pinchenchen.github.io/yesung-nfc-player/#08` |
| **09** | 《Where We Are》 (2026) — Pedazos | https://www.youtube.com/watch?v=yhcmT6gd4kQ | `https://pinchenchen.github.io/yesung-nfc-player/#09` |

---

## 更換為 YouTube 或 Spotify 連結的方式

直接編輯 GitHub 根目錄的 [`links.json`](./links.json)，將任一編號的網址換成 YouTube 或 Spotify 連結即可（**無須重新寫入 NFC 標籤，也無須更新 App**）：

```json
{
  "01": "https://www.youtube.com/watch?v=SNVxS7DPADI",
  "02": "https://open.spotify.com/track/你的Spotify曲目ID"
}
```

- 支援格式：YouTube（`youtube.com/watch?v=...`、`youtu.be/...`、`music.youtube.com/...`）與 Spotify（`open.spotify.com/track/...`、`album/...`、`playlist/...` 或 `spotify:track:...`）。

---

## 專案結構

| 路徑 | 說明 |
| :--- | :--- |
| [`links.json`](./links.json) | 唯一音樂資料庫（Key `01`～`09` 對應 YouTube 或 Spotify 連結） |
| [`index.html`](./index.html) | GitHub Pages 通用播放頁（供未安裝 App 的手機點擊播放） |
| [`NfcDispatchActivity.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/NfcDispatchActivity.kt) | 透明無畫面 NFC 攔截與 YouTube／Spotify 自動播放核心 |
| [`MainActivity.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/MainActivity.kt) | 主工具介面（NFC 寫入／讀取、清單同步、版本檢查與更新） |
| [`NfcTagManager.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/NfcTagManager.kt) | NDEF URI 封裝（可選 AAR）、容量檢查與標籤解析模組 |
| [`AppUpdater.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/AppUpdater.kt) | GitHub Releases 版本比對、APK 下載與 `FileProvider` 安裝模組 |
| [`build-apk.yml`](./.github/workflows/build-apk.yml) | GitHub Actions：Push 至 `main` 自動簽章編譯 APK 並發佈至 Artifact 與 Release |
