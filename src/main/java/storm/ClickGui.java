package storm;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;
import java.util.function.IntConsumer;

public class ClickGui extends Screen {
    private record Hit(int x, int y, int w, int h, IntConsumer run) {}
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("stormdlc/configs");
    private static final String[] CATS = {"Все модули", "Visual", "HUD", "Utility"};
    private static final int W = 540, H = 300;
    private static String cat = "Все модули";
    private static Storm.Mod sel;
    private final List<Hit> hits = new ArrayList<>();
    private String search = "", name = "";
    private int scroll, optScroll, mx, my;
    private float k = 1;

    public ClickGui() { super(Text.literal("stormDLC")); }

    private List<Storm.Mod> mods() {
        return Storm.MODS.values().stream()
                .filter(m -> !search.isEmpty() ? m.name.toLowerCase().contains(search.toLowerCase()) : cat.equals(CATS[0]) || m.cat.equals(cat))
                .toList();
    }

    private boolean over(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private void chip(DrawContext c, int x, int y, int w, String text, boolean on, IntConsumer run) {
        Hud.round(c, x, y, w, 17, 5, on ? Storm.color(0, 140) : over(x, y, w, 17) ? 0x35FFFFFF : 0x18FFFFFF);
        Hud.str(c, text, x + (w - Hud.tw(text)) / 2, y + 5, on ? -1 : 0xFFC9C2D0);
        hits.add(new Hit(x, y, w, 17, run));
    }

    private void entry(DrawContext c, int x, int y, int w, String text, String right, boolean on, IntConsumer run) {
        if (on || over(x, y, w, 19)) Hud.round(c, x, y, w, 19, 6, on ? Storm.color(0, 90) : 0x20FFFFFF);
        Hud.str(c, text, x + 9, y + 6, on ? -1 : 0xFFC9C2D0);
        Hud.str(c, right, x + w - 8 - Hud.tw(right), y + 6, Storm.color(1, 255));
        hits.add(new Hit(x, y, w, 19, run));
    }

    @Override
    public void render(DrawContext c, int rawX, int rawY, float delta) {
        hits.clear();
        c.fill(0, 0, width, height, 0x60000000);
        if (Storm.val("ClickGUI", "Lightning") == 0) lightning(c);
        k = Math.min(1, Math.min(width / (W + 12f), height / (H + 20f)));
        mx = (int) (rawX / k);
        my = (int) (rawY / k);
        int x = (int) (width / k - W) / 2, y = (int) (height / k - H) / 2;
        c.getMatrices().push();
        c.getMatrices().scale(k, k, 1);
        Hud.round(c, x, y, W, H, 14, 0xE8141019);
        int[] lights = {0xFFFF5A5A, 0xFFFFD24A, 0xFF5AE08A, 0xFF55B6FF, 0xFFFF6FC0};
        for (int i = 0; i < 36; i++) {
            int lx = x + 14 + i * 15, ly = y - 1 + (int) (Math.sin(i * 1.2) * 2);
            boolean lit = (System.currentTimeMillis() / 500 + i) % 3 != 0;
            Hud.round(c, lx, ly, 4, 5, 2, lit ? lights[i % 5] : lights[i % 5] & 0x60FFFFFF);
        }
        // боковая панель
        Hud.round(c, x + 6, y + 8, 112, H - 14, 9, 0x20FFFFFF);
        Hud.str(c, "stormDLC", x + 16, y + 18, Storm.color(0, 255));
        Hud.str(c, "Категории", x + 16, y + 36, 0xFF807888);
        for (int i = 0; i < CATS.length; i++) {
            String cn = CATS[i];
            long count = Storm.MODS.values().stream().filter(m -> cn.equals(CATS[0]) || m.cat.equals(cn)).count();
            entry(c, x + 10, y + 48 + i * 21, 104, cn, "" + count, cat.equals(cn), b -> { cat = cn; scroll = 0; search = ""; });
        }
        Hud.str(c, "Инструменты", x + 16, y + 142, 0xFF807888);
        entry(c, x + 10, y + 154, 104, "Конфиги", "", cat.equals("cfg"), b -> cat = "cfg");
        entry(c, x + 10, y + 175, 104, "Редактор HUD", "", false, b -> client.setScreen(new ChatScreen("")));
        Hud.str(c, "RShift · закрыть", x + 16, y + H - 52, 0xFF807888);
        Hud.round(c, x + 10, y + H - 38, 104, 28, 7, 0x22FFFFFF);
        if (client.player != null) PlayerSkinDrawer.draw(c, client.player.getSkinTextures(), x + 15, y + H - 33, 18);
        String nick = client.getSession().getUsername();
        Hud.str(c, nick.length() > 12 ? nick.substring(0, 12) : nick, x + 38, y + H - 34, -1);
        Hud.str(c, "Fabric 1.21.4", x + 38, y + H - 23, 0xFF807888);
        // верхняя строка
        Hud.round(c, x + 124, y + 8, W - 130, 24, 8, 0x20FFFFFF);
        Hud.str(c, cat.equals("cfg") ? "Конфиги" : cat, x + 134, y + 17, -1);
        Hud.round(c, x + 230, y + 12, 180, 16, 6, 0x22FFFFFF);
        Hud.str(c, search.isEmpty() ? "Поиск модулей..." : search + "_", x + 238, y + 16, search.isEmpty() ? 0xFF807888 : -1);
        chip(c, x + W - 28, y + 11, 18, "X", false, b -> close());
        Hud.str(c, "разработано h9lamage & trilew", x + 124, y + H - 14, 0xFF807888);
        if (cat.equals("cfg")) configs(c, x + 130, y + 40);
        else {
            modules(c, x + W - 146, y + 38);
            settings(c, x + 124, y + 38);
        }
        c.getMatrices().pop();
    }

    private void lightning(DrawContext c) {
        Random r = new Random(System.currentTimeMillis() / 130);
        for (int bolt = 0; bolt < 4; bolt++) {
            int x = r.nextInt(Math.max(1, width));
            for (int y = 0; y < height; y += 3) {
                x += r.nextInt(9) - 4;
                c.fill(x - 2, y, x + 3, y + 3, Storm.color(0, 30));
                c.fill(x, y, x + 1, y + 3, Storm.color(2, 150));
            }
        }
    }

    private void modules(DrawContext c, int x, int y) {
        var list = mods();
        Hud.round(c, x, y, 140, H - 44, 9, 0x20FFFFFF);
        Hud.str(c, "Модули", x + 10, y + 8, -1);
        Hud.str(c, "" + list.size(), x + 130 - Hud.tw("" + list.size()), y + 8, 0xFF807888);
        scroll = Math.max(0, Math.min(scroll, list.size() - 11));
        for (int i = scroll; i < Math.min(list.size(), scroll + 11); i++) {
            var m = list.get(i);
            int ry = y + 22 + (i - scroll) * 21;
            entry(c, x + 4, ry, 132, m.name, "", m == sel, b -> {
                if (b == 1) m.on = !m.on;
                sel = m;
                optScroll = 0;
                Storm.save();
            });
            Hud.round(c, x + 124, ry + 7, 5, 5, 2, m.on ? Storm.color(0, 255) : 0x40FFFFFF);
        }
    }

    private void settings(DrawContext c, int x, int y) {
        if (sel == null) sel = Storm.MODS.values().iterator().next();
        Storm.Mod m = sel;
        Hud.round(c, x, y, W - 276, 26, 8, 0x20FFFFFF);
        Hud.str(c, m.name, x + 10, y + 10, -1);
        Hud.str(c, m.on ? "Включено" : "Выключено", x + 188, y + 10, 0xFFC9C2D0);
        Hud.round(c, x + 238, y + 7, 22, 12, 6, m.on ? Storm.color(0, 255) : 0xFF454052);
        Hud.round(c, x + (m.on ? 249 : 240), y + 8, 10, 10, 5, -1);
        hits.add(new Hit(x + 180, y, 84, 26, b -> { m.on = !m.on; Storm.save(); }));
        Hud.round(c, x, y + 30, W - 276, H - 90, 9, 0x20FFFFFF);
        optScroll = Math.max(0, Math.min(optScroll, m.opts.size() - 1));
        int ry = y + 38, bottom = y + H - 64;
        for (int i = optScroll; i < m.opts.size(); i++) {
            var o = m.opts.get(i);
            boolean chips = o.list != null && o.list.length <= 6;
            int need = chips ? 33 : o.list != null ? 22 : 24;
            if (ry + need > bottom) {
                Hud.str(c, "колёсико — ещё настройки", x + 10, bottom - 2, 0xFF807888);
                break;
            }
            Hud.str(c, o.name, x + 10, ry + (o.list != null && !chips ? 5 : 0), -1);
            if (chips) {
                int cw = (W - 296) / o.list.length;
                for (int j = 0; j < o.list.length; j++) {
                    int value = j;
                    chip(c, x + 10 + j * cw, ry + 12, cw - 3, o.list[j], (int) o.v == j, b -> { o.v = value; Storm.save(); });
                }
            } else if (o.list != null) {
                chip(c, x + 164, ry, 90, "‹ " + o.text() + " ›", false, b -> { o.change(b == 1 ? -1 : 1); Storm.save(); });
            } else {
                Hud.str(c, o.text(), x + 254 - Hud.tw(o.text()), ry, Storm.color(2, 255));
                Hud.round(c, x + 10, ry + 14, 244, 3, 1, 0x40FFFFFF);
                int fill = (int) (244 * (o.v - o.min) / (o.max - o.min));
                Hud.round(c, x + 10, ry + 14, Math.max(3, fill), 3, 1, Storm.color(0, 255));
                Hud.round(c, x + 7 + fill, ry + 12, 7, 7, 3, -1);
                hits.add(new Hit(x + 7, ry + 9, 252, 13, b -> {
                    float part = Math.max(0, Math.min(1, (mx - x - 10) / 244f));
                    o.v = o.min + Math.round(part * (o.max - o.min) / o.step) * o.step;
                    Storm.save();
                }));
            }
            ry += need;
        }
    }

    private void configs(DrawContext c, int x, int y) {
        Hud.round(c, x, y, 310, 17, 5, 0x22FFFFFF);
        Hud.str(c, name.isEmpty() ? "Напиши имя конфига..." : name + "_", x + 8, y + 5, -1);
        chip(c, x + 316, y, 80, "Сохранить", !name.isEmpty(), b -> { if (!name.isEmpty()) store(name); name = ""; });
        List<String> names;
        try (var files = Files.list(DIR)) {
            names = files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".properties"))
                    .map(n -> n.substring(0, n.length() - 11)).sorted().limit(10).toList();
        } catch (Exception e) { names = List.of(); }
        for (int i = 0; i < names.size(); i++) {
            String n = names.get(i);
            Path file = DIR.resolve(n + ".properties");
            int ry = y + 24 + i * 21;
            Hud.str(c, n, x + 8, ry + 5, -1);
            chip(c, x + 190, ry, 70, "Загрузить", false, b -> { Storm.load(file); Storm.save(); });
            chip(c, x + 264, ry, 70, "Перезапись", false, b -> store(n));
            chip(c, x + 338, ry, 58, "Удалить", false, b -> { try { Files.delete(file); } catch (Exception ignored) {} });
        }
    }

    private void store(String n) {
        try { Files.createDirectories(DIR); } catch (Exception ignored) {}
        Storm.save(DIR.resolve(n + ".properties"));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        mx = (int) (x / k);
        my = (int) (y / k);
        for (Hit h : List.copyOf(hits))
            if (over(h.x(), h.y(), h.w(), h.h())) { h.run().accept(button); return true; }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double hor, double v) {
        if (x / k > (width / k) / 2 + 120) scroll -= (int) Math.signum(v);
        else optScroll -= (int) Math.signum(v);
        return true;
    }

    @Override
    public boolean charTyped(char ch, int mods) {
        if (!Character.isLetterOrDigit(ch) && ch != '_' && ch != '-') return true;
        if (cat.equals("cfg")) { if (name.length() < 20) name += ch; }
        else if (search.length() < 20) search += ch;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (cat.equals("cfg") && !name.isEmpty()) name = name.substring(0, name.length() - 1);
            else if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean shouldPause() { return false; }
}
