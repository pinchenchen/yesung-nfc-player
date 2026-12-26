# YESUNG NFC Player

極簡透明背景 Android App（Kotlin）＋ **Android Verified App Links** ＋ 單一 `links.json` 音樂資料庫（支援 **YouTube** 與 **Spotify**）。

## 架構說明（Android 17 QPR2+ Verified App Links）

所有 NFC 標籤僅寫入標準單一 NDEF HTTPS URI（**不使用自訂 MIME 或 AAR**）：
`https://pinchenchen.github.io/yesung-nfc-player/#01` ～ `#09`

| 手機狀態 | 感應 NFC 標籤後的行為 |
| :--- | :--- |
| **已安裝 App（Android 17 QPR2+ / 已更新 Play 系統）** | 透過 Android Verified App Links（`autoVerify="true"`）**免點擊直接啟動**透明背景 `NfcDispatchActivity` → 抓取最新 `links.json` → 自動透過 `ACTION_VIEW` 開啟 YouTube 或 Spotify 並關閉自身 |
| **未安裝 App（Android / iPhone）** | 點擊系統 NFC 通知後，[`index.html`](./index.html) 無畫面自動跳轉至 `links.json` 對應的 YouTube 或 Spotify 連結 |

---

## Android Verified App Links 網域驗證設定

請將以下 `assetlinks.json` 部署至根網域 **`https://pinchenchen.github.io/.well-known/assetlinks.json`**：

```json
[
  {
    "relation": [
      "delegate_permission/common.handle_all_urls"
    ],
    "target": {
      "namespace": "android_app",
      "package_name": "com.pinchenchen.yesungnfc",
      "sha256_cert_fingerprints": [
        "09:62:49:33:DF:1C:19:23:17:88:B6:25:14:36:80:88:38:19:9D:E8:B7:17:C9:49:07:35:0B:18:B3:A5:56:63"
      ]
    }
  }
]
```

### 部署步驟（GitHub Pages 根網域）
1. 在 GitHub 建立名為 **`pinchenchen.github.io`** 的 **Public** Repository（預設分支 `main`）。
2. 在該 Repo 根目錄新增空白檔案 **`.nojekyll`**（**必加**，否則 GitHub Pages 預設會略過 `.well-known` 隱藏資料夾導致 404）。
3. 在該 Repo 建立 **`.well-known/assetlinks.json`**，貼上上方 JSON 並 Commit。
4. 確認該 Repo 的 **Settings → Pages** 來源為 `main` 分支根目錄 `/`，等待部署完成後驗證：
   ```bash
   curl -i https://pinchenchen.github.io/.well-known/assetlinks.json
   ```
   確認回傳 **HTTP 200** 且 `Content-Type: application/json`。

### ADB 驗證 App Links 狀態
安裝最新版 APK 後，連接電腦執行：
```bash
adb shell pm verify-app-links --re-verify com.pinchenchen.yesungnfc
adb shell pm get-app-links com.pinchenchen.yesungnfc
```
確認輸出中顯示：`pinchenchen.github.io: verified`。

---

## App 資訊與 9 張專輯對照表

- **Package Name**：`com.pinchenchen.yesungnfc`
- **發布憑證 SHA-256**：`09:62:49:33:DF:1C:19:23:17:88:B6:25:14:36:80:88:38:19:9D:E8:B7:17:C9:49:07:35:0B:18:B3:A5:56:63`
- **APK 下載**：[Releases (Latest)](https://github.com/pinchenchen/yesung-nfc-player/releases/latest)（支援 App 內建檢查更新與直接下載安裝）
- **安全白名單**：僅允許跳轉 `youtube.com` / `www.youtube.com` / `m.youtube.com` / `youtu.be` / `music.youtube.com` / `open.spotify.com`（HTTPS）與 `spotify:` 媒體 URI，並具備雙來源快取避開（`?t=` + `no-cache`）與離線快取備援。

| 編號 | 專輯與主打歌 | 目前 `links.json` 連結 | NFC 寫入網址 |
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
