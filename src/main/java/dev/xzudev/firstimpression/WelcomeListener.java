package dev.xzudev.firstimpression;

import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.TitlePart;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public final class WelcomeListener implements Listener {
    private static final String DEFAULT_TITLE = "<gradient:#419aff:#ae60ff>Welcome, {player}!</gradient>";
    private static final String DEFAULT_SUBTITLE = "<gradient:#ae60ff:#419aff>Enjoy your stay!</gradient>";
    private static final Pattern GRADIENT = Pattern.compile("(?i)(?<!\\\\)(<gradient(?::(?:#[0-9a-f]{6}|[a-z_]+)){2,})(?::(-?(?:\\d+(?:\\.\\d*)?|\\.\\d+)))?>");
    private static final String CODES = "0123456789abcdefklmnor";
    private static final String[] TAGS = {"black", "dark_blue", "dark_green", "dark_aqua", "dark_red",
        "dark_purple", "gold", "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple",
        "yellow", "white", "obfuscated", "bold", "strikethrough", "underlined", "italic", "reset"};
    private static final Pattern LEGACY = Pattern.compile("(?i)&(#[0-9a-f]{6}|[0-9a-fk-or])");
    private FileConfiguration config;
    private Sound sound;
    private final JavaPlugin plugin;
    private final Map<UUID, BukkitTask> animations = new HashMap<>();
    private final Map<UUID, BukkitTask> titles = new HashMap<>();

    public WelcomeListener(JavaPlugin plugin) {
        this.plugin = plugin;
        config = plugin.getConfig();
        sound = resolveSound(config);
        if (sound == null && enabled("sound")) {
            plugin.getLogger().warning("Unknown sound.key; skipping welcome sound.");
        }
    }

    private static Sound resolveSound(FileConfiguration settings) {
        String value = settings.getString("sound.key", "minecraft:entity.player.levelup").trim().toLowerCase(Locale.ROOT);
        NamespacedKey key = NamespacedKey.fromString(value);
        return key == null ? null : Registry.SOUNDS.get(key);
    }

    public void applyReload(FileConfiguration candidate) {
        for (String section : new String[]{"chat", "title", "subtitle", "sound", "particles"}) {
            if (candidate.contains(section) && !candidate.isConfigurationSection(section))
                throw new IllegalArgumentException(section + " must be a section");
            String flag = section + ".enabled";
            if (candidate.contains(flag) && !candidate.isBoolean(flag))
                throw new IllegalArgumentException(flag + " must be true or false");
        }
        if (candidate.contains("gradient-animation") && !candidate.isConfigurationSection("gradient-animation"))
            throw new IllegalArgumentException("gradient-animation must be a section");
        for (String flag : new String[]{"title.bold", "title.animate", "subtitle.bold", "subtitle.animate"}) {
            if (candidate.contains(flag) && !candidate.isBoolean(flag))
                throw new IllegalArgumentException(flag + " must be true or false");
        }
        range(candidate, "gradient-animation.cycles-per-second", 0, 10, false);
        range(candidate, "gradient-animation.interval-ticks", 1, 200, true);
        for (String path : new String[]{"welcomeMessage", "chat.first-time", "chat.returning", "title.text",
                "subtitle.text", "sound.key", "particles.color-1", "particles.color-2"}) {
            if (candidate.contains(path) && !candidate.isString(path))
                throw new IllegalArgumentException(path + " must be text");
            if (path.startsWith("particles.") && !candidate.getString(path, "#000000").trim().matches("#[0-9a-fA-F]{6}"))
                throw new IllegalArgumentException(path + " must be a #RRGGBB color");
        }
        range(candidate, "sound.volume", 0, 4, false);
        range(candidate, "sound.pitch", 0.5, 2, false);
        range(candidate, "particles.radius", 0.1, 1.5, false);
        range(candidate, "particles.count", 0, 100, true);
        range(candidate, "particles.duration-ticks", 1, 200, true);
        range(candidate, "particles.delay-ticks", 0, 1200, true);
        for (String phase : new String[]{"fade-in", "stay", "fade-out"})
            range(candidate, "title." + phase + "-ticks", 0, 12000, true);
        Sound nextSound = resolveSound(candidate);
        if (nextSound == null) throw new IllegalArgumentException("Unknown sound.key");
        stopAnimations();
        config = candidate;
        sound = nextSound;
    }

    private static void range(FileConfiguration settings, String path, double min, double max, boolean integer) {
        Object raw = settings.get(path);
        if (raw == null) return;
        if (!(raw instanceof Number n) || !Double.isFinite(n.doubleValue()) || n.doubleValue() < min
                || n.doubleValue() > max || (integer && !(raw instanceof Integer || raw instanceof Long)))
            throw new IllegalArgumentException(path + " must be " + (integer ? "an integer" : "a number") + " from " + min + " to " + max);
    }

    private boolean enabled(String feature) {
        return config.getBoolean(feature + ".enabled", true);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (enabled("chat")) {
            // Ignore bundled audience defaults when upgrading an existing config.
            Object override = config.get(player.hasPlayedBefore() ? "chat.returning" : "chat.first-time", null);
            String template = override instanceof String text && !text.isEmpty() ? text
                : config.getString("welcomeMessage", "&aWelcome, {player}!");
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                template.replace("{player}", player.getName())));
        }
        if (enabled("title") || enabled("subtitle")) showWelcomeTitle(player);
        if (enabled("sound") && sound != null) {
            player.playSound(player.getLocation(), sound, number("sound.volume", 0.6, 0, 4),
                number("sound.pitch", 1, 0.5, 2));
        }
        if (enabled("particles")) startSpiral(player);
    }

    private Particle.DustOptions dust(String key, int fallback) {
        String hex = config.getString("particles." + key, "").trim();
        int rgb = hex.matches("#[0-9a-fA-F]{6}") ? Integer.parseInt(hex.substring(1), 16) : fallback;
        return new Particle.DustOptions(Color.fromRGB(rgb), 0.8f);
    }

    private void startSpiral(Player player) {
        int count = Math.clamp(config.getLong("particles.count", 96), 0, 100);
        if (count == 0) return;
        int ticks = Math.clamp(config.getLong("particles.duration-ticks", 32), 1, 200);
        int delay = Math.clamp(config.getLong("particles.delay-ticks", 20), 0, 1200);
        double radius = number("particles.radius", 0.65, 0.1, 1.5);
        Particle.DustOptions first = dust("color-1", 0x419aff), second = dust("color-2", 0xae60ff);
        UUID id = player.getUniqueId();
        animations.put(id, new BukkitRunnable() {
            int tick, emitted;

            @Override
            public void run() {
                Location eye = player.getEyeLocation();
                Vector forward = eye.getDirection();
                double yaw = Math.toRadians(eye.getYaw());
                Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
                Vector up = right.clone().crossProduct(forward);
                int target = (++tick * count + ticks - 1) / ticks;
                for (; emitted < target; emitted++) {
                    double progress = (double) emitted / Math.max(1, count - 1);
                    double angle = 4 * Math.PI * progress;
                    double r = radius * (0.25 + 0.75 * progress);
                    Location point = eye.clone().add(forward.clone().multiply(2.6 + progress))
                        .add(right.clone().multiply(r * Math.cos(angle))).add(up.clone().multiply(r * Math.sin(angle)));
                    player.spawnParticle(Particle.DUST, point, 1, 0, 0, 0, 0, (emitted & 1) == 0 ? first : second);
                }
                if (tick == ticks) {
                    animations.remove(id);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, delay, 1));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        BukkitTask task = animations.remove(event.getPlayer().getUniqueId());
        if (task != null) task.cancel();
        BukkitTask title = titles.remove(event.getPlayer().getUniqueId());
        if (title != null) title.cancel();
    }

    public void stopAnimations() {
        animations.values().forEach(BukkitTask::cancel);
        animations.clear();
        titles.values().forEach(BukkitTask::cancel);
        titles.clear();
    }

    private void showWelcomeTitle(Player player) {
        int fadeIn = ticks("fade-in", 10), stay = ticks("stay", 60), fadeOut = ticks("fade-out", 20);
        String main = markup("title", DEFAULT_TITLE), sub = markup("subtitle", DEFAULT_SUBTITLE);
        Component first = render(main, "title", player, 0), second = render(sub, "subtitle", player, 0);
        player.showTitle(Title.title(first, second, times(fadeIn, stay, fadeOut)));
        boolean moveMain = moving("title", main), moveSub = moving("subtitle", sub);
        double speed = number("gradient-animation.cycles-per-second", 0.35, 0, 10);
        int interval = Math.clamp(config.getLong("gradient-animation.interval-ticks", 2), 1, 200);
        int lastTick = Math.min(stay - 1, 200);
        if ((!moveMain && !moveSub) || speed == 0 || interval > lastTick) return;
        UUID id = player.getUniqueId();
        titles.put(id, new BukkitRunnable() {
            int elapsed;
            Component previousMain = first, previousSub = second;

            @Override
            public void run() {
                elapsed += interval;
                double offset = 2 * ((elapsed * speed / 20) % 1);
                Component nextMain = moveMain ? render(main, "title", player, offset) : first;
                Component nextSub = moveSub ? render(sub, "subtitle", player, offset) : second;
                if (!nextMain.equals(previousMain)) {
                    // A title packet restarts the client countdown. Skip the completed
                    // fade-in and give it the full remaining stay, even past the cap.
                    player.sendTitlePart(TitlePart.TIMES, times(0, stay - elapsed, fadeOut));
                    player.sendTitlePart(TitlePart.TITLE, nextMain);
                    previousMain = nextMain;
                }
                if (!nextSub.equals(previousSub)) {
                    // A subtitle-only packet does not restart the countdown.
                    player.sendTitlePart(TitlePart.SUBTITLE, nextSub);
                    previousSub = nextSub;
                }
                if (elapsed + interval > lastTick) {
                    titles.remove(id);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, fadeIn + interval, interval));
    }

    private boolean moving(String feature, String markup) {
        return config.getBoolean(feature + ".animate", true) && GRADIENT.matcher(markup).find();
    }

    private String markup(String feature, String fallback) {
        if (!enabled(feature)) return "";
        String template = config.getString(feature + ".text", fallback);
        return LEGACY.matcher(template).replaceAll(match -> {
            String code = match.group(1).toLowerCase(Locale.ROOT);
            if (code.startsWith("#")) return "<reset><" + code + ">";
            int index = CODES.indexOf(code);
            return (index < 16 ? "<reset>" : "") + "<" + TAGS[index] + ">";
        }).replace("{player}", "<player>");
    }

    private Component render(String markup, String feature, Player player, double offset) {
        if (markup.isEmpty()) return Component.empty();
        if (offset != 0) {
            markup = GRADIENT.matcher(markup).replaceAll(match -> {
                double base = match.group(2) == null ? 0 : Double.parseDouble(match.group(2));
                double phase = (Math.clamp(base, -1, 1) + offset + 1) % 2 - 1;
                return match.group(1) + ":" + (float) phase + ">";
            });
        }
        Component text = MiniMessage.miniMessage().deserialize(markup, Placeholder.unparsed("player", player.getName()));
        return Component.empty().decoration(TextDecoration.BOLD, config.getBoolean(feature + ".bold", feature.equals("title"))).append(text);
    }

    private int ticks(String phase, int fallback) {
        return Math.clamp(config.getLong("title." + phase + "-ticks", fallback), 0, 12000);
    }

    private static Title.Times times(int fadeIn, int stay, int fadeOut) {
        return Title.Times.times(Duration.ofMillis(50L * fadeIn), Duration.ofMillis(50L * stay), Duration.ofMillis(50L * fadeOut));
    }

    private float number(String path, double fallback, double min, double max) {
        double value = config.getDouble(path, fallback);
        return (float) (Double.isFinite(value) ? Math.clamp(value, min, max) : fallback);
    }
}
