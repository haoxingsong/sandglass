package io.github.haoxingsong.sandglass.update;

/**
 * 一条可用的更新信息（来自 GitHub Releases）。
 */
public record UpdateInfo(String version, String notes, String downloadUrl, long downloadSize,
                         String pageUrl) {
}
