package br.com.incursions.core;

public enum Stage {
    DORMANT, SIGNS, APPROACH, CRITICAL, COLLISION, BATTLEWORLD;

    public static Stage byId(int id) {
        return values()[Math.floorMod(id, values().length)];
    }
}
