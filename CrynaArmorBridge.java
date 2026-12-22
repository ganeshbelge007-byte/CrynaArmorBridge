package com.cryna.armorbridge;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CrynaArmorBridge extends JavaPlugin {
    private final MiniMessage mini = MiniMessage.miniMessage();
    private Path importsDir;
    private Path outputDir;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("messages.yml", false);
        resolvePaths();
        try {
            Files.createDirectories(importsDir);
            Files.createDirectories(outputDir);
        } catch (IOException ex) {
            getLogger().severe("Could not create plugin directories: " + ex.getMessage());
        }
        if (getConfig().getBoolean("settings.scan-on-start", true)) {
            getServer().getScheduler().runTaskAsynchronously(this, this::runScan);
        }
        getLogger().info("CrynaArmorBridge enabled. This build inventories packs; it does not claim automatic Java-to-Bedrock conversion.");
    }

    private void resolvePaths() {
        Path serverRoot = getServer().getWorldContainer().toPath().toAbsolutePath().normalize();
        importsDir = serverRoot.resolve(getConfig().getString("paths.imports", "plugins/CrynaArmorBridge/imports")).normalize();
        outputDir = serverRoot.resolve(getConfig().getString("paths.output", "plugins/CrynaArmorBridge/output")).normalize();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("crynaarmorbridge.admin")) {
            send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            send(sender, "usage");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "status" -> showStatus(sender);
            case "scan" -> {
                send(sender, "scan-start");
                Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
                    ScanResult result = runScan();
                    Bukkit.getScheduler().runTask(this, () -> sender.sendMessage(mini.deserialize(
                            message("scan-done").replace("%files%", Integer.toString(result.files().size()))
                                    .replace("%report%", outputDir.resolve("scan-report.txt").toString()))));
                });
            }
            case "reload" -> {
                reloadConfig();
                resolvePaths();
                send(sender, "reloaded");
            }
            default -> send(sender, "usage");
        }
        return true;
    }

    private void showStatus(CommandSender sender) {
        sender.sendMessage(mini.deserialize(messagePrefix() + "<green>Plugin:</green> <white>" + getPluginMeta().getVersion() + "</white>"));
        sender.sendMessage(mini.deserialize(messagePrefix() + "<green>Server:</green> <white>" + Bukkit.getMinecraftVersion() + "</white>"));
        for (String plugin : List.of("Geyser-Spigot", "Geyser", "floodgate", "ItemsAdder", "Oraxen", "Nexo")) {
            boolean present = Bukkit.getPluginManager().getPlugin(plugin) != null;
            sender.sendMessage(mini.deserialize(messagePrefix() + (present ? "<green>Detected: " : "<gray>Not detected: ") + plugin + "</gray>"));
        }
        sender.sendMessage(mini.deserialize(messagePrefix() + "<yellow>Mode:</yellow> <white>inventory scan only; no automatic conversion in this build</white>"));
    }

    private ScanResult runScan() {
        List<String> found = new ArrayList<>();
        try {
            Files.createDirectories(importsDir);
            Files.walk(importsDir).filter(Files::isRegularFile).forEach(path -> {
                String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
                if (name.endsWith(".zip") || name.endsWith(".jar") || name.endsWith(".mcpack") || name.endsWith(".json") || name.endsWith(".png")) {
                    try { found.add(importsDir.relativize(path) + " (" + Files.size(path) + " bytes)"); } catch (IOException ignored) { found.add(importsDir.relativize(path).toString()); }
                }
            });
            Files.createDirectories(outputDir);
            if (getConfig().getBoolean("settings.generate-report", true)) {
                StringBuilder report = new StringBuilder();
                report.append("CrynaArmorBridge scan report\nGenerated: ").append(Instant.now()).append("\n")
                        .append("Minecraft: ").append(Bukkit.getMinecraftVersion()).append("\n")
                        .append("Note: detection only. Java resource packs are not converted into Bedrock packs by this build.\n\n")
                        .append("Candidate files (" ).append(found.size()).append("):\n");
                found.forEach(file -> report.append(" - ").append(file).append('\n'));
                report.append("\nDetected integrations:\n");
                for (String plugin : List.of("Geyser-Spigot", "Geyser", "floodgate", "ItemsAdder", "Oraxen", "Nexo")) {
                    report.append(" - ").append(plugin).append(": ")
                            .append(Bukkit.getPluginManager().getPlugin(plugin) == null ? "not detected" : "detected").append('\n');
                }
                report.append("\nNext step: provide a matching Bedrock resource pack and Geyser custom mappings; see README.md.\n");
                Files.writeString(outputDir.resolve("scan-report.txt"), report, StandardCharsets.UTF_8);
            }
        } catch (IOException ex) {
            getLogger().warning("Pack scan failed: " + ex.getMessage());
        }
        return new ScanResult(found);
    }

    private void send(CommandSender sender, String key) {
        sender.sendMessage(mini.deserialize(messagePrefix() + message(key)));
    }

    private String messagePrefix() {
        return getConfig().getString("messages.prefix", "<aqua>CrynaArmorBridge » </aqua>");
    }

    private String message(String key) {
        var yaml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(getDataFolder().toPath().resolve("messages.yml").toFile());
        return yaml.getString(key, "<red>Missing message: " + key + "</red>");
    }

    private record ScanResult(List<String> files) { }
}
