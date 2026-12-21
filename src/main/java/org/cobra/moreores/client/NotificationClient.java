package org.cobra.moreores.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Formatting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.text.MutableText;
import org.cobra.moreores.MoreOresModInitializer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

public final class NotificationClient {
    private static final String DEFAULT_API_BASE = "https://moreores-central.vercel.app";
    private static final String API_BASE_PROPERTY = "moreores.notifications.baseUrl";
    private static final long POLL_INTERVAL_NANOS = Duration.ofMinutes(10).toNanos();
    private static final int PAGE_SIZE = 50;
    private static final URI MODRINTH_RELEASES_ENDPOINT = URI.create("https://api.modrinth.com/v2/project/moreores-plus-fabric/version?include_changelog=false");
    private static final String MODRINTH_VERSION_PAGE_PREFIX = "https://modrinth.com/mod/moreores-plus-fabric/version/";
    private static final NotificationClient INSTANCE = new NotificationClient();

    private final HttpClient httpClient;
    private final URI apiBase;
    private final URI notificationsEndpoint;
    private final Path cursorFile;
    private final ArrayDeque<ReleaseVersion> pendingReleases = new ArrayDeque<>();
    private final Set<String> queuedReleaseIds = new HashSet<>();
    private final ArrayDeque<Notification> pendingNotifications = new ArrayDeque<>();
    private final Set<Long> queuedIds = new HashSet<>();

    private long lastProcessedId;
    private long nextPollAtNanos;
    private boolean cursorInitialized;
    private boolean polling;
    private boolean fetchFinished;
    private boolean disabled;
    private String lastSeenReleaseId = "";
    private String lastSeenReleasePublished = "";
    private long nextReleasePollAtNanos;
    private boolean releaseCursorInitialized;
    private boolean releasePolling;

    private NotificationClient() {
        this.cursorFile = FabricLoader.getInstance().getConfigDir().resolve("moreores-notifications.properties");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        URI base = null;
        URI endpoint = null;
        try {
            String configuredBase = System.getProperty(API_BASE_PROPERTY, DEFAULT_API_BASE).trim();
            while (configuredBase.endsWith("/")) {
                configuredBase = configuredBase.substring(0, configuredBase.length() - 1);
            }
            base = URI.create(configuredBase);
            if (base.getHost() == null || !("https".equalsIgnoreCase(base.getScheme()) || "http".equalsIgnoreCase(base.getScheme()))) {
                throw new IllegalArgumentException("The notification API base URL must be an HTTP or HTTPS origin.");
            }
            if (base.getRawQuery() != null || base.getRawFragment() != null || (base.getRawPath() != null && !base.getRawPath().isEmpty())) {
                throw new IllegalArgumentException("The notification API base URL must not include a path, query, or fragment.");
            }
            endpoint = URI.create(base.toString() + "/api/v1/notifications/");
        } catch (RuntimeException exception) {
            disabled = true;
            MoreOresModInitializer.LOGGER.error("MoreOres+ notifications are disabled because the API base URL is invalid.", exception);
        }
        this.apiBase = base;
        this.notificationsEndpoint = endpoint;
        loadCursor();
    }

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(INSTANCE::onClientTick);
    }

    private void onClientTick(MinecraftClient client) {
        drainPendingNotifications(client);
        drainPendingReleases(client);
        if (!disabled && !releasePolling && System.nanoTime() >= nextReleasePollAtNanos) {
            releasePolling = true;
            requestModrinthReleases(client);
        }
        if (disabled || polling || !pendingNotifications.isEmpty() || System.nanoTime() < nextPollAtNanos) {
            return;
        }

        polling = true;
        fetchFinished = false;
        Long cursor = cursorInitialized ? lastProcessedId : null;
        requestPage(client, cursor);
    }

    private void requestModrinthReleases(MinecraftClient client) {
        HttpRequest request = HttpRequest.newBuilder(MODRINTH_RELEASES_ENDPOINT)
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .header("User-Agent", "MoreOres+ Central notifications (https://moreores-central.vercel.app)")
                .GET()
                .build();

        httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .whenComplete((response, error) -> {
                    if (error != null) {
                        client.execute(() -> handleModrinthReleaseFailure(error));
                        return;
                    }
                    if (response.statusCode() != 200) {
                        client.execute(() -> handleModrinthReleaseFailure(
                                new IOException("Modrinth release API returned HTTP " + response.statusCode())));
                        return;
                    }
                    try {
                        List<ReleaseVersion> releases = parseModrinthReleases(response.body());
                        client.execute(() -> handleModrinthReleases(client, releases));
                    } catch (RuntimeException exception) {
                        client.execute(() -> handleModrinthReleaseFailure(exception));
                    }
                });
    }

    private List<ReleaseVersion> parseModrinthReleases(String body) {
        JsonArray values = JsonParser.parseString(body).getAsJsonArray();
        List<ReleaseVersion> releases = new ArrayList<>(values.size());
        for (JsonElement value : values) {
            JsonObject item = value.getAsJsonObject();
            String id = releaseString(item, "id");
            String versionNumber = releaseString(item, "version_number");
            String publishedAt = releaseString(item, "date_published");
            String status = releaseString(item, "status");
            if (!"listed".equals(status)) {
                continue;
            }
            if (id.isBlank() || !id.matches("[A-Za-z0-9_-]{1,100}") || versionNumber.isBlank() || publishedAt.isBlank()) {
                continue;
            }
            releases.add(new ReleaseVersion(id, versionNumber, publishedAt));
        }
        releases.sort((left, right) -> right.publishedAt().compareTo(left.publishedAt()));
        return releases;
    }

    private String releaseString(JsonObject item, String key) {
        JsonElement value = item.get(key);
        return value == null || value.isJsonNull() ? "" : value.getAsString();
    }

    private void handleModrinthReleases(MinecraftClient client, List<ReleaseVersion> releases) {
        if (!releaseCursorInitialized) {
            releaseCursorInitialized = true;
            if (!releases.isEmpty()) {
                ReleaseVersion latest = releases.get(0);
                lastSeenReleaseId = latest.id();
                lastSeenReleasePublished = latest.publishedAt();
            }
            saveCursor();
        } else {
            List<ReleaseVersion> unseen = new ArrayList<>();
            int cursorIndex = -1;
            for (int index = 0; index < releases.size(); index++) {
                if (releases.get(index).id().equals(lastSeenReleaseId)) {
                    cursorIndex = index;
                    break;
                }
            }

            if (cursorIndex >= 0) {
                for (int index = cursorIndex - 1; index >= 0; index--) {
                    unseen.add(releases.get(index));
                }
            } else {
                for (ReleaseVersion release : releases) {
                    if (lastSeenReleasePublished.isBlank()
                            || release.publishedAt().compareTo(lastSeenReleasePublished) > 0) {
                        unseen.add(release);
                    }
                }
                unseen.sort((left, right) -> left.publishedAt().compareTo(right.publishedAt()));
            }

            for (ReleaseVersion release : unseen) {
                if (queuedReleaseIds.add(release.id())) {
                    pendingReleases.addLast(release);
                }
            }
        }

        releasePolling = false;
        nextReleasePollAtNanos = System.nanoTime() + POLL_INTERVAL_NANOS;
        drainPendingReleases(client);
    }

    private void drainPendingReleases(MinecraftClient client) {
        if (client.player == null) {
            return;
        }
        while (!pendingReleases.isEmpty()) {
            ReleaseVersion release = pendingReleases.removeFirst();
            client.inGameHud.getChatHud().addMessage(toReleaseChatMessage(release));
            lastSeenReleaseId = release.id();
            lastSeenReleasePublished = release.publishedAt();
            releaseCursorInitialized = true;
            queuedReleaseIds.remove(release.id());
            saveCursor();
        }
    }

    private void handleModrinthReleaseFailure(Throwable error) {
        MoreOresModInitializer.LOGGER.warn("Could not retrieve MoreOres+ releases from Modrinth; will retry later.", error);
        releasePolling = false;
        nextReleasePollAtNanos = System.nanoTime() + POLL_INTERVAL_NANOS;
    }
    private void requestPage(MinecraftClient client, Long afterId) {
        String query = afterId == null ? "" : "?after_id=" + afterId + "&limit=" + PAGE_SIZE;
        URI requestUri = URI.create(notificationsEndpoint.toString() + query);
        HttpRequest request = HttpRequest.newBuilder(requestUri)
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .header("User-Agent", "MoreOres+ Central notifications")
                .GET()
                .build();

        httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .whenComplete((response, error) -> {
                    if (error != null) {
                        client.execute(() -> handleFailure(client, error));
                        return;
                    }
                    if (response.statusCode() != 200) {
                        client.execute(() -> handleFailure(client, new IOException("Notification API returned HTTP " + response.statusCode())));
                        return;
                    }
                    try {
                        Page page = parsePage(response.body());
                        client.execute(() -> handlePage(client, afterId, page));
                    } catch (RuntimeException exception) {
                        client.execute(() -> handleFailure(client, exception));
                    }
                });
    }

    private Page parsePage(String body) {
        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        JsonArray values = root.getAsJsonArray("items");
        long nextCursor = root.get("next_cursor").getAsLong();
        boolean hasMore = root.get("has_more").getAsBoolean();
        List<Notification> notifications = new ArrayList<>(values.size());

        for (JsonElement value : values) {
            JsonObject item = value.getAsJsonObject();
            notifications.add(new Notification(
                    item.get("id").getAsLong(),
                    item.get("type").getAsString(),
                    item.get("title").getAsString(),
                    item.get("summary").getAsString(),
                    item.get("priority").getAsString(),
                    item.get("url").getAsString()
            ));
        }
        return new Page(notifications, nextCursor, hasMore);
    }

    private void handlePage(MinecraftClient client, Long requestedAfterId, Page page) {
        if (requestedAfterId == null && page.notifications().isEmpty() && !cursorInitialized) {
            lastProcessedId = Math.max(0, page.nextCursor());
            cursorInitialized = true;
            saveCursor();
        }

        for (Notification notification : page.notifications()) {
            if (notification.id() > lastProcessedId && queuedIds.add(notification.id())) {
                pendingNotifications.addLast(notification);
            }
        }
        drainPendingNotifications(client);

        if (page.hasMore()) {
            long priorCursor = requestedAfterId == null ? -1 : requestedAfterId;
            if (page.nextCursor() <= priorCursor) {
                handleFailure(client, new IOException("Notification API returned a non-advancing cursor."));
                return;
            }
            requestPage(client, page.nextCursor());
            return;
        }

        fetchFinished = true;
        nextPollAtNanos = System.nanoTime() + POLL_INTERVAL_NANOS;
        if (pendingNotifications.isEmpty()) {
            polling = false;
        }
    }

    private void drainPendingNotifications(MinecraftClient client) {
        if (client.player == null) {
            return;
        }

        while (!pendingNotifications.isEmpty()) {
            Notification notification = pendingNotifications.peekFirst();
            if (notification.id() > lastProcessedId) {
                client.inGameHud.getChatHud().addMessage(toChatMessage(notification));
                lastProcessedId = notification.id();
                cursorInitialized = true;
                saveCursor();
            }
            pendingNotifications.removeFirst();
            queuedIds.remove(notification.id());
        }

        if (fetchFinished) {
            polling = false;
        }
    }

    private Text toChatMessage(Notification notification) {
        URI url = trustedNotificationUrl(notification.url());
        Formatting color = priorityColor(notification.priority());
        MutableText prefix = Text.literal("[MoreOres+ Central] ").formatted(Formatting.AQUA, Formatting.BOLD);
        Text kind;
        String action;

        if ("poll".equals(notification.type())) {
            kind = Text.literal("New poll: ").formatted(Formatting.LIGHT_PURPLE);
            action = "[Vote]";
        } else {
            String priorityLabel = switch (notification.priority()) {
                case "critical" -> "[CRITICAL] ";
                case "important" -> "[IMPORTANT] ";
                default -> "[Announcement] ";
            };
            kind = Text.literal(priorityLabel).formatted(color, Formatting.BOLD);
            action = "[Read]";
        }

        MutableText title = linkedText(notification.title(), url, color);
        MutableText message = prefix.append(kind).append(title);
        if (!notification.summary().isBlank()) {
            message = message.append(Text.literal(" — " + notification.summary()).formatted(Formatting.GRAY));
        }
        return message.append(Text.literal(" ")).append(linkedText(action, url, Formatting.AQUA));
    }

    private Text toReleaseChatMessage(ReleaseVersion release) {
        URI url = URI.create(MODRINTH_VERSION_PAGE_PREFIX + release.id());
        MutableText message = Text.literal("[MoreOres+ Central] ").formatted(Formatting.AQUA, Formatting.BOLD)
                .append(Text.literal("New version released: ").formatted(Formatting.GREEN))
                .append(linkedText(release.versionNumber(), url, Formatting.YELLOW));
        return message.append(Text.literal(" ")).append(linkedText("[Download]", url, Formatting.AQUA));
    }
    private MutableText linkedText(String text, URI url, Formatting color) {
        MutableText component = Text.literal(text).styled(style -> style.withColor(color).withUnderline(url != null));
        return url == null ? component : component.styled(style -> style.withClickEvent(new ClickEvent.OpenUrl(url)));
    }

    private URI trustedNotificationUrl(String value) {
        try {
            URI uri = URI.create(value);
            if (uri.getHost() == null
                    || !uri.getHost().equalsIgnoreCase(apiBase.getHost())
                    || !uri.getScheme().equalsIgnoreCase(apiBase.getScheme())
                    || uri.getPort() != apiBase.getPort()) {
                MoreOresModInitializer.LOGGER.warn("Ignoring notification link outside the configured MoreOres+ Central host.");
                return null;
            }
            return uri;
        } catch (RuntimeException exception) {
            MoreOresModInitializer.LOGGER.warn("Ignoring an invalid notification link.", exception);
            return null;
        }
    }

    private Formatting priorityColor(String priority) {
        return switch (priority) {
            case "critical" -> Formatting.RED;
            case "important" -> Formatting.YELLOW;
            default -> Formatting.GRAY;
        };
    }

    private void handleFailure(MinecraftClient client, Throwable error) {
        MoreOresModInitializer.LOGGER.warn("Could not retrieve MoreOres+ Central notifications; will retry later.", error);
        fetchFinished = true;
        nextPollAtNanos = System.nanoTime() + POLL_INTERVAL_NANOS;
        drainPendingNotifications(client);
        if (pendingNotifications.isEmpty()) {
            polling = false;
        }
    }

    private void loadCursor() {
        if (!Files.exists(cursorFile)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(cursorFile)) {
            properties.load(input);
            releaseCursorInitialized = Boolean.parseBoolean(properties.getProperty("releaseInitialized", "false"));
            lastSeenReleaseId = properties.getProperty("lastSeenReleaseId", "");
            lastSeenReleasePublished = properties.getProperty("lastSeenReleasePublished", "");
            if (Boolean.parseBoolean(properties.getProperty("initialized", "false"))) {
                lastProcessedId = Math.max(0, Long.parseLong(properties.getProperty("lastProcessedId", "0")));
                cursorInitialized = true;
            }
        } catch (IOException | RuntimeException exception) {
            MoreOresModInitializer.LOGGER.warn("Could not read the MoreOres+ notification cursor; starting a fresh cursor.", exception);
            lastProcessedId = 0;
            cursorInitialized = false;
        }
    }

    private void saveCursor() {
        Properties properties = new Properties();
        properties.setProperty("initialized", Boolean.toString(cursorInitialized));
        properties.setProperty("lastProcessedId", Long.toString(lastProcessedId));
        properties.setProperty("releaseInitialized", Boolean.toString(releaseCursorInitialized));
        properties.setProperty("lastSeenReleaseId", lastSeenReleaseId);
        properties.setProperty("lastSeenReleasePublished", lastSeenReleasePublished);
        Path temporaryFile = null;
        try {
            Files.createDirectories(cursorFile.getParent());
            temporaryFile = Files.createTempFile(cursorFile.getParent(), "moreores-notifications-", ".tmp");
            try (OutputStream output = Files.newOutputStream(temporaryFile)) {
                properties.store(output, "MoreOres+ Central notification cursor");
            }
            try {
                Files.move(temporaryFile, cursorFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryFile, cursorFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            MoreOresModInitializer.LOGGER.warn("Could not save the MoreOres+ notification cursor.", exception);
        } finally {
            if (temporaryFile != null) {
                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException exception) {
                    MoreOresModInitializer.LOGGER.debug("Could not remove a temporary notification cursor file.", exception);
                }
            }
        }
    }

    private record Notification(long id, String type, String title, String summary, String priority, String url) {
    }

    private record ReleaseVersion(String id, String versionNumber, String publishedAt) {
    }

    private record Page(List<Notification> notifications, long nextCursor, boolean hasMore) {
    }
}
