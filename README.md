# Neptun Projekte

Minecraft-Plugins (Paper 1.21) für den Neptun-SMP. Dieses Repository enthält 8 Maven-Projekte:

| Ordner | Plugin | Inhalt |
|---|---|---|
| `NeptunCore-1_0_0` | NeptunCore | All-in-One: Spawn/Homes/RTP, Worth/Sell/Shop, Auktionshaus, Trade, Social, Chat-Item, Nachrichten, Command-Whitelist, MiniSk |
| `NeptunChat` | NeptunChat | Spam-Limit und Wortfilter, alles im Menü `/nchat` einstellbar |
| `NeptunRules` | NeptunRules | Welt-Modi (Hardcore mit Wiederbelebung, Advancements, Gamerules), Owner-Schutz, einfache Regionen, alles per Menü (`/nrules`, `/nrg`) |
| `NeptunAccess` | NeptunAccess | Befehle pro Welt-Kategorie: alles aus, bis du ein Plugin im Menü erlaubst (`/naccess`) |
| `NeptunWorlds` | NeptunWorlds | Chat, Gamemode, OP, Neptuns und gesperrte Befehle pro Welt |
| `NeptunClans` | NeptunClans | Clan-System |
| `NeptunPets` | NeptunPets | Haustiere |
| `NeptuneCommandWhitelist-1_0_0` | NeptuneCommandWhitelist | Befehls-Whitelist pro LuckPerms-Rang |
| `NeptuneMessages-1_0_0` | NeptuneMessages | Farbige Server-Nachrichten (`/nm`) |
| `SimpleVerse0` | SimpleVerse | Welten-Teleport |
| `SimpleVerse3-1_0_0` | SimpleVerse3 | Kleines Welten-Plugin |

> Der Quellcode wurde aus den fertigen Jars **dekompiliert** (Vineflower 1.11.1). Kommentare und Originalformatierung fehlen.

## Bauen

Voraussetzung: **JDK 25** und **Maven**. (JDK 25 wird nur für NeptuneCommandWhitelist gebraucht, die anderen Module setzen selbst Java 21.)

```bash
./build.sh          # Linux / macOS
build.bat           # Windows
```

Oder direkt `mvn clean package`. Die fertigen Jars liegen danach in `dist/` und in `<Ordner>/target/`.

Ein einzelnes Plugin:

```bash
mvn -pl NeptunWorlds clean package
```

## GitHub

Bei jedem Push baut GitHub Actions (`.github/workflows/build.yml`) alle Plugins. Die Jars findest du unter **Actions → Lauf → Artifacts → neptun-plugins**.

Für ein Release:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Dann hängt GitHub alle Jars automatisch an ein Release.

## Hinweise

- Abhängigkeiten wie LuckPerms, Vault, PlayerPoints oder PlaceholderAPI sind auf dem Server optional/nötig je nach Plugin (siehe `plugin.yml` → `softdepend`).
- Bei `SimpleVerse0` und `SimpleVerse3` war keine `pom.xml` im Jar, sie wurde neu erzeugt. Fehlende Abhängigkeiten müssen ggf. ergänzt werden.

## Koth und PvP (Quellcode per GitHub holen)

`jars/KothPlugin19.jar` und `jars/PvpPlugin16.jar` liegen im Repo. Unter **Actions → Decompile jars → Run workflow**
erzeugt GitHub daraus den Quellcode (Artifact `decompiled-sources`). ExcellentCrates, TAB und WorldGuard sind
fremde Plugins und gehören nicht in dieses Repo.
