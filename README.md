# PrimeWorldRTP

Custom RTP menu plugin for Paper 1.16.5 / Java 8.

## Commands
- `/rtp` — opens the RTP menu.

## Menu
- NEAR — compass, 100–300 blocks, 300-second cooldown.
- CLOSE — ender pearl, 500–1,500 blocks, 20-second cooldown.
- FAR — eye of ender, 3,000–10,000 blocks, 60-second cooldown.

Distances are measured from the player's current location. Cooldowns are separate for each mode and reset after a server restart.

## Configuration
Edit `plugins/PrimeWorldRTP/config.yml` and set `allowed-worlds` to the exact name of your main world. The default is `world`.

## Build
The included GitHub Actions workflow builds the JAR after the project files are committed to the `main` branch. Download it from the repository's Actions run → Artifacts.
