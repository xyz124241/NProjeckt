package net.neptunesmp.nm;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class NMCommand implements CommandExecutor {
   private final NeptuneMessages plugin;

   public NMCommand(NeptuneMessages plugin) {
      this.plugin = plugin;
   }

   public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
      if (!sender.isOp()) {
         sender.sendMessage(Component.text("Daf\u00fcr brauchst du Op-Rechte.", NamedTextColor.RED));
         return true;
      } else if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
         this.plugin.reloadConfig();
         sender.sendMessage(Component.text("Neptune Messages: Config neu geladen.", NamedTextColor.GREEN));
         return true;
      } else if (sender instanceof Player player) {
         Draft draft = this.plugin.draft(player.getUniqueId());
         if (args.length > 0) {
            draft.text = String.join(" ", args);
         }

         new NMMenu(this.plugin, draft).open(player);
         return true;
      } else {
         sender.sendMessage(Component.text("Das Men\u00fc gibt es nur im Spiel.", NamedTextColor.RED));
         return true;
      }
   }
}
