package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.zip;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyObjectTransferGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackagePublishConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyPackageItem;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy.VehicleBodySnapshotPolicy;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyPackageProperties;
import org.springframework.stereotype.Component;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 车型车体图资源包 ZIP 构建器（Product 子域，MDM-DSN-CR-042 F32 / §4.4；MDM-DSN-CR-043 §11.4）
 * <p>
 * 全程流式写入本地临时文件，禁止把整包或整图加载进内存：
 * - 每个条目按快照冻结的源对象地址读取并实际计算逐文件 SHA-256；
 * - 条目路径一律由 {@link VehicleBodySnapshotPolicy} 生成，原始文件名不进入 ZIP；
 * - manifest.json 固定位于根目录，schemaVersion=2，字段顺序固定，每个资源项输出 appliesTo（无条件下为空数组），
 *   条目时间戳取资源包创建时间，保证同 packageId 重建字节稳定；
 * - 整包 SHA-256 在写出过程中同步计算，不依赖 OSS ETag。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehicleBodyPackageZipBuilder {

    /**
     * manifest schema 版本（CR-043 起为 2，新增 appliesTo）
     */
    public static final int MANIFEST_SCHEMA_VERSION = 2;

    private static final int BUFFER_SIZE = 8192;

    private final VehicleBodyObjectTransferGateway vehicleBodyObjectTransferGateway;
    private final VehicleBodySnapshotPolicy vehicleBodySnapshotPolicy;
    private final VehicleBodyPackageProperties vehicleBodyPackageProperties;
    private final ObjectMapper objectMapper;

    /**
     * 构建 ZIP 临时文件。
     *
     * @param vehicleBodyPackage 冻结后的资源包聚合（含 PackageItem 快照）
     * @return 构建结果（临时文件、整包摘要、逐文件摘要）
     * @throws IOException 读取源图片或写文件失败
     */
    public VehicleBodyPackageZipBuildResult build(VehicleBodyPackage vehicleBodyPackage) throws IOException {
        List<VehicleBodyPackageItem> items = vehicleBodyPackage.getItems();
        if (items == null || items.isEmpty()) {
            throw new VehicleBodyPackagePublishConflictException(
                    "资源包[" + vehicleBodyPackage.getPackageId() + "]快照为空，拒绝生成 ZIP");
        }
        Path tempFile = createTempFile(vehicleBodyPackage.getPackageId());
        long maxSizeBytes = vehicleBodyPackageProperties.getMaxSizeBytes();
        long fixedTimestamp = vehicleBodyPackage.getCreateTime() == null
                ? 0L : truncateToSecond(vehicleBodyPackage.getCreateTime());
        Map<Long, String> fileSha256 = new LinkedHashMap<>();
        String manifestSha256;
        long totalBytes;
        String packageSha256;
        try {
            MessageDigest packageDigest = sha256();
            try (OutputStream fileOut = Files.newOutputStream(tempFile);
                 CountingOutputStream counting = new CountingOutputStream(fileOut, maxSizeBytes);
                 DigestOutputStream digestOut = new DigestOutputStream(counting, packageDigest);
                 ZipOutputStream zipOut = new ZipOutputStream(new BufferedOutputStream(digestOut, BUFFER_SIZE))) {
                zipOut.setLevel(java.util.zip.Deflater.DEFAULT_COMPRESSION);
                for (VehicleBodyPackageItem item : items) {
                    String path = vehicleBodySnapshotPolicy.requireSafeRelativePath(item.getPackagePath());
                    String sha256Hex = writeImageEntry(zipOut, item, path, fixedTimestamp);
                    fileSha256.put(item.getAssetId(), sha256Hex);
                    item.setFileSha256(sha256Hex);
                }
                byte[] manifest = buildManifest(vehicleBodyPackage, items, fileSha256);
                manifestSha256 = HexFormat.of().formatHex(sha256().digest(manifest));
                writeEntry(zipOut, vehicleBodySnapshotPolicy.manifestPath(), manifest, fixedTimestamp);
                zipOut.finish();
                // 先 flush 缓冲链，保证计数流与摘要流已收齐全部字节
                zipOut.flush();
                totalBytes = counting.getCount();
                packageSha256 = HexFormat.of().formatHex(packageDigest.digest());
            }
        } catch (IOException | RuntimeException e) {
            deleteQuietly(tempFile);
            throw e;
        }
        return VehicleBodyPackageZipBuildResult.builder()
                .file(tempFile)
                .sizeBytes(totalBytes)
                .sha256(packageSha256)
                .manifestSha256(manifestSha256)
                .fileSha256(fileSha256)
                .build();
    }

    private String writeImageEntry(ZipOutputStream zipOut, VehicleBodyPackageItem item, String path,
                                   long fixedTimestamp) throws IOException {
        MessageDigest fileDigest = sha256();
        zipOut.putNextEntry(createEntry(path, fixedTimestamp));
        try (InputStream inputStream = vehicleBodyObjectTransferGateway.open(item.getSourceAccessUrl())) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                zipOut.write(buffer, 0, read);
                fileDigest.update(buffer, 0, read);
            }
        }
        zipOut.closeEntry();
        return HexFormat.of().formatHex(fileDigest.digest());
    }

    private void writeEntry(ZipOutputStream zipOut, String path, byte[] content, long fixedTimestamp)
            throws IOException {
        zipOut.putNextEntry(createEntry(path, fixedTimestamp));
        zipOut.write(content);
        zipOut.closeEntry();
    }

    private byte[] buildManifest(VehicleBodyPackage vehicleBodyPackage, List<VehicleBodyPackageItem> items,
                                 Map<Long, String> fileSha256) throws IOException {
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("schemaVersion", MANIFEST_SCHEMA_VERSION);
        manifest.put("packageId", vehicleBodyPackage.getPackageId());
        manifest.put("packageVersion", vehicleBodyPackage.getPackageVersion());
        manifest.put("modelCode", vehicleBodyPackage.getModelCode());
        manifest.put("bodyColorOptionCode", vehicleBodyPackage.getBodyColorOptionCode());
        manifest.put("snapshotHash", vehicleBodyPackage.getSnapshotHash());
        List<Map<String, Object>> assetNodes = new java.util.ArrayList<>(items.size());
        for (VehicleBodyPackageItem item : items) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("assetId", item.getAssetId());
            node.put("assetVersion", item.getAssetVersion());
            node.put("variantCode", item.getVariantCode());
            node.put("viewCode", item.getViewCode() == null ? null : item.getViewCode().name());
            node.put("stateCode", item.getStateCode() == null ? null : item.getStateCode().name());
            node.put("assetRole", item.getAssetRole() == null ? null : item.getAssetRole().name());
            node.put("sortOrder", item.getSortOrder());
            node.put("appliesTo", appliesToOf(item.getAppliesToOptionCodes()));
            node.put("path", item.getPackagePath());
            node.put("contentType", item.getContentType());
            node.put("sizeBytes", item.getSizeBytes());
            node.put("width", item.getWidth());
            node.put("height", item.getHeight());
            node.put("sha256", fileSha256.get(item.getAssetId()));
            assetNodes.add(node);
        }
        manifest.put("assets", assetNodes);
        return objectMapper.writeValueAsBytes(manifest);
    }

    private ZipEntry createEntry(String path, long fixedTimestamp) {        ZipEntry entry = new ZipEntry(path);
        entry.setTime(fixedTimestamp);
        return entry;
    }

    private Path createTempFile(String packageId) throws IOException {
        Path directory = vehicleBodyPackageProperties.getTempDirectory();
        if (directory == null) {
            return Files.createTempFile("vehicle-body-" + sanitize(packageId) + "-", ".zip");
        }
        Files.createDirectories(directory);
        return Files.createTempFile(directory, "vehicle-body-" + sanitize(packageId) + "-", ".zip");
    }

    private static String sanitize(String packageId) {
        return packageId == null ? "unknown" : packageId.replaceAll("[^A-Za-z0-9-]", "");
    }

    private static long truncateToSecond(Date date) {
        return date.getTime() / 1000L * 1000L;
    }

    /**
     * 快照项冻结的适用选装条件转 manifest 数组，无条件下返回空数组。
     *
     * @param json 规范化 JSON 数组串
     * @return 条件码列表
     */
    private static List<String> appliesToOf(String json) {
        VehicleBodyOverlayCondition condition = VehicleBodyOverlayCondition.restore(json);
        return condition == null ? List.of() : condition.getOptionCodes();
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("清理临时 ZIP 失败: {}", path, e);
        }
    }

    /**
     * 计数输出流：超过整包上限立即失败，避免生成超大包。
     */
    private static final class CountingOutputStream extends OutputStream {

        private final OutputStream delegate;
        private final long limit;
        private long count;

        private CountingOutputStream(OutputStream delegate, long limit) {
            this.delegate = delegate;
            this.limit = limit;
        }

        @Override
        public void write(int b) throws IOException {
            ensureWithinLimit(1);
            delegate.write(b);
            count++;
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            ensureWithinLimit(len);
            delegate.write(b, off, len);
            count += len;
        }

        @Override
        public void flush() throws IOException {
            delegate.flush();
        }

        @Override
        public void close() throws IOException {
            delegate.close();
        }

        private void ensureWithinLimit(int delta) {
            if (count + delta > limit) {
                throw new VehicleBodyPackagePublishConflictException(
                        "资源包大小超过配置上限 " + limit + " 字节");
            }
        }

        private long getCount() {
            return count;
        }

    }

}
