package com.nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import java.io.IOException;
import java.util.*;

@Mod(modid = "novaclient", version = "1.0.0", clientSideOnly = true)
public class NovaClient {
    static final Minecraft mc = Minecraft.getMinecraft();
    static final String[] NAMES = {"FPS", "Ping", "CPS", "Keystrokes", "Armor", "Blocks", "Resources", "ToggleSprint"};
    static final boolean[] on = new boolean[NAMES.length];
    static final int[][] pos = {{4,4},{4,18},{4,32},{4,48},{4,130},{4,206},{4,220},{4,234}};
    static Configuration cfg;
    final KeyBinding menu = new KeyBinding("NovaClient Menu", Keyboard.KEY_RSHIFT, "NovaClient");
    final KeyBinding zoom = new KeyBinding("Zoom", Keyboard.KEY_C, "NovaClient");
    final LinkedList<Long> left = new LinkedList<Long>(), right = new LinkedList<Long>();
    boolean zooming;
    float oldFov;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        cfg = new Configuration(e.getSuggestedConfigurationFile());
        cfg.load();
        for (int i = 0; i < NAMES.length; i++) {
            on[i] = cfg.get("on", NAMES[i], true).getBoolean();
            pos[i][0] = cfg.get("x", NAMES[i], pos[i][0]).getInt();
            pos[i][1] = cfg.get("y", NAMES[i], pos[i][1]).getInt();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(menu);
        ClientRegistry.registerKeyBinding(zoom);
        MinecraftForge.EVENT_BUS.register(this);
    }

    static void save() {
        for (int i = 0; i < NAMES.length; i++) {
            cfg.get("on", NAMES[i], true).set(on[i]);
            cfg.get("x", NAMES[i], 0).set(pos[i][0]);
            cfg.get("y", NAMES[i], 0).set(pos[i][1]);
        }
        cfg.save();
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START || mc.thePlayer == null) return;
        if (menu.isPressed()) mc.displayGuiScreen(new Menu());
        if (on[7] && mc.currentScreen == null)
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true);
        boolean z = zoom.isKeyDown() && mc.currentScreen == null;
        if (z && !zooming) { oldFov = mc.gameSettings.fovSetting; mc.gameSettings.fovSetting = 30; }
        if (!z && zooming) mc.gameSettings.fovSetting = oldFov;
        zooming = z;
    }

    @SubscribeEvent
    public void click(MouseEvent e) {
        if (!e.buttonstate) return;
        if (e.button == 0) left.add(System.currentTimeMillis());
        if (e.button == 1) right.add(System.currentTimeMillis());
    }

    int cps(LinkedList<Long> list) {
        long limit = System.currentTimeMillis() - 1000;
        while (!list.isEmpty() && list.getFirst() < limit) list.removeFirst();
        return list.size();
    }

    static void text(String s, int x, int y) {
        Gui.drawRect(x, y, x + mc.fontRendererObj.getStringWidth(s) + 6, y + 12, 0x90000000);
        mc.fontRendererObj.drawStringWithShadow(s, x + 3, y + 2, 0x55FFFF);
    }

    static void key(String s, int x, int y, int w, boolean down) {
        Gui.drawRect(x, y, x + w, y + 22, down ? 0xC0FFFFFF : 0x90000000);
        mc.fontRendererObj.drawString(s, x + (w - mc.fontRendererObj.getStringWidth(s)) / 2, y + 7, down ? 0x000000 : 0xFFFFFF);
    }

    int count(Item item) {
        int n = 0;
        for (ItemStack s : mc.thePlayer.inventory.mainInventory)
            if (s != null && (item == null ? s.getItem() instanceof ItemBlock : s.getItem() == item)) n += s.stackSize;
        return n;
    }

    @SubscribeEvent
    public void render(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.gameSettings.showDebugInfo) return;
        if (on[0]) text("FPS " + Minecraft.getDebugFPS(), pos[0][0], pos[0][1]);
        if (on[1]) {
            NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
            text("Ping " + (info == null ? 0 : info.getResponseTime()) + " ms", pos[1][0], pos[1][1]);
        }
        if (on[2]) text("CPS " + cps(left) + " | " + cps(right), pos[2][0], pos[2][1]);
        if (on[3]) {
            int x = pos[3][0], y = pos[3][1];
            key("W", x + 24, y, 22, mc.gameSettings.keyBindForward.isKeyDown());
            key("A", x, y + 24, 22, mc.gameSettings.keyBindLeft.isKeyDown());
            key("S", x + 24, y + 24, 22, mc.gameSettings.keyBindBack.isKeyDown());
            key("D", x + 48, y + 24, 22, mc.gameSettings.keyBindRight.isKeyDown());
            key("LMB", x, y + 48, 34, mc.gameSettings.keyBindAttack.isKeyDown());
            key("RMB", x + 36, y + 48, 34, mc.gameSettings.keyBindUseItem.isKeyDown());
        }
        if (on[4]) {
            RenderHelper.enableGUIStandardItemLighting();
            for (int i = 0; i < 4; i++) {
                ItemStack s = mc.thePlayer.inventory.armorInventory[3 - i];
                if (s == null) continue;
                mc.getRenderItem().renderItemAndEffectIntoGUI(s, pos[4][0], pos[4][1] + i * 18);
                mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, s, pos[4][0], pos[4][1] + i * 18);
            }
            RenderHelper.disableStandardItemLighting();
            GlStateManager.color(1, 1, 1, 1);
        }
        if (on[5]) text("Blocks " + count(null), pos[5][0], pos[5][1]);
        if (on[6]) text("Iron " + count(Items.iron_ingot) + "  Gold " + count(Items.gold_ingot)
                + "  Dia " + count(Items.diamond) + "  Em " + count(Items.emerald), pos[6][0], pos[6][1]);
        if (on[7]) text("Sprint: ON", pos[7][0], pos[7][1]);
    }

    static class Menu extends GuiScreen {
        int drag = -1;

        @Override
        public void initGui() {
            for (int i = 0; i < NAMES.length; i++)
                buttonList.add(new GuiButton(i, width / 2 - 75, 30 + i * 22, 150, 20, label(i)));
        }

        String label(int i) { return NAMES[i] + (on[i] ? " : ON" : " : OFF"); }

        @Override
        protected void actionPerformed(GuiButton b) {
            on[b.id] = !on[b.id];
            b.displayString = label(b.id);
            if (b.id == 7 && !on[7])
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), false);
        }

        @Override
        public void drawScreen(int mx, int my, float t) {
            drawDefaultBackground();
            drawCenteredString(fontRendererObj, "NovaClient  (right-drag HUD to move)", width / 2, 12, 0x55FFFF);
            if (drag >= 0) { pos[drag][0] = mx; pos[drag][1] = my; }
            super.drawScreen(mx, my, t);
        }

        @Override
        protected void mouseClicked(int mx, int my, int button) throws IOException {
            if (button == 1)
                for (int i = 0; i < NAMES.length; i++)
                    if (on[i] && mx >= pos[i][0] && mx <= pos[i][0] + 40 && my >= pos[i][1] && my <= pos[i][1] + 14) drag = i;
            super.mouseClicked(mx, my, button);
        }

        @Override
        protected void mouseReleased(int mx, int my, int state) {
            drag = -1;
            super.mouseReleased(mx, my, state);
        }

        @Override
        public void onGuiClosed() { save(); }

        @Override
        public boolean doesGuiPauseGame() { return false; }
    }
}
