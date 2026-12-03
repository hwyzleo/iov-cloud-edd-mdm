package net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyDimensions;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * 车型车体图资源包快照与包内路径策略（Product 子域，MDM-DSN-CR-042 §3.5、F32）
 * <p>
 * snapshotHash 对排序后的 assetId + version + currentObjectId + currentEtag（有适用选装条件时追加 appliesToHash）
 * 规范化清单计算 SHA-256；
 * packagePath 一律使用 assets/{assetId}-{assetVersion}.{verifiedExt} 的系统生成安全相对路径，
 * 原始文件名、绝对路径、..、反斜杠与控制字符不得进入包内路径。
 *
 * @author hwyz_leo
 */
@Component
public class VehicleBodySnapshotPolicy {

    private static final String PATH_PREFIX = "assets/";
    private static final String MANIFEST_PATH = "manifest.json";
    private static final int MAX_PATH_LENGTH = 512;
    private static final int MAX_SAFE_SEGMENT_LENGTH = 128;

    /**
     * 计算资源清单快照摘要。
     *
     * @param assets 参与快照的资源（顺序无关，内部按 assetId 排序）
     * @return snapshotHash
     */
    public String snapshotHash(List<VehicleBodyAsset> assets) {
        List<VehicleBodyAsset> ordered = assets.stream()
                .sorted(Comparator.comparing(VehicleBodyAsset::getId))
                .toList();
        StringBuilder builder = new StringBuilder(ordered.size() * 128);
        for (VehicleBodyAsset asset : ordered) {
            builder.append(asset.getId()).append('|')
                    .append(asset.getVersion()).append('|')
                    .append(nullToEmpty(asset.getCurrentObjectId())).append('|')
                    .append(nullToEmpty(asset.getCurrentEtag()));
            if (asset.getAppliesToHash() != null) {
                builder.append('|').append(asset.getAppliesToHash());
            }
            builder.append('\n');
        }
        return VehicleBodyDimensions.sha256Hex(builder.toString());
    }

    /**
     * 生成资源在包内的安全相对路径。
     *
     * @param assetId      资源主键
     * @param assetVersion 资源业务版本
     * @param contentType  已核验 MIME
     * @return 包内路径
     */
    public String packagePath(Long assetId, Integer assetVersion, String contentType) {
        if (assetId == null || assetVersion == null) {
            throw new IllegalArgumentException("assetId 与 assetVersion 不能为空");
        }
        String extension = extensionOf(contentType);
        return PATH_PREFIX + assetId + "-" + assetVersion + "." + extension;
    }

    /**
     * manifest.json 固定位于包根目录。
     *
     * @return manifest 路径
     */
    public String manifestPath() {
        return MANIFEST_PATH;
    }

    /**
     * 校验并规范化外部传入的相对路径，拒绝绝对路径、..、反斜杠与控制字符。
     * <p>
     * 本方法只用于防御式校验：MDM 生成路径不依赖任何外部输入。
     *
     * @param path 相对路径
     * @return 规范化后的路径
     */
    public String requireSafeRelativePath(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("包内路径不能为空");
        }
        String trimmed = path.trim();
        if (trimmed.length() > MAX_PATH_LENGTH) {
            throw new IllegalArgumentException("包内路径长度超过 " + MAX_PATH_LENGTH);
        }
        if (trimmed.startsWith("/") || trimmed.startsWith("\\") || trimmed.contains("\\")
                || trimmed.contains("..") || trimmed.contains(":") || trimmed.startsWith("~")) {
            throw new IllegalArgumentException("包内路径包含非法片段: " + trimmed);
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c < 0x20 || c == 0x7F) {
                throw new IllegalArgumentException("包内路径包含控制字符");
            }
        }
        for (String segment : trimmed.split("/")) {
            if (segment.isBlank() || segment.length() > MAX_SAFE_SEGMENT_LENGTH) {
                throw new IllegalArgumentException("包内路径片段非法: " + trimmed);
            }
        }
        return trimmed;
    }

    /**
     * 按已核验 MIME 推导包内扩展名，未知类型直接拒绝。
     *
     * @param contentType MIME
     * @return 扩展名
     */
    public String extensionOf(String contentType) {
        if (contentType == null) {
            throw new IllegalArgumentException("contentType 不能为空");
        }
        return switch (contentType.toLowerCase()) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> throw new IllegalArgumentException("不支持的图片 MIME: " + contentType);
        };
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

}
