# CyrnaLogin

Premium-style authentication plugin for **Paper 26.3 / Java 25**.

## Build on Android with GitHub Actions

1. Create a GitHub repository named `CyrnaLogin`.
2. Upload the contents of this ZIP (not the ZIP itself) to the repository root.
3. Open **Actions** and enable workflows if GitHub asks.
4. Open **CyrnaLogin Build**, choose **Run workflow** (or push a commit).
5. Wait for the green build. Open the completed run and download the `CyrnaLogin` artifact.
6. The artifact contains `CyrnaLogin.jar`. Put it in the server's `plugins/` folder and restart.

## Requirements

- Java 25 runtime
- Paper 26.3
- Internet access during first Gradle dependency resolution

## Installation

1. Stop the server and back up the server.
2. Place `CyrnaLogin.jar` in `plugins/`.
3. Start the server once. Configuration is created in `plugins/CyrnaLogin/`.
4. Configure `config.yml`, `messages.yml`, `security.yml`, and `database.yml`.
5. Restart the server.

## Player commands

- `/register <password> <confirmPassword>`
- `/login <password>`
- `/changepassword <old> <new>`
- `/logout`
- `/unregister`

## Admin commands

- `/cyln login <player>`
- `/cyln logout <player>`
- `/cyln unregister <player>`
- `/cyln info <player>`
- `/cyln reload`
- `/cyln lock <player>`
- `/cyln unlock <player>`
- `/cyln sessions <player>`

Permissions: `cyrnalogin.admin` and `cyrnalogin.admin.<subcommand>`.

## Security and limitations

Passwords are stored as BCrypt hashes in a local SQLite database; SQL uses prepared statements and database work is asynchronous. Passwords are never written to configuration or logs. MiniMessage is used for configurable chat messages.

This initial release intentionally does **not** claim to implement 2FA, Discord webhooks, PlaceholderAPI, Vault, a GUI, scoreboard, IP reputation intelligence, backup/restore commands, or a persistent cross-restart session system. Those features need separate implementation and testing. The `lock` admin action currently kicks an online target; it is not a persistent manual account-ban system. Test on a staging server before production use.

The login timeout is measured from the player's ticks lived after joining. Offline account administration is not implemented. Configure your proxy/network correctly: UUID-based account identity assumes a consistent UUID source. Use a trusted proxy setup and never expose an insecure offline-mode backend to the public internet.
