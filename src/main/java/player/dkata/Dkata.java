package player.dkata;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Dkata extends JavaPlugin implements Listener {

    private NamespacedKey katanaKey;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    @Override
    public void onEnable() {
        this.katanaKey = new NamespacedKey(this, "draconic_katana");
        getServer().getPluginManager().registerEvents(this, this);

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (isHoldingKatana(player)) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 0, false, false, true));
                }
            }
        }, 0L, 20L);
    }

    private boolean isHoldingKatana(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(katanaKey, PersistentDataType.BYTE);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (command.getName().equalsIgnoreCase("givekatana") && sender instanceof Player player) {
            player.sendMessage("§e[Debug] §fКоманда вызвана!"); // Лог 1

            ItemStack katana = new ItemStack(Material.NETHERITE_SWORD);
            ItemMeta meta = katana.getItemMeta();

            if (meta != null) {
                meta.displayName(Component.text("Драконья Катана", NamedTextColor.GOLD));

                // Устанавливаем модель
                meta.setCustomModelData(10001);
                player.sendMessage("§e[Debug] §fID модели установлен: " + meta.getCustomModelData()); // Лог 2

                meta.getPersistentDataContainer().set(katanaKey, PersistentDataType.BYTE, (byte) 1);
                katana.setItemMeta(meta);
            } else {
                player.sendMessage("§c[Error] §fItemMeta оказалась null!");
            }

            player.getInventory().addItem(katana);
            player.sendMessage("§a[Debug] §fПредмет выдан в инвентарь."); // Лог 3
            return true;
        }
        return false;
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        if (!isHoldingKatana(player)) return;

        long currentTime = System.currentTimeMillis();
        if (cooldowns.containsKey(player.getUniqueId())) {
            long timeLeft = (cooldowns.get(player.getUniqueId()) - currentTime) / 1000;
            if (timeLeft > 0) {
                player.sendMessage(Component.text("Катана перезаряжается: " + timeLeft + " сек.", NamedTextColor.GRAY));
                return;
            }
        }

        Block targetBlock = player.getTargetBlockExact(12);
        Location targetLoc;

        if (targetBlock == null) {

            targetLoc = player.getLocation().add(player.getLocation().getDirection().multiply(12));
        } else {
            targetLoc = targetBlock.getLocation().add(0, 1, 0);
        }

        targetLoc.setYaw(player.getLocation().getYaw());
        targetLoc.setPitch(player.getLocation().getPitch());

        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);

        player.teleport(targetLoc);
        cooldowns.put(player.getUniqueId(), currentTime + 10000);

        player.getWorld().playSound(targetLoc, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 1f, 1.5f);
        for (Entity entity : player.getNearbyEntities(4, 4, 4)) {
            if (entity instanceof LivingEntity victim && !entity.equals(player)) {
                victim.damage(9.0, player);
            }
        }
    }
}