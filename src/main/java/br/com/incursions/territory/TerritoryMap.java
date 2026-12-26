package br.com.incursions.territory;

import java.util.List;

/**
 * 6. Geração de territórios: células de Voronoi distorcidas por ruído.
 * Lido pelas threads de geração, por isso o estado é um snapshot imutável.
 */
public final class TerritoryMap {
    public record Zone(int inner, int outer, int reality) {}
    private record Snapshot(long seed, int size, int radius, List<Zone> zones) {}
    public record Column(boolean land, Territory territory, int height, double edge, boolean seam) {}

    private static volatile Snapshot state = new Snapshot(0, 384, 2304, List.of());

    public static void publish(long seed, int size, int radius, List<Zone> zones) {
        state = new Snapshot(seed, size, radius, List.copyOf(zones));
    }

    public static void reset() {
        state = new Snapshot(0, 384, 2304, List.of());
    }

    public static long seed() {
        return state.seed;
    }

    public static Column column(int x, int z) {
        Snapshot s = state;
        boolean land = Math.hypot(x, z) <= s.radius;
        for (Zone zone : s.zones) {
            double d = Math.hypot(x, z);
            land |= d >= zone.inner && d <= zone.outer;
        }
        double wx = x + s.size / 2.0 + (noise(s.seed + 1, x / 90.0, z / 90.0) - 0.5) * 80;
        double wz = z + s.size / 2.0 + (noise(s.seed + 2, x / 90.0, z / 90.0) - 0.5) * 80;
        int cx = (int) Math.floor(wx / s.size), cz = (int) Math.floor(wz / s.size);

        double[] dist = new double[9];
        Territory[] types = new Territory[9];
        int best = 0;
        for (int i = 0; i < 9; i++) {
            int gx = cx + i % 3 - 1, gz = cz + i / 3 - 1;
            double sx = (gx + 0.25 + 0.5 * unit(s.seed + 3, gx, gz)) * s.size;
            double sz = (gz + 0.25 + 0.5 * unit(s.seed + 4, gx, gz)) * s.size;
            dist[i] = Math.hypot(wx - sx, wz - sz);
            types[i] = typeOf(s, gx, gz);
            if (dist[i] < dist[best]) best = i;
        }
        double second = Double.MAX_VALUE;
        int other = best;
        double sum = 0, total = 0, mountains = 0;
        double blend = Math.min(48, s.size / 8.0);
        double detail = fbm(s.seed + 5, x / 110.0, z / 110.0) * 2 - 1;
        for (int i = 0; i < 9; i++) {
            if (i != best && dist[i] < second) {
                second = dist[i];
                other = i;
            }
            double w = Math.max(0, dist[best] + blend - dist[i]);
            w *= w;
            sum += w * (types[i].base + types[i].amplitude * detail);
            total += w;
            if (!flat(types[i])) mountains += w;
        }
        double height = sum / total;
        // Cadeia de montanhas única, que atravessa as fronteiras entre as Terras
        double ridge = 1 - Math.abs(noise(s.seed + 6, x / 600.0, z / 600.0) * 2 - 1);
        if (ridge > 0.88) {
            // Peso suave: a cordilheira desce gradualmente perto de oceanos e cidades
            double fade = Math.min(1, Math.max(0, (Math.hypot(x, z) - 160) / 160));
            height += (ridge - 0.88) / 0.12 * 55 * (0.6 + fbm(s.seed + 7, x / 40.0, z / 40.0) * 0.8)
                    * (mountains / total) * fade;
        }
        double edge = (second - dist[best]) / 2;
        boolean seam = types[best].earth != types[other].earth && edge < 2.5;
        return new Column(land, types[best], (int) height, edge, seam);
    }

    private static boolean flat(Territory t) {
        return t == Territory.OCEAN || t == Territory.METROPOLIS_A || t == Territory.METROPOLIS_B;
    }

    private static Territory typeOf(Snapshot s, int gx, int gz) {
        double d = Math.hypot(gx * (double) s.size, gz * (double) s.size);
        for (Zone zone : s.zones) {
            if (d >= zone.inner && d <= zone.outer + s.size) {
                Territory own = switch (Math.floorMod(zone.reality - 1, 3)) {
                    case 0 -> Territory.GLACIAL;
                    case 1 -> Territory.JUNGLE;
                    default -> Territory.ECHO;
                };
                return unit(s.seed + 8, gx, gz) < 0.7 ? own : pick(s, gx, gz);
            }
        }
        // Vizinhança inicial fixa, para o contraste ser visível logo no nascimento
        if (gx == 0 && gz == 0) return Territory.VERDANT;
        if (gx == 1 && gz == 0) return Territory.RED_DESERT;
        if (gx == 0 && gz == 1) return Territory.METROPOLIS_B;
        if (gx == -1 && gz == 0) return Territory.METROPOLIS_A;
        if (gx == 1 && gz == -1) return Territory.OCEAN;
        return pick(s, gx, gz);
    }

    private static Territory pick(Snapshot s, int gx, int gz) {
        return Territory.values()[(int) (unit(s.seed + 9, gx, gz) * 9)];
    }

    /** Valor pseudoaleatório estável em [0,1). */
    public static double unit(long seed, int x, int z) {
        long h = seed + x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }

    private static double noise(long seed, double x, double z) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = unit(seed, ix, iz), b = unit(seed, ix + 1, iz);
        double c = unit(seed, ix, iz + 1), d = unit(seed, ix + 1, iz + 1);
        return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
    }

    private static double fbm(long seed, double x, double z) {
        return noise(seed, x, z) * 0.6 + noise(seed + 11, x * 2.3, z * 2.3) * 0.3
                + noise(seed + 12, x * 5.1, z * 5.1) * 0.1;
    }

    private TerritoryMap() {}
}
