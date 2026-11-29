package rw.lag;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** The Tools screen, the lag spots (click = teleport) and the item clear timer. */
final class Tools {
    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).build();
    private final RWLag pl;
    private final Menu m;

    Tools(RWLag pl, Menu m) {
        this.pl = pl;
        this.m = m;
    }

    private static final String TITLE = "<gradient:#ff5555:#ffaa00><bold>";
    private static final String END = "</bold></gradient>";

    void tools(Player p) {
        List<DialogBody> body = List.of(Menu.line("<gray>Admin tools"));
        List<ActionButton> a = new ArrayList<>();
        a.add(m.btn("<red>Clear now", 150, () -> {
            int[] r = pl.doClear();
            pl.send(p, "<green>Cleared <white>" + r[0] + "<green> items, <white>" + r[1] + "<green> orbs, <white>" + r[2] + "<green> other.");
            tools(p);
        }));
        a.add(m.btn(pl.lagMode ? "<green>Lag mode: turn OFF" : "<red>Lag mode: turn ON", 150, () -> {
            if (pl.lagMode) pl.disableLag(true);
            else pl.enableLag();
            tools(p);
        }));
        a.add(m.btn("<gold>Item clear timer", 150, () -> timer(p)));
        a.add(m.btn("<white>Save report", 150, () -> p.performCommand("rwlag report")));
        a.add(m.btn("<white>Discord test", 150, () -> p.performCommand("rwlag discord")));
        a.add(m.btn("<aqua>Lag Spots", 150, () -> spots(p)));
        p.showDialog(m.screen(TITLE + "Tools" + END, body, List.of(), a, m.btn("<gray>Back", 150, () -> m.open(p)), 2));
    }

    void spots(Player p) {
        List<DialogBody> body = new ArrayList<>();
        List<ActionButton> a = new ArrayList<>();
        List<Object[]> top = pl.sweeper.top(8);
        body.add(Menu.line("<gray>Click a spot to teleport there."));
        if (top.isEmpty()) body.add(Menu.line("<yellow>No data yet. Wait a few seconds, then press Refresh."));
        for (Object[] o : top) {
            World w = (World) o[0];
            int cx = (int) o[1], cz = (int) o[2];
            int[] c = (int[]) o[4];
            String label = "<aqua>" + w.getName() + " " + cx + "," + cz + " <gray>(" + o[3] + " ent, H"
                    + c[Group.HOSTILE.ordinal()] + " A" + c[Group.ANIMAL.ordinal()] + " I" + c[Group.ITEM.ordinal()] + ")";
            a.add(m.btn(label, 300, () -> p.performCommand("rwlag tp " + w.getName() + " " + cx + " " + cz)));
        }
        for (Sweeper.Culprit k : pl.sweeper.culprits(5)) {
            if (k.w == null) continue;
            World w = k.w;
            int cx = k.cx, cz = k.cz;
            a.add(m.btn("<gold>Player " + k.name + " <gray>(score " + (int) k.score + ")", 300,
                    () -> p.performCommand("rwlag tp " + w.getName() + " " + cx + " " + cz)));
        }
        a.add(m.btn("<yellow>Refresh", 300, () -> spots(p)));
        p.showDialog(m.screen(TITLE + "Lag Spots" + END, body, List.of(), a, m.btn("<gray>Back", 150, () -> m.open(p)), 1));
    }

    void timer(Player p) {
        float cur = Math.max(10, Math.min(3600, pl.clearInterval));
        List<DialogInput> in = List.of(DialogInput.numberRange("t", Menu.c("<white>Clear items every (seconds)"), 10f, 3600f)
                .initial(cur).step(10f).width(300).build());
        List<DialogBody> body = List.of(
                Menu.line("<gray>Now: <white>" + RWLag.fmtTime(pl.clearInterval)),
                Menu.line("<gray>Players are warned at: <white>" + new TreeSet<>(pl.warnAt).descendingSet()));
        ActionButton save = ActionButton.create(Menu.c("<green><bold>Save</bold>"), null, 200,
                DialogAction.customClick((view, audience) -> {
                    Float v = view.getFloat("t");
                    Bukkit.getScheduler().runTask(pl, () -> {
                        if (v != null) {
                            int sec = Math.max(10, Math.round(v));
                            pl.getConfig().set("auto-clear.interval-seconds", sec);
                            pl.saveConfig();
                            pl.loadSettings();
                            pl.send(p, "<green>Item clear every <white>" + RWLag.fmtTime(sec));
                        }
                        tools(p);
                    });
                }, ONCE));
        p.showDialog(m.screen(TITLE + "Item Clear Timer" + END, body, in, List.of(save), m.btn("<gray>Back", 150, () -> tools(p)), 1));
    }
          }
