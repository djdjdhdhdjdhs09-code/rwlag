package rw.lag;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Premium menu made of Dialog screens (same style as RWLogin). */
final class Menu {
    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).build();
    private final RWLag pl;
    private final Tools tools;

    Menu(RWLag pl) {
        this.pl = pl;
        this.tools = new Tools(pl, this);
    }

    static Component c(String mini) {
        return RWLag.MM.deserialize(mini);
    }

    static DialogBody line(String mini) {
        return DialogBody.plainMessage(c(mini));
    }

    /** A button. The action runs on the main server thread. */
    ActionButton btn(String label, int width, Runnable r) {
        return ActionButton.create(c(label), null, width,
                DialogAction.customClick((view, audience) -> Bukkit.getScheduler().runTask(pl, r), ONCE));
    }

    ActionButton close() {
        return ActionButton.create(c("<gray>Close"), null, 150, null);
    }

    Dialog screen(String title, List<DialogBody> body, List<DialogInput> inputs,
                          List<ActionButton> actions, ActionButton exit, int columns) {
        return Dialog.create(f -> f.empty()
                .base(DialogBase.builder(c(title)).canCloseWithEscape(true).body(body).inputs(inputs).build())
                .type(DialogType.multiAction(actions, exit, columns)));
    }

    // ---------------- main screen ----------------

    void open(Player p) {
        double tps = Math.min(20, Bukkit.getTPS()[0]);
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
        int ents = 0;
        for (World w : Bukkit.getWorlds()) ents += w.getEntityCount();
        String tc = tps >= 19 ? "<green>" : tps >= 15 ? "<yellow>" : "<red>";
        List<DialogBody> body = new ArrayList<>();
        body.add(line("<gold>TPS " + tc + String.format("%.1f", tps) + "  <dark_gray>|</dark_gray>  <gold>MSPT <white>"
                + String.format("%.1f", Bukkit.getAverageTickTime())));
        body.add(line("<gold>RAM <white>" + used + "/" + max + " MB <gray>(" + (used * 100 / Math.max(1, max)) + "%)"));
        body.add(line("<gold>Players <white>" + Bukkit.getOnlinePlayers().size() + "/" + Bukkit.getMaxPlayers()
                + "  <dark_gray>|</dark_gray>  <gold>Entities <white>" + ents));
        body.add(line("<gold>Lag mode " + (pl.lagMode ? "<red>ON" : "<green>OFF")
                + "  <dark_gray>|</dark_gray>  <gold>Item clear every <white>" + RWLag.fmtTime(pl.clearInterval)));
        List<ActionButton> a = new ArrayList<>();
        a.add(btn("<white>Performance", 150, () -> page(p, "perf")));
        a.add(btn("<white>Mobs", 150, () -> page(p, "mobs")));
        a.add(btn("<white>Items and Clear", 150, () -> page(p, "items")));
        a.add(btn("<white>Network and Crowd", 150, () -> page(p, "net")));
        a.add(btn("<green>Auto Pickup", 150, () -> page(p, "pickup")));
        a.add(btn("<aqua>Lag Spots (teleport)", 150, () -> tools.spots(p)));
        a.add(btn("<gold>Tools", 150, () -> tools.tools(p)));
        a.add(btn("<yellow>Refresh", 150, () -> open(p)));
        p.showDialog(screen("<gradient:#ff5555:#ffaa00><bold>RWLag Control Center</bold></gradient>",
                body, List.of(), a, close(), 2));
    }

    // ---------------- settings pages ----------------

    void page(Player p, String id) {
        List<Settings.S> list = Settings.PAGES.get(id);
        if (list == null) return;
        FileConfiguration cfg = pl.getConfig();
        List<DialogInput> in = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Settings.S s = list.get(i);
            if (s.toggle()) {
                in.add(DialogInput.bool("s" + i, c("<white>" + s.name()))
                        .initial(cfg.getBoolean(s.path(), s.def() == 1)).build());
            } else {
                double cur = Math.max(s.min(), Math.min(s.max(), cfg.getDouble(s.path(), s.def())));
                in.add(DialogInput.numberRange("s" + i, c("<white>" + s.name()), (float) s.min(), (float) s.max())
                        .initial((float) cur).step((float) s.step()).width(300).build());
            }
        }
        List<DialogBody> body = List.of(line("<gray>Change the values, then press <green>Save</green>."));
        ActionButton save = ActionButton.create(c("<green><bold>Save</bold>"), null, 200,
                DialogAction.customClick((view, audience) -> {
                    List<Object> vals = new ArrayList<>();
                    for (int i = 0; i < list.size(); i++) {
                        if (list.get(i).toggle()) vals.add(view.getBoolean("s" + i));
                        else vals.add(view.getFloat("s" + i));
                    }
                    Bukkit.getScheduler().runTask(pl, () -> {
                        apply(list, vals);
                        pl.send(p, "<green>Saved <white>" + Settings.TITLES.get(id) + "<green>.");
                        open(p);
                    });
                }, ONCE));
        ActionButton back = btn("<gray>Back", 150, () -> open(p));
        p.showDialog(screen("<gradient:#ff5555:#ffaa00><bold>" + Settings.TITLES.get(id) + "</bold></gradient>",
                body, in, List.of(save), back, 1));
    }

    private void apply(List<Settings.S> list, List<Object> vals) {
        FileConfiguration cfg = pl.getConfig();
        for (int i = 0; i < list.size(); i++) {
            Settings.S s = list.get(i);
            Object v = vals.get(i);
            if (v == null) continue;
            if (s.toggle()) {
                cfg.set(s.path(), (Boolean) v);
            } else {
                double d = Math.round(((Float) v) * 100) / 100.0;
                if (s.step() % 1 == 0 && s.def() % 1 == 0) cfg.set(s.path(), (int) Math.round(d));
                else cfg.set(s.path(), d);
            }
        }
        pl.saveConfig();
        pl.loadSettings();
    }
          }
