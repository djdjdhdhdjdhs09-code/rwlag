package rw.lag;

import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Mined blocks go straight into the inventory. If it is full, the items drop normally. */
final class AutoPickup implements Listener, CommandExecutor {
    private final RWLag pl;
    private final NamespacedKey off;
    private final Map<UUID, Long> fullWarn = new HashMap<>();

    AutoPickup(RWLag pl) {
        this.pl = pl;
        this.off = new NamespacedKey(pl, "autopickup_off");
    }

    boolean enabled(Player p) {
        if (!pl.getConfig().getBoolean("auto-pickup.player-can-toggle", true)) return true;
        return !p.getPersistentDataContainer().has(off, PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent e) {
        if (!pl.getConfig().getBoolean("auto-pickup.enabled", true)) return;
        Player p = e.getPlayer();
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return;
        if (!enabled(p)) return;
        boolean any = false;
        boolean full = false;
        Iterator<Item> it = e.getItems().iterator();
        while (it.hasNext()) {
            Item item = it.next();
            ItemStack stack = item.getItemStack();
            Map<Integer, ItemStack> left = p.getInventory().addItem(stack.clone());
            if (left.isEmpty()) {
                it.remove();
                any = true;
            } else {
                ItemStack rest = left.values().iterator().next();
                if (rest.getAmount() < stack.getAmount()) any = true;
                item.setItemStack(rest);
                full = true;
            }
        }
        if (any && pl.getConfig().getBoolean("auto-pickup.sound", true)) {
            p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.25f, 1.6f);
        }
        if (full && pl.getConfig().getBoolean("auto-pickup.full-warning", true)) {
            long now = System.currentTimeMillis();
            Long last = fullWarn.get(p.getUniqueId());
            if (last == null || now - last > 3000) {
                fullWarn.put(p.getUniqueId(), now);
                p.sendActionBar(RWLag.MM.deserialize("<red><bold>Inventory full!</bold> <gray>Items dropped on the ground"));
            }
        }
    }

    @EventHandler
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent e) {
        fullWarn.remove(e.getPlayer().getUniqueId());
    }

    /** /autopickup [on|off] : each player switches it for themselves. */
    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (!(s instanceof Player p)) {
            pl.send(s, "<red>Players only.");
            return true;
        }
        if (!pl.getConfig().getBoolean("auto-pickup.player-can-toggle", true)) {
            pl.send(p, "<red>Players cannot change Auto Pickup on this server.");
            return true;
        }
        boolean now = enabled(p);
        if (a.length > 0) now = a[0].equalsIgnoreCase("on");
        else now = !now;
        if (now) p.getPersistentDataContainer().remove(off);
        else p.getPersistentDataContainer().set(off, PersistentDataType.BYTE, (byte) 1);
        boolean on = now;
        pl.send(p, on ? "<green>Auto Pickup is now <bold>ON</bold>" : "<red>Auto Pickup is now <bold>OFF</bold>");
        if (!pl.getConfig().getBoolean("auto-pickup.enabled", true)) {
            pl.send(p, "<yellow>Note: an admin has turned Auto Pickup off for the whole server.");
        }
        return true;
    }
              }
