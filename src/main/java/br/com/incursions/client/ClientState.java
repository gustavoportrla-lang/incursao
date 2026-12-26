package br.com.incursions.client;

import br.com.incursions.network.StatePacket;

/** Sem classes exclusivas do cliente: seguro para carregar no servidor dedicado. */
public final class ClientState {
    public static int stage;
    public static float progress, shownProgress, azimuth;
    public static int collisionTicks;
    public static boolean cinematics = true;

    public static void accept(StatePacket p) {
        stage = p.stage();
        progress = p.progress();
        azimuth = p.azimuth();
        collisionTicks = p.collisionTicks();
        cinematics = p.cinematics();
    }

    public static void reset() {
        stage = 0;
        progress = shownProgress = 0;
        collisionTicks = 0;
    }

    private ClientState() {}
}
