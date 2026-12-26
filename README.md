# YESUNG NFC Player

極簡透明背景 Android App（Kotlin）＋ 單一 `links.json` 音樂資料庫（支援 **YouTube** 與 **Spotify**）。

## 運作模式說明

| 寫入格式 | 有安裝 App 的手機 | 未安裝 App 的手機（Android / iPhone） |
| :--- | :--- | :--- |
| **通用網址（預設）**<br>`https://pinchenchen.github.io/yesung-nfc-player/#01` | Android ≤ 15 免點擊直接播；Android 16/17 因系統強制對 `https://` NFC 顯示一次「開啟連結」通知，點擊後直接播 | 感應後點系統通知，[`index.html`](./index.html) 無畫面秒跳轉，**直接開啟 YouTube 或 Spotify** |
| **免點擊專用（MIME）**<br>`application/vnd.yesungnfc` | **Android 17（Pixel 11 Pro）亦完全免通知、免點擊直接透明播放** | 無法感應（Android / iOS 原生只讀第 1 筆網址紀錄） |

> 說明：自 Android 16/17 起，Google 規定凡是第一筆紀錄為 `http://` / `https://` 的 NFC 標籤皆會觸發系統連結通知（詳見 Android 官方 NFC 文件）；因此若需要「未裝 App 也能感應」請用預設通用網址，若只需要「Pixel 11 Pro 完全免點擊」則勾選 App 內的「免點擊專用格式」。

---

## 功能清單

1. **透明背景自動播放（[`NfcDispatchActivity.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/NfcDispatchActivity.kt)）**：
   - 使用 `Theme.Translucent.NoTitleBar` 與獨立 `taskAffinity=""`，動態抓取 `links.json?t=<timestamp>` 避開 CDN 快取。
   - 支援 YouTube（`ACTION_VIEW`）與 Spotify（優先以 `spotify:<type>:<id>:play` 喚起 Spotify App 自動播放），啟動後立即 `finish()`。
2. **無畫面秒跳轉（[`index.html`](./index.html)）**：
   - 僅 26 行純跳轉腳本，供未安裝 App 的手機點擊 NFC 通知後直接跳轉至 `links.json` 內的 YouTube 或 Spotify 連結，無多餘網頁按鈕。
3. **內建 NFC 寫入／讀取工具（[`MainActivity.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/MainActivity.kt) / [`NfcTagManager.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/NfcTagManager.kt)）**：
   - 自動同步 `links.json`、支援 `01`～`09` 或自訂 Key、可切換通用網址／免點擊專用 MIME、支援 `Ndef` 與 `NdefFormatable` 寫入及標籤內容讀取。
4. **App 內建更新（[`AppUpdater.kt`](./app/src/main/java/com/pinchenchen/yesungnfc/AppUpdater.kt)）**：
   - 自動／手動檢查 GitHub Releases 最新版本，App 內下載 APK 並透過 `FileProvider` 直接覆蓋更新。

---

## App 資訊與 9 張專輯對照表

- **Package Name**：`com.pinchenchen.yesungnfc`
- **APK 下載**：[Releases (Latest)](https://github.com/pinchenchen/yesung-nfc-player/releases/latest)（`v1.0.2` 以上可於 App 內直接檢查並更新）

| 編號 | 專輯與主打歌 | 目前 `links.json` 連結 | 通用模式 NFC 網址 |
| :---: | :--- | :--- | :--- |
| **01** | 《Here I Am》(2016) — 문 열어봐 (Here I am) | https://www.youtube.com/watch?v=SNVxS7DPADI | `https://pinchenchen.github.io/yesung-nfc-player/#01` |
| **02** | 《Spring Falling》(2017) — 봄날의 소나기 (Paper Umbrella) | https://www.youtube.com/watch?v=sH0jdWpPv7o | `https://pinchenchen.github.io/yesung-nfc-player/#02` |
| **03** | 《Pink Magic》(2019) — Pink Magic | https://www.youtube.com/watch?v=Tel9LEfAzwI | `https://pinchenchen.github.io/yesung-nfc-player/#03` |
| **04** | 《Beautiful Night》(2021) — Beautiful Night | https://www.youtube.com/watch?v=lzTAdIAneKA | `https://pinchenchen.github.io/yesung-nfc-player/#04` |
| **05** | 《Sensory Flows》(2023) — Small Things | https://www.youtube.com/watch?v=-g8BzILb4pM | `https://pinchenchen.github.io/yesung-nfc-player/#05` |
| **06** | 《Floral Sense》(2023) — Floral Sense (Feat. 윈터 of aespa) | https://www.youtube.com/watch?v=dK7a9rDgU3g | `https://pinchenchen.github.io/yesung-nfc-player/#06` |
| **07** | 《Unfading Sense》(2023) — Scented Things | https://www.youtube.com/watch?v=HaKvX3tZDHo | `https://pinchenchen.github.io/yesung-nfc-player/#07` |
| **08** | 《It's Complicated》(2024) — It's Complicated | https://www.youtube.com/watch?v=VvRoUfd2F_o | `https://pinchenchen.github.io/yesung-nfc-player/#08` |
| **09** | 《Where We Are》(2026) — Pedazos | https://www.youtube.com/watch?v=yhcmT6gd4kQ | `https://pinchenchen.github.io/yesung-nfc-player/#09` |

> 更換為 YouTube 或 Spotify 連結只需直接修改根目錄 [`links.json`](./links.json)，無須重寫 NFC 標籤。
