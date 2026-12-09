package dev.xzudev.firstimpression;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class FirstImpressionPlugin extends JavaPlugin {
    private WelcomeListener welcome;

    @Override
    public void onEnable() {
        try {
            migrateLegacyConfig();
        } catch (IOException ex) {
            getLogger().severe("FirstImpression could not migrate the configuration; startup stopped. " + ex.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        saveDefaultConfig();
        welcome = new WelcomeListener(this);
        getServer().getPluginManager().registerEvents(welcome, this);
        getLogger().info("FirstImpression enabled");
    }

    private void migrateLegacyConfig() throws IOException {
        Path folder = getDataFolder().toPath();
        Path target = folder.resolve("config.yml");
        Path legacy = folder.resolveSibling("WelcomePlugin");
        Path source = legacy.resolve("config.yml");
        if (Files.isSymbolicLink(folder) || Files.isSymbolicLink(target))
            throw new IOException("Expected a local FirstImpression configuration path.");
        if (Files.exists(target) || Files.notExists(legacy, LinkOption.NOFOLLOW_LINKS)) return;
        if (!Files.isDirectory(legacy, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Expected a local WelcomePlugin directory.");
        if (Files.notExists(source, LinkOption.NOFOLLOW_LINKS)) return;
        if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Expected a regular WelcomePlugin/config.yml file.");
        Files.createDirectories(folder);
        Path temporary = Files.createTempFile(folder, ".config-migration-", ".tmp");
        try {
            Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temporary, target);
        } finally {
            Files.deleteIfExists(temporary);
        }
        getLogger().info("Copied WelcomePlugin/config.yml to FirstImpression; the original was retained.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("firstimpression") || args.length != 1
                || !args[0].equalsIgnoreCase("reload")) return false;
        if (!sender.hasPermission("firstimpression.reload") && !sender.hasPermission("welcomeplugin.reload")) {
            sender.sendMessage("Permission denied: firstimpression.reload is required.");
            return true;
        }
        YamlConfiguration candidate = new YamlConfiguration();
        try {
            candidate.load(new File(getDataFolder(), "config.yml"));
            welcome.applyReload(candidate);
        } catch (IOException | InvalidConfigurationException | IllegalArgumentException ex) {
            sender.sendMessage("FirstImpression reload failed; previous settings remain active. " + ex.getMessage());
            return true;
        }
        sender.sendMessage("FirstImpression configuration reloaded successfully.");
        return true;
    }

    @Override
    public void onDisable() {
        if (welcome != null) welcome.stopAnimations();
        getLogger().info("FirstImpression disabled");
    }
}
