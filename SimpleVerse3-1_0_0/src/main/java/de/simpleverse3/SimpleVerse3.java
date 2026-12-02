package de.simpleverse3;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

public final class SimpleVerse3 extends JavaPlugin implements Listener {
   private final Set<String> worlds = new HashSet<>();
   private Scoreboard shared;

   public SimpleVerse3() {
   }

   public void onEnable() {
      this.saveDefaultConfig();

      for (String var3 : this.getConfig().getStringList("worlds")) {
         this.worlds.add(var3.toLowerCase(Locale.ROOT));
      }

      this.shared = Bukkit.getScoreboardManager().getNewScoreboard();
      this.getServer().getPluginManager().registerEvents(this, this);
      this.getServer().getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
   }

   private boolean linked(Player var1) {
      return this.worlds.contains(var1.getWorld().getName().toLowerCase(Locale.ROOT));
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onChat(AsyncChatEvent var1) {
      if (this.getConfig().getBoolean("chat.enabled", true)) {
         if (this.linked(var1.getPlayer())) {
            for (Player var3 : Bukkit.getOnlinePlayers()) {
               if (this.linked(var3)) {
                  var1.viewers().add(var3);
               }
            }
         }
      }
   }

   private static String color(String var0) {
      return var0.replace('&', '\u00a7');
   }

   private String fill(String var1, int var2) {
      return color(var1).replace("%online%", String.valueOf(var2)).replace("%max%", String.valueOf(Bukkit.getMaxPlayers()));
   }

   private void tick() {
      int var1 = Bukkit.getOnlinePlayers().size();
      boolean var2 = this.getConfig().getBoolean("tablist.enabled", false);
      boolean var3 = this.getConfig().getBoolean("scoreboard.enabled", false);
      if (var3) {
         this.updateBoard(var1);
      }

      TextComponent var4 = Component.text(this.fill(this.getConfig().getString("tablist.header", ""), var1));
      TextComponent var5 = Component.text(this.fill(this.getConfig().getString("tablist.footer", ""), var1));

      for (Player var7 : Bukkit.getOnlinePlayers()) {
         if (this.linked(var7)) {
            if (var3 && var7.getScoreboard() != this.shared) {
               var7.setScoreboard(this.shared);
            }

            if (var2) {
               var7.sendPlayerListHeaderAndFooter(var4, var5);
            }
         } else if (var7.getScoreboard() == this.shared) {
            var7.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
         }
      }
   }

   private void updateBoard(int var1) {
      Objective var2 = this.shared.getObjective("sv3");
      if (var2 == null) {
         var2 = this.shared.registerNewObjective("sv3", Criteria.DUMMY, Component.text(""));
         var2.setDisplaySlot(DisplaySlot.SIDEBAR);
      }

      var2.displayName(Component.text(this.fill(this.getConfig().getString("scoreboard.title", "&6&lServer"), var1)));

      for (String var4 : new HashSet(this.shared.getEntries())) {
         this.shared.resetScores(var4);
      }

      List var9 = this.getConfig().getStringList("scoreboard.lines");
      HashSet var10 = new HashSet();
      int var5 = var9.size();

      for (String var7 : var9) {
         String var8 = this.fill(var7, var1);

         while (!var10.add(var8)) {
            var8 = var8 + "\u00a7r";
         }

         var2.getScore(var8).setScore(var5--);
      }
   }
}
