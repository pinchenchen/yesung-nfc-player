# YESUNG NFC Player

極簡透明背景 Android App（Kotlin）＋ 單一 `links.json` 音樂資料庫。  
專為 **SUPER JUNIOR 藝聲（YESUNG）10 週年 9 張迷你 CD NFC 標籤** 設計：

- **感應即播（透明無畫面）**：手機直接感應已寫入的 NFC 標籤時，透過獨立透明 `NfcDispatchActivity` 背景抓取 GitHub 最新 `links.json`（加上 `?t=` 時間戳記避開 CDN 快取），立即以 `ACTION_VIEW` 跳轉 YouTube 播放並自動關閉自身，完全不彈出主畫面或確認視窗。
- **內建 NFC 寫入／讀取工具**：從桌面開啟 App 後，可直接挑選 `01`～`09` 專輯（或自訂 Key）一鍵寫入 GitHub Raw 網址與 AAR，也可讀取檢查任何 NFC 標籤內容與剩餘容量，免額外安裝第三方 NFC Tools。
- **App 內建更新**：自動或手動檢查本 Repo 的 GitHub Releases 最新版本，支援 App 內直接下載並呼叫系統安裝器原地覆蓋升級（使用固定發布簽章金鑰）。

## App 資訊

- **Package Name（寫入 NFC AAR 用）**：`com.pinchenchen.yesungnfc`
- **APK 下載**：前往本 Repo 的 [Releases (Latest)](https://github.com/pinchenchen/yesung-nfc-player/releases/latest) 直接下載 `yesung-nfc-player.apk` 安裝（或於 Actions Artifact 下載 `yesung-nfc-player-apk`）。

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

## 使用方式

### 1. 使用內建 NFC 寫入工具
1. 安裝並從桌面開啟 **YESUNG NFC**。
2. 在「NFC 標籤寫入工具」下拉選單中選擇專輯編號（`01`～`09` 或自訂編號），預設已勾選 **同時寫入 AAR（`com.pinchenchen.yesungnfc`）**。
3. 點擊 **開始寫入 NFC 標籤**，將空白或可覆寫的 NFC 標籤貼近 Pixel 背面感應區即可完成寫入。
4. 也可點擊 **讀取 / 檢查標籤** 驗證標籤內已寫入的網址、AAR 與容量。

### 2. App 內更新
1. 開啟 **YESUNG NFC**，於下方「App 更新與資料庫」區塊點擊 **檢查更新**（開啟時亦會自動檢查）。
2. 若 GitHub Releases 有新版本，點擊 **下載並安裝**；首次使用時依提示開啟「允許安裝未知應用程式」權限即可直接原地覆蓋更新。

> 日後若想更換任一張 NFC 標籤對應的歌曲，只需直接編輯 GitHub 根目錄的 [`links.json`](./links.json)，無須重新寫入 NFC 標籤，也無須重新安裝 App。
