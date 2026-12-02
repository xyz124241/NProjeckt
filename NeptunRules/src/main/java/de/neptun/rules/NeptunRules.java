package de.neptun.rules;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public class NeptunRules extends JavaPlugin {

    private Prompts prompts;
    private WorldRules rules;
    private Hardcore hardcore;
    private Owners owners;
    private Regions regions;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        prompts = new Prompts(this);
        rules = new WorldRules(this);
        hardcore = new Hardcore(this);
        owners = new Owners(this);
        regions = new Regions(this);

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new GuiListener(), this);
        pm.registerEvents(prompts, this);
        pm.registerEvents(rules, this);
        pm.registerEvents(hardcore, this);
        pm.registerEvents(owners, this);
        pm.registerEvents(regions, this);

        rules.applyAll();
        hardcore.start();
        owners.start();
    }

    public Prompts prompts() {
        return prompts;
    }

    public WorldRules rules() {
        return rules;
    }

    public Hardcore hardcore() {
        return hardcore;
    }

    public Owners owners() {
        return owners;
    }

    public Regions regions() {
        return regions;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("nrg")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage(Gui.gray("Only players can use this."));
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("wand")) {
                regions.giveWand(p);
            } else {
                regions.openList(p);
            }
            return true;
        }

        // /nrules
        if (args.length > 0 && args[0].equalsIgnoreCase("owner")) {
            if (!(sender instanceof ConsoleCommandSender)) {
                sender.sendMessage(Gui.gray("Only the console can change owners."));
                return true;
            }
            String sub = args.length > 1 ? args[1].toLowerCase() : "list";
            if (sub.equals("add") && args.length > 2) {
                sender.sendMessage(owners.add(args[2]) ? "Owner added: " + args[2] : args[2] + " is already an owner.");
            } else if (sub.equals("remove") && args.length > 2) {
                sender.sendMessage(owners.remove(args[2]) ? "Owner removed: " + args[2] : args[2] + " is not an owner.");
            } else {
                sender.sendMessage("Owners: " + String.join(", ", owners.list()));
            }
            return true;
        }
        if (args.length > 1 && args[0].equalsIgnoreCase("revive")) {
            Player target = Bukkit.getPlayerExact(args[1]);
            boolean ok = target != null && hardcore.revive(target);
            sender.sendMessage(Gui.gray(ok ? "Revived " + target.getName() + "." : "That player is not waiting for a revival."));
            return true;
        }
        if (sender instanceof Player p) {
            rules.openWorlds(p);
        } else {
            sender.sendMessage(Gui.gray("Players: /nrules opens the menu. Console: /nrules owner <add|remove|list>."));
        }
        return true;
    }
}
