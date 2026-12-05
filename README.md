# MiniRacer (Minecraft 26.3 Fabric Mod)

Ein vollständiger Kart- und Pitbike-Motorsport-Mod für **Minecraft Java Edition 26.3 (Fabric)** mit modularem Zusammenbau, Live-3D-Vorschau im Konfigurator, Handbuch, realistischer Fahrphysik (inkl. Fahrer-Schräglage & kontrollierbaren Wheelies), mehrstufigem Motorensound und zwei komplett ausgebauten Rennstrecken (Indoor & Outdoor GP + MX).

---

## Features

### 1. Einfacher Bau, Montagebank & Live-3D-Konfigurator
- **Drei Wege zum Fahrzeug:**
  1. **Direkt-Crafting:** Starter-Kart oder Starter-Pitbike an der Werkbank craften und danach beliebig umbauen.
  2. **Montagebank (`vehicle_workbench`):** 7 Einzelteile einsetzen -> *Bauen / Updaten* oder fertige Fahrzeuge wieder in alle 7 Teile zerlegen. Im Kreativmodus gibt es zudem *Kreativ-Erstellen* mit 1 Klick.
  3. **Live-3D-Konfigurator (`K` im Fahrzeug oder Rechtsklick mit Schraubenschlüssel):** Zeigt eine **drehbare 3D-Live-Vorschau** deines Karts/Pitbikes direkt beim Wechseln von Teilen, Lackfarben, Anbauteilen und Tuning!
- **In-Game Motorsport-Handbuch (`handbook`):** Erklärt Steuerung, Zusammenbau, Wheelies, Tuning und Rennstrecken direkt im Spiel (auch per Button aus Werkbank & Konfigurator erreichbar).
- **Module:**
  - **Kart (26 Teile):** 4 Chassis, 4 Motoren (200cc 4T, 270cc 4T, 125cc 2T Rotax, 125cc 2T KZ Shifter), 5 Reifentypen, 3 Bremsen, 3 Auspuffanlagen, 3 Aero-Bodykits (inkl. Heckflügel), 4 Antriebe (inkl. 6-Gang Sequentiell).
  - **Pitbike (25 Teile):** 3 Rahmen, 6 Motoren (110cc–190cc 4T + 85cc 2T MX), 4 Reifentypen (Supermoto Slick / MX Stollen / Dual-Sport / Regen), 3 Fahrwerke, 3 Bremsen, 3 Auspuffanlagen, 3 Kits.

### 2. Realistische Physik, Fahrer-Schräglage & Multi-Layer-Sound
- **Client-autoritative Fahrphysik ohne Latenz:** 2-Takt-Leistungsband vs. 4-Takt-Drehmoment, Drehzahlbegrenzer, Reifentemperatur (`20°C–120°C`), Untergrund-Grip (Asphalt, Epoxy, Kerbs, Boxengasse, Dirt-Track, Wiese, Kiesbett, Eis), kontrolliertes Driften.
- **Pitbike-Kurvenneigung & Wheelies:** Fahrer und Pitbike legen sich gemeinsam in jede Kurve (`±38°`). Mit `Leertaste + W` ziehst du kontrollierbare Wheelies (~30° Balancepunkt, `S` senkt ab) — realistischerweise mit höherem Luftwiderstand und weniger Vortrieb, sodass sauberes Fahren auf zwei Rädern schneller bleibt!
- **Dynamischer Sound:** 25 prozedural synthetisierte `.ogg`-Sounds (4 eigene 3-Layer-Motorprofile `Kart 4T/2T` & `Pitbike 4T/2T`, Schaltklacken, Fehlzündungen, Reifenquietschen, Dirt-Skid, Federungs-Landung, Startampel).

### 3. Zwei komplett ausgebaute Rennstrecken + Zeitmessung
- **MiniRacer Indoor Arena (`114 x 86 x 17` Blöcke):** Geschlossene Halle mit Oberlichtern, LED-Flutlichtern, Zuschauergalerie, Timing-Tower, 4 Boxengaragen mit Montagebänken, Startampel-Brücke und Epoxy-Kurs samt 4-Block-Überführung & Unterführung.
- **MiniRacer Outdoor GP & MX Park (`172 x 142` Blöcke):** Überdachte Haupttribüne, Race-Control-Tower, 6-Bay-Paddock, Siegerehrungspodest, Flutlichtmasten, Kiesbetten, Asphalt-GP-Kurs mit 4,5-Block-Hügel und integrierter Pitbike-Dirt/MX-Strecke (Tabletop-Sprung & Whoops).
- **Zeitmessung & Rennen:** 5-Lichter-Startampel, Sektor-Anti-Cheat (`S1 -> S2 -> S3 -> Ziel`), Live-Delta und persistente Bestenliste.

---

## Steuerung / Controls
- `W` / `S`: Gas / Bremse & Rückwärts
- `A` / `D`: Lenken
- `Space`: Drift-Kupplung (Kart) / Wheelie-Kupplung (Pitbike)
- `R` / `F`: Hoch- / Runterschalten (im manuellen Modus)
- `G`: Automatik ↔ Manuelle Schaltung
- `K`: Live-3D-Konfigurator öffnen
- `H`: Anlasser / Sound-Check
- **Schraubenschlüssel:** Rechtsklick auf Fahrzeug = Konfigurator öffnen | `Shift + Rechtsklick` = Fahrzeug einpacken

## Befehle / Commands
- `/miniracer kit` — Starter-Kit (Handbuch, Schlüssel, Montagebank, Strecken-Tools, Kart & Pitbike)
- `/miniracer track indoor build` | `tp` | `race [runden]`
- `/miniracer track outdoor build` | `tp` | `race [runden]`
- `/miniracer spawn kart [preset]` | `/miniracer spawn pitbike [preset]`
- `/miniracer leaderboard <indoor|outdoor>`

## Installation & Entwicklung
1. Benötigt **Minecraft 26.3**, **Fabric Loader 0.20.1+**, **Fabric API 0.166.2+26.3+** und **Java 25**.
2. Mod-JAR: `build/libs/miniracer-1.0.0.jar` in `%APPDATA%\.minecraft\mods\` kopieren (oder im Projekt `.\gradlew.bat runClient` starten).
3. Bauen & Testen:
   ```powershell
   .\gradlew.bat build verifyMod --no-daemon
   ```
4. Vollständige Architektur- & Projektübersicht: siehe [PROJECT_SUMMARY.md](PROJECT_SUMMARY.md).
