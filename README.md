# YESUNG NFC Player

極簡透明背景 Android App（Kotlin）＋ 單一 `links.json` 音樂資料庫。  
專為 **SUPER JUNIOR 藝聲（YESUNG）10 週年 9 張迷你 CD NFC 標籤** 設計：手機感應 NFC 後，背景直接抓取 GitHub 上最新的 `links.json`（自動加上 `?t=` 時間戳記避開 GitHub CDN 快取），立即透過 `ACTION_VIEW` 跳轉至 YouTube 播放並自動關閉自身，全程無畫面、無確認視窗。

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

## NFC 標籤寫入方式（以 NFC Tools 為例）

為每一張 NFC 標籤寫入以下 **2 筆紀錄（Records）**：
1. **URL / URI**：填入上表對應編號的 GitHub Raw 網址（例如 `https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json#01`）。
2. **Application（AAR / Android Application Record）**：填入 `com.pinchenchen.yesungnfc`。

> 日後若想更換任一張 NFC 標籤對應的歌曲，只需直接編輯 GitHub 根目錄的 [`links.json`](./links.json)，無須重新寫入 NFC 標籤，也無須重新安裝 App。
