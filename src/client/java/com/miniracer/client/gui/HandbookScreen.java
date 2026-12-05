package com.miniracer.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Illustrated in-game MiniRacer Motorsport Handbook covering controls, simplified assembly,
 * tuning & wheelie physics, and Indoor/Outdoor tracks.
 */
public class HandbookScreen extends Screen {
    private record Chapter(String title, List<String> lines) {}

    private static final List<Chapter> CHAPTERS = List.of(
            new Chapter("1. Schnellstart & Steuerung", List.of(
                    "§eEinsteigen & Losfahren:",
                    "  • Fahrzeug aus dem Inventar auf den Boden setzen (Rechtsklick).",
                    "  • Mit leerer Hand auf das Fahrzeug klicken zum Einsteigen.",
                    "",
                    "§eFahrsteuerung:",
                    "  • §bW / S §f- Gas geben / Bremsen & Rueckwaerts",
                    "  • §bA / D §f- Lenken (auf Pitbikes lehnt sich Fahrer + Bike mit!)",
                    "  • §bLeertaste §f- Drift-Kupplung (Kart) / Wheelie-Kupplung (Pitbike)",
                    "  • §bR / F §f- Hoch- / Runterschalten (bei manueller Schaltung)",
                    "  • §bG §f- Zwischen Automatik & Manuell wechseln",
                    "  • §bK §f- Live-3D-Konfigurator direkt waehrend der Fahrt oeffnen",
                    "  • §bH §f- Anlasser / Sound-Check",
                    "",
                    "§eSchraubenschluessel:",
                    "  • Rechtsklick auf Fahrzeug: Konfigurator mit 3D-Vorschau oeffnen.",
                    "  • Shift + Rechtsklick: Fahrzeug mit allen Einstellungen einpacken."
            )),
            new Chapter("2. Bauen & Montagebank", List.of(
                    "§eZwei einfache Wege zum eigenen Fahrzeug:",
                    "  1. §aDirekt-Crafting: §fStarter-Kart oder Starter-Pitbike an jeder",
                    "     Werkbank craften und spaeter mit Schluessel oder Bank tunen.",
                    "  2. §aMontagebank: §f7 Einzelteile links einlegen & 'Zusammenbauen'.",
                    "     Im Kreativmodus geht auch 'Direkt erstellen' mit 1 Klick!",
                    "",
                    "§eUpgraden & Zerlegen:",
                    "  • Fahrzeug in den goldenen Fahrzeug-Slot legen + neue Teile",
                    "    links einsetzen -> 'Zusammenbauen / Updaten' tauscht sie aus!",
                    "  • 'Fahrzeug zerlegen' gibt alle 7 verbauten Module wieder zurueck.",
                    "",
                    "§eAlle 7 Module (Kart / Pitbike):",
                    "  • Chassis/Rahmen, Motor (4T & 2T), Reifen (Slick/Regen/MX/Drift),",
                    "  • Bremsen, Auspuff, Verkleidung/Aero, Antrieb/Fahrwerk."
            )),
            new Chapter("3. Tuning, Physik & Wheelies", List.of(
                    "§ePitbike Wheelies richtig fahren:",
                    "  • Halte §bLeertaste + W §fzum kontrollierten Anheben auf ~30°.",
                    "  • Dosierst du Gas, balancierst du den Wheelie; §bS §fsenkt sofort ab.",
                    "  • §cWichtig: §fWheelies erzeugen mehr Luftwiderstand und weniger",
                    "    Vortrieb! Auf Zeit bist du mit beiden Reifen auf dem Boden schneller.",
                    "",
                    "§eReifen & Untergrund:",
                    "  • Slicks kleben auf Asphalt/Epoxy; auf Dirt braucht das Pitbike",
                    "    MX-Stollenreifen. Regenreifen dominieren bei Naesse/Eis.",
                    "  • Optimale Reifentemperatur liegt bei §a75–95°C §f(Box kuelt ab).",
                    "",
                    "§e2-Takt vs. 4-Takt:",
                    "  • 4-Takter ziehen kraeftig von unten; 2-Takter (Rotax/KZ/85MX)",
                    "    explodieren erst im hohen Drehzahlband (Sound & Leistung!)."
            )),
            new Chapter("4. Strecken & Zeitmessung", List.of(
                    "§eIndoor Arena & Outdoor GP + MX Park:",
                    "  • Nutze die §bStrecken-Tools §foder folgende Befehle:",
                    "  • §a/miniracer kit §f- Komplettes Starter-Paket",
                    "  • §a/miniracer track indoor build §f| §atp §f| §arace [runden]",
                    "  • §a/miniracer track outdoor build §f| §atp §f| §arace [runden]",
                    "  • §a/miniracer leaderboard indoor|outdoor §f- Bestzeiten",
                    "",
                    "§eRennen & Zeitmessung:",
                    "  • Im Rennen zaehlen 5 rote Startlichter herunter -> Gruen = GO!",
                    "  • Alle 3 Sektoren (S1 -> S2 -> S3 -> Ziel) muessen sauber",
                    "    durchfahren werden. Streckenrekorde werden dauerhaft gespeichert!"
            ))
    );

    private final Screen parent;
    private int chapterIdx = 0;

    public HandbookScreen(Screen parent) {
        super(Component.literal("MiniRacer Motorsport-Handbuch"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int guiW = Math.min(420, this.width - 20);
        int guiH = Math.min(248, this.height - 18);
        int gx = (this.width - guiW) / 2;
        int gy = (this.height - guiH) / 2;

        String[] labels = {"1. Steuerung", "2. Bauen", "3. Physik", "4. Strecken"};
        int tabW = (guiW - 26) / 4;
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            addRenderableWidget(Button.builder(Component.literal(labels[i]), b -> {
                this.chapterIdx = idx;
                this.clearWidgets();
                init();
            }).bounds(gx + 10 + i * (tabW + 2), gy + 24, tabW, 18).build());
        }

        addRenderableWidget(Button.builder(Component.literal(parent != null ? "Zurueck" : "Schliessen"), b -> {
            if (parent != null) {
                Minecraft.getInstance().setScreenAndShow(parent);
            } else {
                this.onClose();
            }
        }).bounds(gx + guiW - 104, gy + guiH - 26, 94, 18).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui, int mouseX, int mouseY, float partialTick) {
        int guiW = Math.min(420, this.width - 20);
        int guiH = Math.min(248, this.height - 18);
        int gx = (this.width - guiW) / 2;
        int gy = (this.height - guiH) / 2;

        gui.fill(gx, gy, gx + guiW, gy + guiH, 0xF011161F);
        gui.outline(gx, gy, guiW, guiH, 0xFF42526B);

        gui.text(this.font, "MiniRacer Motorsport-Handbuch", gx + 10, gy + 8, 0xFFFFD166, true);

        // Active tab highlight line
        int tabW = (guiW - 26) / 4;
        int tx = gx + 10 + chapterIdx * (tabW + 2);
        gui.fill(tx, gy + 42, tx + tabW, gy + 44, 0xFF4CC9F0);

        super.extractRenderState(gui, mouseX, mouseY, partialTick);

        Chapter ch = CHAPTERS.get(chapterIdx);
        gui.fill(gx + 10, gy + 48, gx + guiW - 10, gy + guiH - 32, 0xBB161D29);
        gui.outline(gx + 10, gy + 48, guiW - 20, guiH - 80, 0xFF2B3648);

        gui.text(this.font, ch.title(), gx + 18, gy + 54, 0xFF4CC9F0, true);
        int ly = gy + 69;
        for (String line : ch.lines()) {
            if (!line.isEmpty()) {
                gui.text(this.font, line, gx + 18, ly, 0xFFE2E8F0, false);
            }
            ly += 10;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
