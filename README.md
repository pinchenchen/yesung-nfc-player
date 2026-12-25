# YESUNG NFC Player

極簡透明背景 Android App（Kotlin）＋ 單一根目錄 `links.json` 音樂資料庫。  
專為 **SUPER JUNIOR 藝聲（YESUNG）10 週年 9 張迷你 CD NFC 標籤** 打造，兼具「感應即播無畫面」、「內建 NFC 讀寫工具」與「App 內建線上更新」三大核心功能。

---

## 核心功能

### 1. 感應 NFC 全程透明背景播歌（無確認畫面）
- 由獨立的透明 Activity（`NfcDispatchActivity`，繼承 `Theme.Translucent.NoTitleBar`）處理 NFC 感應，關閉視窗動畫、`excludeFromRecents="true"`、`noHistory="true"`，並設定獨立 `taskAffinity=""`，確保感應播歌時**不會喚起主工具畫面**。
- 僅攔截指向本 Repo `raw.githubusercontent.com` 且結尾為 `links.json`（含 `/main/links.json` 與 `/refs/heads/main/links.json`）的 `NDEF_DISCOVERED` / `VIEW` Intent。
- 保留網址尾端 `#01`～`#09`（或自訂 `#key`）作為查詢鍵值，於抓取 `links.json` 時自動在原始網址後附加 `?t=<timestamp>` 與 `Cache-Control: no-cache` 避開 GitHub CDN 快取。
- 解析 JSON 取得對應 YouTube 網址後，立刻透過 `ACTION_VIEW` 啟動 YouTube 播放並呼叫 `finish()` 自動關閉自身。

### 2. 內建基本 NFC 標籤寫入／讀取工具
- **即時同步曲目清單**：開啟 App 時自動從 GitHub 抓取最新 `links.json`（亦可點「重新同步清單」手動更新），支援預設 `01`～`09` 專輯與「自訂編號（手動輸入 Key）」。
- **一鍵寫入 URL + AAR**：
  - 預設勾選「同時寫入 AAR（`com.pinchenchen.yesungnfc`）」，讓 Pixel 感應時直接啟動本 App，無須手動選擇開啟方式。
  - 寫入前即時預覽實際寫入的 Raw 網址、對應 YouTube 連結與預估 NDEF 位元組大小（含 AAR 約 123 bytes，NTAG213 / 215 / 216 皆相容）。
  - 同時支援已格式化標籤（`Ndef`）與全新空白標籤（`NdefFormatable`），寫入時自動檢查唯讀鎖定狀態與標籤最大容量，完成後提供震動回饋。
- **讀取 / 檢查標籤**：透過 `NfcAdapter.enableReaderMode` 讀取任一張 NFC 標籤的 Tag ID、技術規格、已用／上限容量（bytes）、鎖定狀態以及所有 NDEF 紀錄（URI、AAR、TEXT）。
- **快速試播與捷徑**：內建「試播此曲」按鈕直接開啟 YouTube 驗證歌曲，並提供快速前往 GitHub 編輯 `links.json` 的入口。

### 3. App 內建線上更新（GitHub Releases）
- **自動／手動檢查版本**：開啟 App 時自動於背景檢查（亦可點「檢查更新」手動觸發），透過 GitHub Releases API 比對本地版號與最新 Release Tag。
- **App 內下載並覆蓋安裝**：偵測到新版本時，可於 App 內直接下載最新 APK（附下載進度條與容量顯示），完成後透過 `FileProvider` 喚起 Android 系統安裝器原地更新；若尚未開啟「安裝未知應用程式」權限，會自動導向系統設定頁。
- **固定簽章與自動版號**：CI 使用存於 GitHub Repository Secrets 的固定發布金鑰簽章，並以 `github.run_number` 自動遞增 `versionCode` / `versionName`，確保未來每次更新皆可直接覆蓋安裝。

---

## App 資訊與安裝

- **Package Name（寫入 NFC AAR 用）**：`com.pinchenchen.yesungnfc`
- **支援環境**：Android 8.0+（`minSdk 26` / `targetSdk 35`，支援 Edge-to-Edge 系統列邊距適配）
- **最新 APK 下載**：前往 [Releases (Latest)](https://github.com/pinchenchen/yesung-nfc-player/releases/latest) 直接下載 `yesung-nfc-player.apk` 安裝（或於 Actions 頁面下載 `yesung-nfc-player-apk` Artifact）。
- **使用權限**：
  - `INTERNET`：抓取 `links.json`、檢查更新與下載新版 APK
  - `NFC`：感應播歌與讀寫 NFC 標籤
  - `VIBRATE`：NFC 讀寫完成時的震動回饋
  - `REQUEST_INSTALL_PACKAGES`：透過 App 內建更新安裝新版 APK

> **版本升級備註**：若手機曾安裝過 `v1.0.1`（早期臨時 debug 簽章版本），升級至 `v1.0.2` 以上前請先移除舊版再安裝一次；從 `v1.0.2` 起皆使用固定發布金鑰，日後即可直接於 App 內原地覆蓋更新。

---

## 9 張專輯 NFC 標籤對照表

| 編號 | 專輯與主打歌 | YouTube 連結 | 要寫入 NFC 的 GitHub Raw 網址（含 `#01`～`#09`） |
| :---: | :--- | :--- | :--- |
| **01** | 《Here I Am》 (2016) — 문 열어봐 (Here I am) | https://www.youtube.com/watch?v=SNVxS7DPADI | `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#01` |
| **02** | 《Spring Falling》 (2017) — 봄날의 소나기 (Paper Umbrella) | https://www.youtube.com/watch?v=sH0jdWpPv7o | `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#02` |
| **03** | 《Pink Magic》 (2019) — Pink Magic | https://www.youtube.com/watch?v=Tel9LEfAzwI | `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#03` |
| **04** | 《Beautiful Night》 (2021) — Beautiful Night | https://www.youtube.com/watch?v=lzTAdIAneKA | `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#04` |
| **05** | 《Sensory Flows》 (2023) — Small Things | https://www.youtube.com/watch?v=-g8BzILb4pM | `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#05` |
| **06** | 《Floral Sense》 (2023) — Floral Sense (Feat. 윈터 of aespa) | https://www.youtube.com/watch?v=dK7a9rDgU3g | `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#06` |
| **07** | 《Unfading Sense》 (2023) — Scented Things | https://www.youtube.com/watch?v=HaKvX3tZDHo | `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#07` |
| **08** | 《It's Complicated》 (2024) — It's Complicated | https://www.youtube.com/watch?v=VvRoUfd2F_o | `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#08` |
| **09** | 《Where We Are》 (2026) — Pedazos | https://www.youtube.com/watch?v=yhcmT6gd4kQ | `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#09` |

---

## 使用指南

### 1. 寫入 NFC 標籤（使用內建工具）
1. 安裝並從桌面開啟 **YESUNG NFC**，確認上方狀態列顯示「● NFC 已開啟」（若未開啟可直接點擊前往系統設定）。
2. 在「NFC 標籤寫入工具」下拉選單中選擇專輯編號（`01`～`09` 或自訂 Key），確認勾選 **同時寫入 AAR（`com.pinchenchen.yesungnfc`）**。
3. 點擊 **開始寫入 NFC 標籤**，待上方出現藍色感應提示條後，將 NFC 標籤貼近 Pixel 背面感應區即可完成寫入。
4. 若想確認標籤內容，點擊 **讀取 / 檢查標籤** 並感應標籤，即可查看寫入的 URI、AAR 與容量。

> 若習慣使用第三方工具（如 NFC Tools）手動寫入，請於同一張標籤依序加入 2 筆紀錄：  
> 1. **URL / URI**：填入上表對應編號的 GitHub Raw 網址（含 `#01`～`#09`）  
> 2. **Application（AAR）**：填入 `com.pinchenchen.yesungnfc`

### 2. 動態更換或新增歌曲
- 直接在 GitHub 編輯根目錄的 [`links.json`](./links.json)（格式為 `{"01": "YouTube網址", ...}`）並儲存。
- 由於 App 每次感應都會加上 `?t=` 時間戳記避開 CDN 快取，**修改後無須重新寫入 NFC 標籤，也無須重新安裝 App**，下次感應即刻生效。
- 若新增了 `"10"` 等新鍵值，只要開啟 App 點擊 **重新同步清單**（或選「自訂編號」輸入 `10`），即可直接寫入新標籤。

### 3. App 內檢查與安裝更新
1. 開啟 **YESUNG NFC**，拉至下方「App 更新與資料庫」區塊（開啟時會自動檢查一次，亦可點 **檢查更新**）。
2. 若有新版本，點擊 **下載並安裝**，等待進度條下載完成後依系統提示確認安裝即可。

---

## 專案結構與雲端自動打包

| 路徑 | 說明 |
| :--- | :--- |
| [`links.json`](./links.json) | 唯一音樂資料庫（Key `01`～`09` 對應官方 YouTube 網址） |
| [`NfcDispatchActivity.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/NfcDispatchActivity.kt) | 透明無畫面 NFC 攔截與 YouTube 自動跳轉核心 |
| [`MainActivity.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/MainActivity.kt) | 主工具介面（NFC 寫入／讀取、清單同步、版本檢查與更新） |
| [`NfcTagManager.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/NfcTagManager.kt) | NDEF URI + AAR 封裝、容量檢查、寫入與標籤解析模組 |
| [`AppUpdater.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/AppUpdater.kt) | GitHub Releases 版本比對、APK 下載與 `FileProvider` 安裝模組 |
| [`build-apk.yml`](./.github/workflows/build-apk.yml) | GitHub Actions：Push 至 `main` 自動簽章編譯 APK 並發佈至 Artifact 與 Release |
