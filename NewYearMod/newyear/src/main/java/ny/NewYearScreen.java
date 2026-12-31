package ny;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.time.LocalDate;
import java.util.function.BiConsumer;

public class NewYearScreen extends Screen {
    private static final int W = 320, H = 224;
    private int left, top;

    public NewYearScreen() {
        super(Component.literal("Новый год"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        int a = left + 14, b = left + W - 114;

        // слева: снег, справа: волшебство, посередине: ёлка
        add(a, 56, "Снегопад: " + onOff(NewYearClient.snowfall), () -> NewYearClient.snowfall = !NewYearClient.snowfall);
        add(a, 80, "Сила: " + NewYearClient.NAMES[NewYearClient.strength], () -> NewYearClient.strength = (NewYearClient.strength + 1) % 4);
        add(a, 104, "Ветер: " + onOff(NewYearClient.wind), () -> NewYearClient.wind = !NewYearClient.wind);
        add(a, 128, "Сугробы: " + onOff(NewYear.groundSnow), () -> NewYear.groundSnow = !NewYear.groundSnow);
        add(a, 152, "Убрать снег", () -> onServer((p, l) -> NewYear.clearSnow()));
        add(b, 56, "Снеговик", () -> onServer(NewYear::snowmanNear));
        add(b, 80, "Ёлка", () -> onServer(NewYear::tree));
        add(b, 104, "Салют!", () -> onServer(NewYear::salute));
        add(b, 152, "Закрыть", () -> minecraft.setScreen(null));
    }

    private void add(int x, int y, String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), button -> {
            action.run();
            if (minecraft.screen == this) rebuildWidgets();
        }).bounds(x, top + y, 100, 20).build());
    }

    private static String onOff(boolean value) {
        return value ? "§aВКЛ" : "§cВЫКЛ";
    }

    /** Действия с миром работают в одиночной игре и на открытом вами LAN-мире. */
    private void onServer(BiConsumer<ServerPlayer, ServerLevel> action) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            minecraft.player.displayClientMessage(Component.literal("Эта кнопка работает только в вашем мире"), true);
            return;
        }
        var id = minecraft.player.getUUID();
        server.execute(() -> {
            for (ServerLevel level : server.getAllLevels())
                for (ServerPlayer player : level.players())
                    if (player.getUUID().equals(id)) {
                        action.accept(player, level);
                        return;
                    }
        });
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        g.fill(left - 3, top - 3, left + W + 3, top + H + 3, 0xFFD4AF37); // золотая рамка
        g.fill(left - 1, top - 1, left + W + 1, top + H + 1, 0xFF8B1E2D);
        g.fillGradient(left, top, left + W, top + H, 0xFF0B1638, 0xFF1D3A6B);

        long time = System.currentTimeMillis();
        for (int i = 0; i < 45; i++) { // снежинки внутри окна
            int x = left + (i * 73) % (W - 2);
            int y = top + (int) ((i * 41 + time / (30 + i % 5 * 10)) % (H - 20));
            g.fill(x, y, x + 2, y + 2, 0xAAFFFFFF);
        }
        g.fill(left, top + H - 18, left + W, top + H, 0xFFEAF4FF); // сугроб

        int[] lights = {0xFFFF4040, 0xFF40FF70, 0xFFFFD030, 0xFF40A0FF};
        for (int i = 0; i < 26; i++) { // мигающая гирлянда
            int x = left + 6 + i * 12;
            int y = top + 4 + (i % 4 == 1 || i % 4 == 2 ? 4 : 0);
            g.fill(x - 4, y, x + 8, y + 1, 0xFF245C2E);
            g.fill(x, y + 1, x + 4, y + 6, lights[(int) ((i + time / 400) % 4)]);
        }

        int cx = left + W / 2;
        g.fill(cx - 6, top + 160, cx + 6, top + 178, 0xFF6B3F1D); // ствол
        for (int tier = 0; tier < 3; tier++) // три яруса ёлки
            for (int row = 0; row < 36; row += 2) {
                int half = 6 + row * (20 + tier * 9) / 36;
                int y = top + 60 + tier * 34 + row;
                g.fill(cx - half, y, cx + half, y + 2, row > 30 ? 0xFF14532D : 0xFF1E7A3C);
            }
        for (int i = 0; i < 16; i++) { // игрушки
            int y = top + 80 + i * 5;
            int x = cx + (int) (Math.sin(i * 2.3) * (8 + i * 1.4));
            g.fill(x, y, x + 5, y + 5, lights[(int) ((i + time / 600) % 4)]);
        }
        g.renderItem(new ItemStack(Items.NETHER_STAR), cx - 8, top + 47);
        g.renderItem(new ItemStack(Items.CAKE), cx - 40, top + H - 30);
        g.renderItem(new ItemStack(Items.CHEST), cx + 24, top + H - 30);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "§l❄ С НОВЫМ ГОДОМ! ❄", left + W / 2, top + 20, 0xFFFFE680);
        LocalDate today = LocalDate.now();
        boolean holidays = today.getMonthValue() == 1 && today.getDayOfMonth() <= 8;
        long days = java.time.temporal.ChronoUnit.DAYS.between(today, LocalDate.of(today.getYear() + 1, 1, 1));
        String line = holidays ? "Праздники идут, загадывай желание!" : "До Нового года дней: " + days;
        g.drawCenteredString(font, line, left + W / 2, top + 33, 0xFFBFE3FF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
