package pl.kuba6000.gtnhextranerf.integration;

import java.lang.reflect.Field;

import net.minecraft.client.Minecraft;

import com.gtnewhorizons.horizonqa.api.client.MultiplayerClient;

import pl.kuba6000.gtnhextranerf.client.NetherHeatOverlay;

/** Client half of {@link NetherHeatMultiplayerScenarios}. */
final class NetherHeatClientActions {

    static void register() {
        MultiplayerClient.registerSync("gtnhextranerf:heat_sees", (client, argument) -> {
            String[] expected = argument.split(" ");
            int heat = (int) read("heat");
            String level = read("level").toString();
            int dimension = Minecraft.getMinecraft().thePlayer.dimension;
            if (heat < Integer.parseInt(expected[0]) || heat > Integer.parseInt(expected[1])
                || !level.equals(expected[2])
                || dimension != Integer.parseInt(expected[3]))
                throw new AssertionError(
                    "Expected " + argument + ", client has " + heat + " " + level + " in dimension " + dimension);
        });
        MultiplayerClient.register("gtnhextranerf:heat_capture", (client, name) -> client.capture(name));
        MultiplayerClient.registerSync("gtnhextranerf:heat_respawn", (client, argument) -> {
            Minecraft.getMinecraft().thePlayer.respawnPlayer();
            Minecraft.getMinecraft()
                .displayGuiScreen(null);
        });
    }

    private static Object read(String name) {
        try {
            Field field = NetherHeatOverlay.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(NetherHeatOverlay.INSTANCE);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        }
    }
}
