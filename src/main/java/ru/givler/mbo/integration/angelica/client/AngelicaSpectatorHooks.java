package ru.givler.mbo.integration.angelica.client;

import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import ru.givler.mbo.spectator.SpectatorManager;

public final class AngelicaSpectatorHooks {
    private static WeakReference<Object> lastRenderer = new WeakReference<>(null);
    private static boolean lastSpectator;

    private AngelicaSpectatorHooks() {}

    public static boolean useOcclusionCulling(boolean configured) {
        return configured && !isSpectating();
    }

    public static boolean needsTerrainUpdate(Object renderer) {
        boolean spectator = isSpectating();
        boolean refresh;
        if (lastRenderer.get() != renderer) {
            lastRenderer = new WeakReference<>(renderer);
            refresh = spectator;
        } else {
            refresh = lastSpectator != spectator;
        }
        lastSpectator = spectator;
        return refresh;
    }

    private static boolean isSpectating() {
        Minecraft client = Minecraft.getMinecraft();
        return client != null && SpectatorManager.isSpectator(client.thePlayer);
    }
}
