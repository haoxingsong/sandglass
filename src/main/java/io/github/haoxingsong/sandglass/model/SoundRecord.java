package io.github.haoxingsong.sandglass.model;

/**
 * 用户导入的自定义提示音记录（文件位于数据目录 sounds/ 下）。
 */
public record SoundRecord(String id, String name, String fileName) {
}
