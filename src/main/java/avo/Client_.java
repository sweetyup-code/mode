package avo;

import java.io.IOException;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = "avo", value = Side.CLIENT)
public class Client_ {
    static final String[] WHO = {"Тиша", "Бран", "Фома", "Ила", "Вероника", "Авокадо", "", "Олег"};
    static final int[] COLOR = {0xFFB84D, 0xD9C9A0, 0x7FB8FF, 0xD58CFF, 0xFF8FB1, 0xE8E8E8, 0xAAAAAA, 0x7CE07C};
    private static final Deque<GuiScreen> PENDING = new ArrayDeque<>();
    private static String goal = "";

    static void receive(String s) {
        String[] a = s.split("\n");
        if (a[0].equals("H")) {
            World_.skyStage = Integer.parseInt(a[1]);
            goal = a[2];
        } else if (a[0].equals("J")) PENDING.add(new Journal(goal));
        else PENDING.add(new Dialog(Arrays.copyOfRange(a, 1, a.length)));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.world == null) { if (mc.world == null) PENDING.clear(); return; }
        if (mc.currentScreen == null && !PENDING.isEmpty()) mc.displayGuiScreen(PENDING.poll());
        if (mc.world.provider.getDimension() == Mod_.DIM && !mc.isGamePaused()) {
            Random r = mc.world.rand;
            for (int i = 0; i < 3; i++)
                mc.world.spawnParticle(i == 0 ? EnumParticleTypes.END_ROD : EnumParticleTypes.PORTAL,
                        mc.player.posX + r.nextGaussian() * 9, mc.player.posY + r.nextDouble() * 6,
                        mc.player.posZ + r.nextGaussian() * 9, 0, 0.01, 0);
        }
    }

    @SubscribeEvent
    public static void hud(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || goal.isEmpty() || mc.gameSettings.showDebugInfo) return;
        List<String> lines = mc.fontRenderer.listFormattedStringToWidth(goal, 150);
        Gui.drawRect(4, 4, 164, 20 + lines.size() * 10, 0x90100820);
        mc.fontRenderer.drawStringWithShadow("✦ Задание", 9, 8, 0xFFD36B);
        for (int i = 0; i < lines.size(); i++) mc.fontRenderer.drawStringWithShadow(lines.get(i), 9, 19 + i * 10, 0xFFFFFF);
    }

    /* Окно разговора: портрет, имя, текст печатается, дальше по клику */
    static class Dialog extends GuiScreen {
        private final List<String[]> lines = new ArrayList<>(), options = new ArrayList<>();
        private int index, chars;

        Dialog(String[] raw) {
            for (String r : raw) {
                String[] p = r.split(":", 2);
                if (p[0].startsWith("?")) options.add(new String[]{p[0].substring(1), p[1]});
                else lines.add(p);
            }
        }

        private String text() { return lines.get(index)[1]; }
        private boolean done() { return chars >= text().length(); }

        @Override public void updateScreen() {
            if (!done()) {
                chars++;
                if (chars % 3 == 0) mc.player.playSound(net.minecraft.init.SoundEvents.BLOCK_NOTE_HAT, 0.15F, 1.6F);
            } else if (index == lines.size() - 1 && buttonList.isEmpty())
                for (int i = 0; i < options.size(); i++)
                    buttonList.add(new GuiButton(i, width / 2 - 110, height - 170 + i * 23, 220, 20, options.get(i)[1]));
        }

        private void next() {
            if (!done()) chars = text().length();
            else if (index < lines.size() - 1) { index++; chars = 0; }
            else if (options.isEmpty()) mc.displayGuiScreen(null);
        }

        @Override protected void mouseClicked(int x, int y, int b) throws IOException {
            super.mouseClicked(x, y, b);
            if (mc.currentScreen == this) next();
        }

        @Override protected void keyTyped(char c, int key) throws IOException {
            if (key == 57 || key == 28) next();
            else super.keyTyped(c, key);
        }

        @Override protected void actionPerformed(GuiButton b) {
            mc.displayGuiScreen(null);
            mc.player.sendChatMessage("/avo " + options.get(b.id)[0]);
        }

        @Override public void drawScreen(int mx, int my, float pt) {
            int who = Integer.parseInt(lines.get(index)[0]);
            int x = width / 2 - 170, y = height - 92;
            drawRect(x - 2, y - 2, x + 342, y + 82, 0xFF000000 | COLOR[who]);
            drawRect(x, y, x + 340, y + 80, 0xF0140C24);
            int tx = x + 10;
            if (who != 6) {
                GlStateManager.color(1, 1, 1, 1);
                if (who == 4) {
                    mc.getTextureManager().bindTexture(mc.player.getLocationSkin());
                    Gui.drawScaledCustomSizeModalRect(x + 8, y + 16, 8, 8, 8, 8, 56, 56, 64, 64);
                } else {
                    String t = who == 5 ? "portrait_avo" : who == 7 ? "portrait_oleg" : "npc" + who;
                    mc.getTextureManager().bindTexture(new ResourceLocation("avo", "textures/entity/" + t + ".png"));
                    if (who < 4) Gui.drawScaledCustomSizeModalRect(x + 8, y + 16, 8, 8, 8, 8, 56, 56, 64, 32);
                    else Gui.drawScaledCustomSizeModalRect(x + 8, y + 16, 0, 0, 64, 64, 56, 56, 64, 64);
                }
                tx = x + 74;
                fontRenderer.drawStringWithShadow(WHO[who], tx, y + 8, COLOR[who]);
            }
            fontRenderer.drawSplitString(text().substring(0, Math.min(chars, text().length())), tx, y + 24,
                    x + 330 - tx, who == 6 ? 0xBBBBBB : 0xFFFFFF);
            if (done()) fontRenderer.drawStringWithShadow("▶ клик / пробел", x + 250, y + 68, 0x888888);
            super.drawScreen(mx, my, pt);
        }

        @Override public boolean doesGuiPauseGame() { return false; }
    }

    /* Журнал: задание и рецепты с картинками */
    static class Journal extends GuiScreen {
        private final String task;
        Journal(String task) { this.task = task; }

        @Override public void drawScreen(int mx, int my, float pt) {
            drawDefaultBackground();
            int x = width / 2 - 150, y = height / 2 - 105;
            drawRect(x, y, x + 300, y + 210, 0xF0E9D9B0);
            fontRenderer.drawString("Дневник Вероники", x + 100, y + 8, 0x4A2A12);
            fontRenderer.drawSplitString(task, x + 10, y + 22, 280, 0x30205A);
            ItemStack torch = new ItemStack(Blocks.TORCH), gold = new ItemStack(Items.GOLD_INGOT), wheat = new ItemStack(Items.WHEAT);
            String tip = null;
            tip = row(x, y + 56, "Лунный фонарь: три улики у дома + факел", Mod_.KEY, mx, my, tip,
                    st(Mod_.COLLAR), st(Mod_.FUR), st(Mod_.MEDAL), torch);
            tip = row(x, y + 106, "Хлеб памяти: пшеница у мельницы + синяя орхидея", Mod_.BREAD, mx, my, tip,
                    wheat, wheat, wheat, new ItemStack(Blocks.RED_FLOWER, 1, 1));
            tip = row(x, y + 156, "Колокольчик: золото из маяка + лента из рощи", Mod_.BELL, mx, my, tip,
                    gold, gold, gold, st(Mod_.RIBBON));
            fontRenderer.drawString("Порядок в сетке верстака любой. Зелёное: уже есть.", x + 10, y + 196, 0x6A5030);
            if (tip != null) drawHoveringText(tip, mx, my);
        }

        private static ItemStack st(Item i) { return new ItemStack(i); }

        private String row(int x, int y, String title, Item out, int mx, int my, String tip, ItemStack... in) {
            fontRenderer.drawString(title, x + 10, y, 0x4A2A12);
            Map<String, Integer> used = new HashMap<>();
            for (int i = 0; i <= in.length; i++) {
                ItemStack s = i < in.length ? in[i] : st(out);
                int sx = x + 14 + i * 26 + (i == in.length ? 30 : 0), sy = y + 14;
                int need = used.merge(s.getItem().getUnlocalizedName(), 1, Integer::sum);
                boolean have = mc.player.inventory.mainInventory.stream()
                        .filter(k -> k.getItem() == s.getItem()).mapToInt(ItemStack::getCount).sum() >= need;
                drawRect(sx - 3, sy - 3, sx + 19, sy + 19, have ? 0xFF4C9A4C : 0xFF8A7A5A);
                RenderHelper.enableGUIStandardItemLighting();
                itemRender.renderItemAndEffectIntoGUI(s, sx, sy);
                RenderHelper.disableStandardItemLighting();
                if (mx >= sx && mx < sx + 16 && my >= sy && my < sy + 16) tip = s.getDisplayName();
            }
            fontRenderer.drawString("=", x + 24 + in.length * 26, y + 18, 0x000000);
            return tip;
        }
    }
}
