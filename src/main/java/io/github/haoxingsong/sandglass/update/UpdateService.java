package io.github.haoxingsong.sandglass.update;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;

/**
 * 通过 GitHub Releases 检查并下载新版本安装包。
 */
public final class UpdateService {

    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/haoxingsong/sandglass/releases/latest";

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String currentVersion;

    public UpdateService(String currentVersion) {
        this.currentVersion = currentVersion;
    }

    /**
     * 查询最新发布版本；没有更新或没有可用的 .msi 安装包时返回 empty。
     */
    public Optional<UpdateInfo> check() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(LATEST_RELEASE_API))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Sandglass-Updater")
                .timeout(Duration.ofSeconds(12))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("服务器返回 " + response.statusCode());
        }

        JsonNode root = mapper.readTree(response.body());
        String tag = root.path("tag_name").asText("");
        String version = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
        if (version.isBlank()) {
            throw new IOException("发布信息缺少版本号");
        }
        if (compareVersions(version, currentVersion) <= 0) {
            return Optional.empty();
        }

        String downloadUrl = null;
        long size = 0;
        for (JsonNode asset : root.path("assets")) {
            String name = asset.path("name").asText("");
            if (name.toLowerCase(Locale.ROOT).endsWith(".msi")) {
                downloadUrl = asset.path("browser_download_url").asText(null);
                size = asset.path("size").asLong(0);
                break;
            }
        }
        if (downloadUrl == null || downloadUrl.isBlank()) {
            return Optional.empty();
        }

        return Optional.of(new UpdateInfo(version, root.path("body").asText(""),
                downloadUrl, size, root.path("html_url").asText("")));
    }

    /**
     * 下载安装包到 target，进度回调为 0–1。cancelled 返回 true 时中止并抛出 IOException。
     */
    public Path download(UpdateInfo info, Path target, DoubleConsumer progress,
                         BooleanSupplier cancelled) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(info.downloadUrl()))
                .header("User-Agent", "Sandglass-Updater")
                .GET()
                .build();

        HttpResponse<InputStream> response = client.send(request,
                HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() != 200) {
            throw new IOException("下载失败，服务器返回 " + response.statusCode());
        }

        long total = response.headers().firstValueAsLong("Content-Length")
                .orElse(info.downloadSize());

        Files.createDirectories(target.getParent());
        try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            long received = 0;
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (cancelled.getAsBoolean()) {
                    throw new IOException("已取消下载");
                }
                out.write(buffer, 0, read);
                received += read;
                if (progress != null && total > 0) {
                    progress.accept(Math.min(1.0, (double) received / total));
                }
            }
        }
        return target;
    }

    /**
     * 比较形如 1.2.10 的版本号，返回正数表示 a 比 b 新。
     */
    public static int compareVersions(String a, String b) {
        String[] left = normalize(a);
        String[] right = normalize(b);
        int length = Math.max(left.length, right.length);
        for (int i = 0; i < length; i++) {
            int x = i < left.length ? parsePart(left[i]) : 0;
            int y = i < right.length ? parsePart(right[i]) : 0;
            if (x != y) {
                return Integer.compare(x, y);
            }
        }
        return 0;
    }

    private static String[] normalize(String version) {
        if (version == null) {
            return new String[0];
        }
        String value = version.trim();
        if (value.startsWith("v") || value.startsWith("V")) {
            value = value.substring(1);
        }
        int suffix = value.indexOf('-');
        if (suffix > 0) {
            value = value.substring(0, suffix);
        }
        return value.isEmpty() ? new String[0] : value.split("\\.");
    }

    private static int parsePart(String part) {
        try {
            return Integer.parseInt(part.replaceAll("[^0-9].*$", ""));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
