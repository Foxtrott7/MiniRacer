package com.miniracer.client.gui;

import com.miniracer.client.render.KartRenderState;
import com.miniracer.client.render.PitbikeRenderState;
import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleType;
import com.miniracer.registry.ModEntities;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Reusable live 3D rotating vehicle preview renderer for Configurator & Workbench screens.
 */
public final class VehiclePreviewWidget {
    private float yawDeg = 38.0f;
    private float pitchDeg = 14.0f;
    private boolean dragging = false;

    public void tickRotation() {
        if (!dragging) {
            yawDeg = (yawDeg + 0.9f) % 360.0f;
        }
    }

    public boolean contains(int x0, int y0, int x1, int y1, double mx, double my) {
        return mx >= x0 && mx <= x1 && my >= y0 && my <= y1;
    }

    public void setDragging(boolean dragging) {
        this.dragging = dragging;
    }

    public boolean isDragging() {
        return dragging;
    }

    public void drag(double dx, double dy) {
        this.yawDeg = (this.yawDeg - (float) dx * 1.6f) % 360.0f;
        this.pitchDeg = Math.clamp(this.pitchDeg + (float) dy * 0.8f, -10.0f, 45.0f);
    }

    public void render(GuiGraphicsExtractor gui, VehicleConfig cfg, int x0, int y0, int x1, int y1) {
        // Garage showcase frame with subtle grid floor
        gui.fill(x0, y0, x1, y1, 0xFF0E131B);
        gui.fill(x0 + 1, y1 - 24, x1 - 1, y1 - 1, 0xFF151C28);
        gui.outline(x0, y0, x1 - x0, y1 - y0, 0xFF39485E);

        EntityRenderState state;
        float scale;
        float yOffset;

        if (cfg.type() == VehicleType.KART) {
            KartRenderState ks = new KartRenderState();
            ks.entityType = ModEntities.KART;
            ks.boundingBoxWidth = 1.45f;
            ks.boundingBoxHeight = 0.72f;
            ks.lightCoords = 0x00F000F0;
            ks.yRot = yawDeg;
            ks.steeringAngle = 0.22f;
            ks.primaryColor = cfg.appearance().primaryColor();
            ks.secondaryColor = cfg.appearance().secondaryColor();
            ks.rimColor = cfg.appearance().rimColor();
            ks.bodywork = cfg.kartBodywork();
            ks.exhaust = cfg.kartExhaust();
            ks.engine = cfg.kartEngine();
            ks.headlightsOn = cfg.appearance().headlightsEnabled();
            state = ks;
            scale = Math.min((x1 - x0) * 0.28f, (y1 - y0) * 0.44f);
            yOffset = 0.08f;
        } else {
            PitbikeRenderState ps = new PitbikeRenderState();
            ps.entityType = ModEntities.PITBIKE;
            ps.boundingBoxWidth = 0.88f;
            ps.boundingBoxHeight = 1.08f;
            ps.lightCoords = 0x00F000F0;
            ps.yRot = yawDeg;
            ps.steeringAngle = 0.18f;
            ps.leanAngleDeg = 0f;
            ps.wheeliePitchDeg = 0f;
            ps.primaryColor = cfg.appearance().primaryColor();
            ps.secondaryColor = cfg.appearance().secondaryColor();
            ps.rimColor = cfg.appearance().rimColor();
            ps.bodywork = cfg.pitbikeBodywork();
            ps.suspension = cfg.pitbikeSuspension();
            ps.tires = cfg.pitbikeTires();
            ps.exhaust = cfg.pitbikeExhaust();
            ps.headlightsOn = cfg.appearance().headlightsEnabled();
            state = ps;
            scale = Math.min((x1 - x0) * 0.29f, (y1 - y0) * 0.45f);
            yOffset = -0.05f;
        }

        float pitchRad = (float) Math.toRadians(pitchDeg);
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI).rotateX(pitchRad);
        Quaternionf cam = new Quaternionf().rotateX(pitchRad);
        Vector3f translation = new Vector3f(0f, state.boundingBoxHeight * 0.5f + yOffset, 0f);

        gui.entity(state, scale, translation, pose, cam, x0 + 2, y0 + 2, x1 - 2, y1 - 2);
    }
}
