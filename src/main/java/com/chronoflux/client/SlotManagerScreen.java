package com.chronoflux.client;

import com.chronoflux.config.ChronoConfig;
import com.chronoflux.core.ActionCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Dedicated four-row preset editor: [name] [save] [apply]. */
public final class SlotManagerScreen extends Screen {
    private static final int PANEL_WIDTH = 420;
    private static final int ROW_HEIGHT = 28;
    private static final int TOP = 52;

    private final Screen parent;
    private final ChronoConfig server;
    private final Consumer<ChronoConfig> serverSaver;
    private final EditBox[] nameBoxes = new EditBox[4];
    private Component status = Component.literal("保存：把当前 18 个动作写入该配置；应用：把该配置写回动作。");

    public SlotManagerScreen(Screen parent, ChronoConfig server, Consumer<ChronoConfig> serverSaver) {
        super(Component.literal("ChronoFlux 时序流 · 配置槽位"));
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
            EditBox box = new EditBox(font, left + 64, y, 160, 20, Component.literal("配置名称"));
            box.setMaxLength(32);
            box.setValue(server.actionSlotNames.get(i));
            box.setHint(Component.literal("配置" + (i + 1)));
            nameBoxes[i] = box;
            addRenderableWidget(box);

            addRenderableWidget(Button.builder(Component.literal("保存"), button -> save(slot))
                .bounds(left + 232, y, 56, 20)
                .build());
            addRenderableWidget(Button.builder(Component.literal("应用"), button -> apply(slot))
                .bounds(left + 294, y, 56, 20)
                .build());
            y += ROW_HEIGHT;
        }

        addRenderableWidget(Button.builder(Component.literal("完成"), button -> onClose())
            .bounds(width / 2 - 50, TOP + 4 * ROW_HEIGHT + 18, 100, 20)
            .build());
    }

    private void rememberName(int slot) {
        String name = nameBoxes[slot].getValue().trim();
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
            status = Component.literal("已保存当前动作到 " + YaclConfigScreen.slotLabel(server, slot));
            Minecraft.getInstance().gui.setOverlayMessage(status, false);
        } catch (RuntimeException e) {
            status = Component.literal("保存失败：" + e.getMessage());
        }
    }

    private void apply(int slot) {
        rememberName(slot);
        String code = server.actionSlots.get(slot);
        if (code == null || code.isBlank()) {
            status = Component.literal(YaclConfigScreen.slotLabel(server, slot) + " 还没有保存过动作");
            return;
        }
        try {
            YaclConfigScreen.applyDecodedActions(server, ActionCodec.decode(code));
            server.activeActionSlot = slot;
            server.normalize();
            serverSaver.accept(server);
            status = Component.literal("已将 " + YaclConfigScreen.slotLabel(server, slot) + " 应用到动作");
            Minecraft.getInstance().gui.setOverlayMessage(status, false);
        } catch (RuntimeException e) {
            status = Component.literal("应用失败：" + e.getMessage());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 24, 0xFFFFD700);
        int left = width / 2 - PANEL_WIDTH / 2;
        for (int i = 0; i < 4; i++) {
            int y = TOP + i * ROW_HEIGHT;
            String code = server.actionSlots.get(i);
            boolean used = code != null && !code.isBlank();
            graphics.drawString(font, "配置" + (i + 1), left, y + 6, 0xFFFFFF, false);
            graphics.drawString(font, used ? "●" : "○", left + 46, y + 6, used ? 0xFF55FF55 : 0xFF777777, false);
        }
        graphics.drawCenteredString(font, status, width / 2, TOP + 4 * ROW_HEIGHT + 48, 0xFFAAAAAA);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }
}
