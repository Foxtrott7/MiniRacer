package com.miniracer.track;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java closed Catmull-Rom spline and smooth 0.5-block-slab track rasterizer.
 * Used by both IndoorTrackBuilder and OutdoorTrackBuilder and verified by automated tests.
 */
public final class TrackGeometry {
    private TrackGeometry() {}

    public record ControlPoint(double x, double y, double z, double halfWidth, boolean allowKerb) {
        public ControlPoint(double x, double y, double z, double halfWidth) {
            this(x, y, z, halfWidth, true);
        }
    }

    public record SplineSample(
            double x,
            double y,
            double z,
            double tx,
            double tz,
            double nx,
            double nz,
            double halfWidth,
            double curvature,
            double distance,
            boolean allowKerb
    ) {}

    public static final class TrackCell {
        public final int x;
        public final int z;
        public double y; // quantized to 0.5
        public double distFromCenter;
        public double halfWidth;
        public boolean isKerb;
        public boolean kerbSidePositive;
        public boolean allowKerb;
        public int sampleIndex;

        TrackCell(int x, int z, double y, double distFromCenter, double halfWidth, boolean isKerb, boolean kerbSidePositive, boolean allowKerb, int sampleIndex) {
            this.x = x;
            this.z = z;
            this.y = y;
            this.distFromCenter = distFromCenter;
            this.halfWidth = halfWidth;
            this.isKerb = isKerb;
            this.kerbSidePositive = kerbSidePositive;
            this.allowKerb = allowKerb;
            this.sampleIndex = sampleIndex;
        }
    }

    public static long key(int x, int z) {
        return (((long) x) << 32) | (z & 0xFFFFFFFFL);
    }

    public static List<SplineSample> sampleClosedSpline(List<ControlPoint> pts, int subdivisionsPerSegment) {
        int n = pts.size();
        List<SplineSample> raw = new ArrayList<>(n * subdivisionsPerSegment);
        double totalDist = 0.0;
        double prevX = pts.get(0).x();
        double prevZ = pts.get(0).z();

        for (int i = 0; i < n; i++) {
            ControlPoint p0 = pts.get((i - 1 + n) % n);
            ControlPoint p1 = pts.get(i);
            ControlPoint p2 = pts.get((i + 1) % n);
            ControlPoint p3 = pts.get((i + 2) % n);

            for (int s = 0; s < subdivisionsPerSegment; s++) {
                double t = (double) s / subdivisionsPerSegment;
                double x = catmull(p0.x(), p1.x(), p2.x(), p3.x(), t);
                double y = catmull(p0.y(), p1.y(), p2.y(), p3.y(), t);
                double z = catmull(p0.z(), p1.z(), p2.z(), p3.z(), t);
                double hw = catmull(p0.halfWidth(), p1.halfWidth(), p2.halfWidth(), p3.halfWidth(), t);

                double dx = catmullDeriv(p0.x(), p1.x(), p2.x(), p3.x(), t);
                double dz = catmullDeriv(p0.z(), p1.z(), p2.z(), p3.z(), t);
                double len = Math.hypot(dx, dz);
                double tx = len > 1e-6 ? dx / len : 1.0;
                double tz = len > 1e-6 ? dz / len : 0.0;
                double nx = -tz;
                double nz = tx;

                if (!raw.isEmpty()) {
                    totalDist += Math.hypot(x - prevX, z - prevZ);
                }
                prevX = x;
                prevZ = z;

                double ddx = catmullSecondDeriv(p0.x(), p1.x(), p2.x(), p3.x(), t);
                double ddz = catmullSecondDeriv(p0.z(), p1.z(), p2.z(), p3.z(), t);
                double curv = len > 1e-6 ? (dx * ddz - dz * ddx) / (len * len * len) : 0.0;

                raw.add(new SplineSample(x, y, z, tx, tz, nx, nz, Math.max(2.0, hw), curv, totalDist, p1.allowKerb() && p2.allowKerb()));
            }
        }
        return raw;
    }

    /**
     * Rasterizes a closed spline into quantized 0.5-block Y cells.
     * Note: If the track crosses over itself (overpass), higher cells win at the crossing
     * and the lower underpass is handled separately via a dedicated underpass layer or range.
     */
    public static Map<Long, TrackCell> rasterizeRoad(List<SplineSample> samples, int startIdx, int endIdx, boolean includeKerbs) {
        Map<Long, TrackCell> map = new HashMap<>();
        int n = samples.size();
        for (int idx = startIdx; idx < endIdx; idx++) {
            SplineSample sp = samples.get(((idx % n) + n) % n);
            double qy = Math.round(sp.y() * 2.0) / 2.0;
            int r = (int) Math.ceil(sp.halfWidth() + (includeKerbs ? 2.2 : 0.5));
            int cx = (int) Math.round(sp.x());
            int cz = (int) Math.round(sp.z());

            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    int gx = cx + dx;
                    int gz = cz + dz;
                    double rx = gx - sp.x();
                    double rz = gz - sp.z();
                    double along = Math.abs(rx * sp.tx() + rz * sp.tz());
                    if (along > 1.35) continue;

                    double signedLat = rx * sp.nx() + rz * sp.nz();
                    double latDist = Math.abs(signedLat);
                    boolean onRoad = latDist <= sp.halfWidth();
                    boolean onKerb = includeKerbs && !onRoad && latDist <= sp.halfWidth() + 1.15 && sp.allowKerb() && Math.abs(sp.curvature()) > 0.018;

                    if (onRoad || onKerb) {
                        long k = key(gx, gz);
                        TrackCell existing = map.get(k);
                        if (existing == null || latDist < existing.distFromCenter) {
                            map.put(k, new TrackCell(gx, gz, qy, latDist, sp.halfWidth(), onKerb, signedLat > 0, sp.allowKerb(), idx));
                        }
                    }
                }
            }
        }
        return map;
    }

    private static double catmull(double p0, double p1, double p2, double p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return 0.5 * ((2.0 * p1)
                + (-p0 + p2) * t
                + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2
                + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3);
    }

    private static double catmullDeriv(double p0, double p1, double p2, double p3, double t) {
        double t2 = t * t;
        return 0.5 * ((-p0 + p2)
                + 2.0 * (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t
                + 3.0 * (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t2);
    }

    private static double catmullSecondDeriv(double p0, double p1, double p2, double p3, double t) {
        return 0.5 * (2.0 * (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3)
                + 6.0 * (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t);
    }
}
