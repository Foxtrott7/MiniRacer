# MiniRacer — Projekt-Zusammenfassung & Architektur-Referenz

> Diese Datei dient als vollständiges Wissensdokument für den aktuellen Stand von **MiniRacer** (Minecraft `26.3` Fabric Mod), sodass in jedem neuen Chat oder von jedem Entwickler sofort alle Architekturdetails, Features, Befehle und technischen Eigenheiten abrufbar sind.

---

## 1. Projekt-Metadaten & Toolchain
- **Mod-ID:** `miniracer` (`src/main/resources/fabric.mod.json`)
- **Version:** `1.0.0`
- **Minecraft:** `26.3` (unobfuscated Mojang Mappings — kein Yarn / kein `remapJar`)
- **Fabric Loader:** `0.20.1` | **Fabric API:** `0.166.2+26.3` | **Fabric Loom:** `1.19.4`
- **Java:** `25` (`JDK 25.0.4`) | **Gradle:** `9.8.2`
- **Asset-Generator:** `tools/generate_assets.py` (Python + `numpy` + `PIL` + `ffmpeg`)
- **Fertige Mod-JAR:** `build/libs/miniracer-1.0.0.jar`

---

## 2. Implementierte Systeme & Pakete

### A. Modulare Konfiguration & Stats (`com.miniracer.config`)
- `VehicleType`: `KART`, `PITBIKE`.
- `KartParts`: 26 Module über 7 Slots — `ChassisType` (4), `EngineType` (4: 200cc 4T, 270cc 4T, 125cc 2T Rotax, 125cc 2T KZ Shifter), `TireType` (5: Slick Hart/Medium/Weich, Regen, Drift-Compound), `BrakeType` (3), `ExhaustType` (3), `BodyworkType` (3 inkl. Pro Aero Wing), `DrivetrainType` (4 inkl. 6-Gang Sequentiell).
- `PitbikeParts`: 25 Module über 7 Slots — `FrameType` (3), `EngineType` (6: 110cc–190cc 4T + 85cc 2T MX), `TireType` (4: Supermoto Slick, MX Stollen, Dual-Sport, Regen), `SuspensionType` (3), `BrakeType` (3), `ExhaustType` (3), `BodyworkType` (3).
- `VehicleTuning`: Fahrwerk-Härte, Bremsbalance, Diff/Drift-Balance, Lenk-Direktheit, Reifendruck (8–24 PSI), Übersetzung, Wheelie-Agilität, Automatik/Manuell (`autoShift`).
- `VehicleAppearance`: Primär-, Sekundär- und Felgenfarbe (RGB), Startnummer (`0–99`), LED-Scheinwerfer, Neon-Unterbodenbeleuchtung, eigener Fahrzeugname.
- `VehicleConfig` & `VehicleStats` & `VehiclePresets`: Vollständige `CODEC` + `STREAM_CODEC` Serialisierung, physikalische Stats-Berechnung und je 4 Kart- & Pitbike-Presets.

### B. Realistische Physik & Entities (`com.miniracer.physics`, `com.miniracer.entity`)
- `SurfaceType`: Grip, Rollwiderstand und Rauheit für `ASPHALT`, `INDOOR_EPOXY`, `KERB`, `PIT_LANE`, `DIRT_TRACK`, `GRASS_OFFROAD`, `GRAVEL_TRAP`, `WET_ICE`, `DEFAULT`.
- `VehiclePhysicsEngine`:
  - Trägheitsbasierte Welt-/Fahrzeugframe-Zerlegung (echter Zentrifugal-Schlupf beim Kurvenfahren & kontrollierten Driften mit `Space`).
  - 2-Takt-Leistungsband vs. drehmomentstarker 4-Takt, Drehzahlbegrenzer-Fehlzündungen, Reifentemperatur (`20°C–120°C`), Federweg-Kompression.
  - **Pitbike-Dynamik:** Kurven-Schräglage (`±38°`) und steuerbare Wheelies (`Space + W` hebt kontrolliert auf ~30°, `S` senkt ab). Wheelies haben realistischen Luftwiderstand & geringeren Vortrieb, sind also langsamer als beide Räder am Boden.
- `AbstractRacingVehicleEntity`, `KartEntity`, `PitbikeEntity`:
  - **Client-autoritative Steuerung (`isLocalInstanceAuthoritative()`):** Der fahrende Client rechnet die Physik ohne Latenz selbst, bewegt das Fahrzeug über `MoverType.SELF`, aktualisiert lokale Telemetrie und synct über `VehicleTelemetrySyncPayload` zum Server (für andere Spieler & Sound-Events).
  - Pitbike-Sitzpunkt verschiebt sich dynamisch mit der Kurvenneigung.

### C. Blöcke, Items, Werkbank & Handbuch (`com.miniracer.block`, `item`, `menu`, `registry`, `network`)
- **Blöcke (11):** `vehicle_workbench`, `racing_asphalt`, `indoor_epoxy_floor`, `kerb_red_white`, `kerb_blue_white`, `tire_barrier`, `start_finish_line`, `sector_checkpoint`, `start_light_gantry` (Stages 0–6 mit Licht), `pit_lane_floor`, `dirt_track_surface`.
- **Items (68 insgesamt):** `kart`, `pitbike`, `handbook`, `racing_wrench`, `indoor_track_tool`, `outdoor_track_tool`, 11 Block-Items und alle 51 modularen Teile (`VehiclePartItem`).
- **Montagebank (`VehicleWorkbenchMenu`):** Zusammenbauen aus 7 Teilen, Fahrzeug-Upgrade, komplettes Zerlegen in 7 Einzelteile und Kreativ-Sofortbau (`QUICK_BUILD`). Zusätzlich direkte Crafting-Rezepte für Starter-Kart, Starter-Pitbike und Handbuch.

### D. Komplett ausgebaute Indoor- & Outdoor-Strecken (`com.miniracer.track`, `command`)
- `IndoorTrackBuilder`: `114 x 86 x 17` geschlossene Halle mit Oberlichtern, Flutlichtern, Zuschauergalerie, Timing-Tower, 4 Boxengaragen mit Montagebänken, Startampel-Brücke und Epoxy-Kurs inkl. glatter `0.5`-Block-Überführung und Unterführung + 2 Karts & 2 Pitbikes.
- `OutdoorTrackBuilder`: `172 x 142` GP-Park mit überdachter Haupttribüne, Race-Control-Tower, 6-Bay-Paddock, Siegerehrungspodest, Flutlichtmasten, Kiesbetten, Asphalt-GP-Kurs mit 4,5-Block-Hügel und integrierter Pitbike-Dirt/MX-Strecke (Tabletop-Sprung & Whoops) + 3 Karts & 3 Pitbikes.
- `RaceController` & `TrackManager`: 5-Lichter-Startampel, Sektor-Anti-Cheat (`S1 -> S2 -> S3 -> Ziel`), Live-Delta und persistente Bestenlisten (`SavedDataType`).

### E. Client-Grafik, Rider-Leaning, Live-3D-Vorschau, HUD & Audio (`com.miniracer.client.*`)
- `KartModel` / `KartRenderer` & `PitbikeModel` / `PitbikeRenderer`: Korrigierte 2-Rad-Pitbike-Gabelgeometrie mit konzentrischen Felgen, drehenden Rädern, Lenkeinschlag, Verkleidungs-/Auspuffvarianten, RGB-Tinting und emissiven Scheinwerfern.
- `LivingEntityRendererMixin` (`src/main/resources/miniracer.client.mixins.json`): Neigt den Fahrer auf dem Pitbike synchron mit dem Bike (`leanDeg` & `wheelieDeg`).
- `VehiclePreviewWidget`: Live-3D-drehbare Fahrzeugvorschau (`GuiGraphicsExtractor.entity`) im redesigned `VehicleConfiguratorScreen` und `VehicleWorkbenchScreen` (inkl. Maus-Drag-Rotation).
- `HandbookScreen`: 4-Kapitel-Handbuch direkt über das Handbuch-Item oder den Button in Werkbank/Konfigurator aufrufbar.
- `VehicleSoundController`: 25 prozedurale `.ogg`-Sounds (12 nahtlose 3-Layer-Motorloops `Kart 4T/2T`, `Pitbike 4T/2T` + 13 Effekte).
- `RacingHudOverlay`: Drehzahlband, 8 Schalt-LEDs, `km/h`, Gang, Reifentemperatur, Untergrund, Drift/Wheelie-Badge, Runden- & Sektortimer + Startampel.

---

## 3. Wichtige Befehle & Steuerung
- **Build & Self-Tests:** `.\gradlew.bat build verifyMod --no-daemon`
- **Client direkt starten:** `.\gradlew.bat runClient`
- **Headless Server starten:** `.\gradlew.bat runServer`
- **In-Game Befehle:** `/miniracer kit`, `/miniracer track indoor|outdoor build|tp|race [laps]`, `/miniracer spawn kart|pitbike [preset]`, `/miniracer leaderboard indoor|outdoor`
- **Steuerung:** `W/S` Gas/Bremse, `A/D` Lenken, `Space` Drift/Wheelie-Kupplung, `R/F` Schalten, `G` Auto/Manuell, `K` Konfigurator, `H` Anlasser.

---

## 4. Aktueller Verifikations-Status
- `compileJava` & `compileClientJava` (Java 25, MC 26.3): **Grün**.
- `verifyMod` (Codecs, StreamCodecs, Physik inkl. Wheelie-Speed-Malus, Spline-Geometrie, Asset-/Recipe-/Lang-Check): **Grün**.
- Live Headless `runServer` Smoke-Test: **Grün** (0 Errors, Strecken gebaut & persistent gespeichert).
