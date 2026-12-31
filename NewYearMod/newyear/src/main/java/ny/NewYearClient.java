package ny;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import org.lwjgl.glfw.GLFW;

public class NewYearClient implements ClientModInitializer {
    public static boolean snowfall = true;
    public static boolean wind = false;
    public static int strength = 1; // 0..3
    public static final String[] NAMES = {"Лёгкий", "Обычный", "Метель", "Буран"};
    private static final int[] AMOUNT = {8, 25, 70, 160};

    private boolean keyWasDown = false;
    private boolean openRequested = false;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("ny").executes(context -> {
                    openRequested = true;
                    return 1;
                })));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        boolean down = GLFW.glfwGetKey(GLFW.glfwGetCurrentContext(), GLFW.GLFW_KEY_N) == GLFW.GLFW_PRESS;
        if ((down && !keyWasDown && mc.screen == null) || openRequested) {
            openRequested = false;
            mc.setScreen(new NewYearScreen());
        }
        keyWasDown = down;

        if (!snowfall || mc.isPaused()) return;
        RandomSource random = mc.level.getRandom();
        for (int i = 0; i < AMOUNT[strength]; i++) {
            double x = mc.player.getX() + random.nextDouble() * 32 - 16;
            double z = mc.player.getZ() + random.nextDouble() * 32 - 16;
            double y = mc.player.getY() + 2 + random.nextDouble() * 10;
            // не сыпать снег внутри домов и пещер
            if (y < mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z))) continue;
            double drift = wind ? 0.12 : (random.nextDouble() - 0.5) * 0.02;
            mc.particleEngine.createParticle(ParticleTypes.SNOWFLAKE, x, y, z, drift, -0.08 - strength * 0.03, 0);
        }
    }
}
