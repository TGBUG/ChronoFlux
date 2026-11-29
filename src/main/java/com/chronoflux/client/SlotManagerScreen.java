package com.chronoflux.client;

import com.chronoflux.config.ChronoConfig;
import com.chronoflux.core.ActionCodec;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/** Dedicated four-row preset editor: [name] [save] [apply]. */
public final class SlotManagerScreen extends Screen {
    private static final int PANEL_WIDTH = 420;
    private static final int ROW_HEIGHT = 28;
    private static final int TOP = 52;

    private final Screen parent;
    private final ChronoConfig server;
    private final Consumer<ChronoConfig> serverSaver;
    private final TextFieldWidget[] nameBoxes = new TextFieldWidget[4];
    private Text status = Text.literal("保存：把当前 18 个动作写入该配置；应用：把该配置写回动作。");

    public SlotManagerScreen(Screen parent, ChronoConfig server, Consumer<ChronoConfig> serverSaver) {
        super(Text.literal("ChronoFlux 时序流 · 配置槽位"));
        this.parent = parent;
        this.server = server;
        this.serverSaver = serverSaver;
    }

    @Override
    protected void init() {
        int left = width / 2 - PANEL_WIDTH / 2;
        int y = TOP;
        for (int i = 0; i < 4; i++) {
            final int slot = i;
            TextFieldWidget box = new TextFieldWidget(textRenderer, left + 64, y, 160, 20, Text.literal("配置名称"));
            box.setMaxLength(32);
            box.setText(server.actionSlotNames.get(i));
            box.setPlaceholder(Text.literal("配置" + (i + 1)));
            nameBoxes[i] = box;
            addDrawableChild(box);

            addDrawableChild(ButtonWidget.builder(Text.literal("保存"), button -> save(slot))
                .dimensions(left + 232, y, 56, 20)
                .build());
            addDrawableChild(ButtonWidget.builder(Text.literal("应用"), button -> apply(slot))
                .dimensions(left + 294, y, 56, 20)
                .build());
            y += ROW_HEIGHT;
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("完成"), button -> close())
            .dimensions(width / 2 - 50, TOP + 4 * ROW_HEIGHT + 18, 100, 20)
            .build());
    }

    private void rememberName(int slot) {
        String name = nameBoxes[slot].getText().trim();
        if (name.length() > 32) {
            name = name.substring(0, 32);
        }
        server.actionSlotNames.set(slot, name);
    }

    private void save(int slot) {
        rememberName(slot);
        try {
            String code = YaclConfigScreen.encodeActions(server);
            server.actionSlots.set(slot, code);
            server.activeActionSlot = slot;
            server.normalize();
            serverSaver.accept(server);
            status = Text.literal("已保存当前动作到 " + YaclConfigScreen.slotLabel(server, slot));
            MinecraftClient.getInstance().inGameHud.setOverlayMessage(status, false);
        } catch (RuntimeException e) {
            status = Text.literal("保存失败：" + e.getMessage());
        }
    }

    private void apply(int slot) {
        rememberName(slot);
        String code = server.actionSlots.get(slot);
        if (code == null || code.isBlank()) {
            status = Text.literal(YaclConfigScreen.slotLabel(server, slot) + " 还没有保存过动作");
            return;
        }
        try {
            YaclConfigScreen.applyDecodedActions(server, ActionCodec.decode(code));
            server.activeActionSlot = slot;
            server.normalize();
            serverSaver.accept(server);
            status = Text.literal("已将 " + YaclConfigScreen.slotLabel(server, slot) + " 应用到动作");
            MinecraftClient.getInstance().inGameHud.setOverlayMessage(status, false);
        } catch (RuntimeException e) {
            status = Text.literal("应用失败：" + e.getMessage());
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 24, 0xFFFFD700);
        int left = width / 2 - PANEL_WIDTH / 2;
        for (int i = 0; i < 4; i++) {
            int y = TOP + i * ROW_HEIGHT;
            String code = server.actionSlots.get(i);
            boolean used = code != null && !code.isBlank();
            context.drawTextWithShadow(textRenderer, "配置" + (i + 1), left, y + 6, 0xFFFFFF);
            context.drawTextWithShadow(textRenderer, used ? "●" : "○", left + 46, y + 6, used ? 0xFF55FF55 : 0xFF777777);
        }
        context.drawCenteredTextWithShadow(textRenderer, status, width / 2, TOP + 4 * ROW_HEIGHT + 48, 0xFFAAAAAA);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.setScreen(parent);
        }
    }
}
