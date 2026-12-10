# 🎓 KadUniversiti

A university card-collecting game with an AI-powered Q&A wrapper — built for the
Fundamentals of Programming (FOP) hackathon.

Open packs, collect **98 Malaysian university cards** across six rarities
(Common → Uncommon → Rare → Epic → Legendary → **Mythic**), view their full-art
cards with real campus photos, sell duplicates for coins, and chat with an
AI guide about every university you unlock.

## ✨ Features

- **Pack opening** — 10 cards per pack with a tap-to-flip reveal, NEW!/DUPLICATE
  badges, rarity pull toasts, and synthesized sound effects (Web Audio API, no files)
- **6 rarities** — Common (40%), Uncommon (27%), Rare (19%), Epic (10%),
  Legendary (3%), Mythic (1%) with rainbow animated Mythic cards
- **Full-art cards** — procedurally generated campus scenes, or real photos when
  available in `web/img/` (49 universities covered)
- **Collection** — sortable (rarity, duplicates, name, founding year), with sell
  pills on duplicates
- **Catalog** — every card in the game, grayed out until collected
- **AI chat wrapper** — ask any question about an unlocked university; answers come
  from Google Gemini (grounded with the card's facts), falling back to a built-in
  keyword guide when no API key is present
- **Coin economy** — 10,000 starting coins, +25 back per pack, +10 coins/minute
  passive income (capped at 12h offline), +2 per question asked, sell duplicates
  for rarity-based coins

## 🎮 Play

### Windows (easiest)
Double-click **`Play KadUniversiti.bat`** — it compiles the backend (first run only),
starts the server, and opens the game in your browser.

### Manual
```bash
cd unipacks
javac -encoding UTF-8 -d out server/*.java
java -cp out Main
```
Then open **http://localhost:8080**

### Requirements
- Java 17+ (tested on Temurin 17)
- Any modern browser

## 🤖 AI chat (optional)

The game works without it, but to enable Gemini-powered answers:

1. Get a free API key at [Google AI Studio](https://aistudio.google.com/apikey)
2. Open **`API_KEY_SETUP.txt`** in the game folder and paste your key where it
   says `<YOUR_KEY_HERE>` (you can add several keys — one per line — and the
   game rotates between them automatically)
3. Restart the game with `Play KadUniversiti.bat`

Advanced users can also use `gemini-api-key.txt` (one key per line), set the
`GEMINI_API_KEY` environment variable, or pass a key as the first program
argument. The server logs `Gemini AI chat: ENABLED` at startup when a key is found.

## 🔌 Share on your network

The server binds all interfaces, so friends on the same Wi-Fi can play at
`http://<your-ip>:8080` (find your IP with `ipconfig`). Each visitor gets their
own independent save. To accept inbound connections, allow port 8080 in Windows
Firewall (admin):

```
netsh advfirewall firewall add rule name="KadUniversiti 8080" dir=in action=allow protocol=TCP localport=8080
```

> ⚠️ Sharing on your LAN means other players use your Gemini key's quota.
> Remove keys from `API_KEY_SETUP.txt` to serve only the non-AI features.

## 🏗️ Architecture (FOP rules compliance)

Java-only backend, HTML/CSS/JS frontend, connected through a JSON HTTP API.
The backend follows the mandatory coding restrictions:

| Rule | Implementation |
|---|---|
| **No Java Collections** | All storage uses plain arrays with counter variables (`Universities.Uni[]` + `count`, parallel `String[] ids` + `int[] counts` per player) |
| **Inheritance & polymorphism** | Abstract `Pack` parent with `BasicPack`/`PremiumPack` subclasses overriding `cost()`/`premium()`/`label()`; polymorphic `rollPack()` |
| **Custom exceptions** | Abstract `GameException` parent with `InsufficientCoinsException`, `InvalidPackException`, `CannotSellLastCardException`, `InvalidQuestionException`, `UnknownUniversityException`, `InvalidPlayerException` — thrown by game logic, caught per HTTP handler |
| **File I/O** | Player state persists to text files in `unipacks-data/<playerId>.json` and reloads on restart |
| **AI feature** | Gemini (`gemini-3.8-flash`) answers questions grounded with each university's card facts; built-in keyword guide as fallback |

## 📁 Project structure

```
unipacks/
├── Play KadUniversiti.bat   ← one-click launcher
├── API_KEY_SETUP.txt        ← paste your Gemini key here (users edit this)
├── gemini-api-key.txt       ← optional extra keys, one per line (not committed)
├── web/
│   ├── index.html           ← entire frontend (UI, card art, sounds, logic)
│   └── img/                 ← university photos named <id>.jpg/png/webp/avif
├── server/
│   ├── Main.java            ← HTTP server + API endpoints
│   ├── Universities.java    ← 98-university dataset (plain array + counter)
│   ├── Pack.java            ← abstract pack hierarchy
│   ├── GameException.java   ← custom exception hierarchy
│   ├── GameService.java     ← drop rates, coin economy, card rolling
│   ├── PlayerStore.java     ← player save/load (parallel arrays, text files)
│   ├── ChatService.java     ← built-in keyword Q&A guide
│   ├── GeminiClient.java    ← Gemini AI integration
│   └── Json.java            ← minimal JSON helpers
├── out/                     ← compiled classes (generated)
└── unipacks-data/           ← player save files (generated)
```

### API endpoints

| Endpoint | Purpose |
|---|---|
| `GET /api/universities` | All 98 university cards |
| `POST /api/pack/open` | Open a pack (`{packId, playerId}`) |
| `GET /api/state?playerId=` | Player coins/collection |
| `POST /api/chat` | Ask a question (`{uniId, question, playerId}`) |
| `POST /api/sell` | Sell one duplicate (`{uniId, playerId}`) |
| `POST /api/reset` | Reset a player |

## 🎴 Adding university photos

Save an image as `web/img/<id>.<ext>` where `<id>` is the card's internal id
(e.g. `um.jpg`, `taylors.png`, `utp.webp`) — supported: jpg, jpeg, png, webp,
avif, gif. The card renderer picks photos up automatically on next page load;
cards without photos use the generated building art. The full id list is in
`server/Universities.java`.

## 📄 License

Built for educational purposes as a university coursework project.
