# GuessArena – Multiplayer Number / Word Game (Java Swing + Sockets)

A server hosts the game; many clients compete in real time.
**Features:** game lobby + chat, up to 10 players, per-round timer, scores, live ranking,
multiple rounds, winner announcement, all-time hall of fame (saved to a file).

## Game modes
* **Guess the Number** – secret number 1–100, server answers "too high / too low".
* **Unscramble the Word** – letters are shuffled, type the real word.
First correct answer ends the round. Points = `50 + 3×secondsLeft − 5×(extra tries)` (min 10).

## Build the Windows installer (.exe)
1. Install **JDK 17+** (Adoptium) and **WiX Toolset 3.x**.
2. Double-click `build-windows.bat` → installer appears in `dist\GuessArena-1.0.0.exe`.
3. Install it, launch from the Start Menu / desktop shortcut (icon = GuessArena logo).
No WiX? Change `--type exe` to `--type app-image` in the .bat for a portable folder with `GuessArena.exe`.

## Run without installing (testing)
`./build.sh` (Linux/Mac/Git-Bash) compiles, runs the automated tests, builds `build/input/GuessArena.jar`.
`java -jar build/input/GuessArena.jar`

## Demo on two computers
1. Both PCs on the same Wi-Fi/LAN. Install and open GuessArena on both.
2. PC-1: **Host a Game → Start Server**. The window shows its IP (e.g. `192.168.1.20`) and port 5050.
   Allow Java/GuessArena through Windows Firewall (or add an inbound rule for TCP 5050).
3. PC-1 and PC-2: **Join a Game** → enter that IP, port 5050, a name.
4. PC-1: choose game/rounds/seconds → **Start Game**.
Only one computer? Run the app twice (or click *Join as Player* several times) and use `localhost`.

## Network protocol (TCP, one text line per message, fields split by `|`)
client→server `JOIN|name` `GUESS|text` `CHAT|text` `QUIT`
server→client `WELCOME` `LOBBY` `START` `ROUND` `TICK` `HINT` `ROUNDEND` `SCORES` `GAMEOVER` `CHAT` `INFO` `ERR`

## Java concepts used
OOP & interfaces (`GameServer.Listener`, `GameClient.Listener`), enums, inner classes · sockets (`ServerSocket`/`Socket`)
· multithreading (accept thread, one thread per player, `ScheduledExecutorService` timer, `synchronized`)
· collections (`Map`, `List`, `CopyOnWriteArrayList`, `Set`) · exception handling (bad input, port in use,
timeouts, dropped connections) · file handling (`leaderboard.csv`, optional `words.txt` in `~/.guessarena/`)
· Swing/AWT (`CardLayout`, `JTable`, custom painted buttons, `Graphics2D` logo).

## Error handling covered
Invalid name/port/IP · server unreachable or timeout · port already in use · duplicate name · lobby full ·
joining mid-game · non-numeric / out-of-range guesses · player disconnects mid-game · server shuts down.

## Make it yours (Independent Identity)
Rename the app (`APP` in the .bat, window titles), change colours in `Theme.java`, redraw the logo in `Logo.java`,
add words to `~/.guessarena/words.txt`.
