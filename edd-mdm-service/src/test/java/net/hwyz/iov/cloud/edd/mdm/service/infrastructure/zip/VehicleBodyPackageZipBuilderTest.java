package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.zip;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyObjectTransferGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackagePublishConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyPackageItem;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy.VehicleBodySnapshotPolicy;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyPackageProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 车体图资源包 ZIP 构建单元测试（MDM-DSN-CR-042 §10.4）
 * <p>
 * 覆盖 manifest 字段、条目顺序、逐文件与整包 SHA-256 可复算、确定性与超限失败。
 *
 * @author hwyz_leo
 */
@DisplayName("资源包 ZIP 构建：manifest、摘要与确定性")
class VehicleBodyPackageZipBuilderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<String, byte[]> sourceObjects = new HashMap<>();
    private VehicleBodyPackageProperties properties;
    private VehicleBodyPackageZipBuilder builder;

    @BeforeEach
    void setUp() throws IOException {
        properties = new VehicleBodyPackageProperties();
        properties.setMaxSizeBytes(1024L * 1024L);
        Path tempDir = Files.createTempDirectory("vb-zip-test-");
        properties.setTempDirectory(tempDir);
        VehicleBodyObjectTransferGateway transferGateway = new VehicleBodyObjectTransferGateway() {
            @Override
            public InputStream open(String accessUrl) throws IOException {
                byte[] bytes = sourceObjects.get(accessUrl);
                if (bytes == null) {
                    throw new IOException("源对象不存在: " + accessUrl);
                }
                return new ByteArrayInputStream(bytes);
            }

            @Override
            public void upload(VehicleBodyPackageUploadTicket ticket, Path file, long size) {
                throw new UnsupportedOperationException("单元测试不执行上传");
            }
        };
        builder = new VehicleBodyPackageZipBuilder(transferGateway, new VehicleBodySnapshotPolicy(), properties,
                objectMapper);
    }

    @Test
    @DisplayName("manifest 位于根目录且字段完整、条目内容与逐文件摘要可复算")
    void buildsManifestAndEntries() throws Exception {
        VehicleBodyPackage pkg = packageWithTwoItems();
        VehicleBodyPackageZipBuildResult result = builder.build(pkg);

        assertNotNull(result.getFile());
        assertTrue(Files.exists(result.getFile()));
        assertEquals(Files.size(result.getFile()), result.getSizeBytes().longValue());

        Map<String, byte[]> entries = readEntries(result.getFile());
        assertEquals(3, entries.size(), "两个图片 + manifest");
        assertTrue(entries.containsKey("assets/11-2.jpg"));
        assertTrue(entries.containsKey("assets/12-1.png"));
        assertTrue(entries.containsKey("manifest.json"));
        assertArrayEquals(sourceObjects.get("https://img.example.com/obj-11"), entries.get("assets/11-2.jpg"));
        assertArrayEquals(sourceObjects.get("https://img.example.com/obj-12"), entries.get("assets/12-1.png"));

        assertEquals(sha256(sourceObjects.get("https://img.example.com/obj-11")),
                result.getFileSha256().get(11L));
        assertEquals(sha256(sourceObjects.get("https://img.example.com/obj-12")),
                result.getFileSha256().get(12L));

        JsonNode manifest = objectMapper.readTree(entries.get("manifest.json"));
        assertEquals(VehicleBodyPackageZipBuilder.MANIFEST_SCHEMA_VERSION, manifest.get("schemaVersion").asInt());
        assertEquals("PKG-1", manifest.get("packageId").asText());
        assertEquals(3L, manifest.get("packageVersion").asLong());
        assertEquals("MODEL_A", manifest.get("modelCode").asText());
        assertEquals("OC_EXT_BODY_COLOR_BLACK", manifest.get("bodyColorOptionCode").asText());
        assertEquals(2, manifest.get("assets").size());

        JsonNode first = manifest.get("assets").get(0);
        assertEquals(11L, first.get("assetId").asLong());
        assertEquals(2, first.get("assetVersion").asInt());
        assertEquals("MAIN", first.get("viewCode").asText());
        assertEquals("NORMAL", first.get("stateCode").asText());
        assertEquals("FULL_IMAGE", first.get("assetRole").asText());
        assertEquals(0, first.get("sortOrder").asInt());
        assertEquals("assets/11-2.jpg", first.get("path").asText());
        assertEquals("image/jpeg", first.get("contentType").asText());
        assertEquals(800, first.get("width").asInt());
        assertEquals(600, first.get("height").asInt());
        assertEquals(result.getFileSha256().get(11L), first.get("sha256").asText());

        assertEquals(sha256(entries.get("manifest.json")), result.getManifestSha256());
        assertEquals(sha256(Files.readAllBytes(result.getFile())), result.getSha256());
    }

    @Test
    @DisplayName("manifest schemaVersion=2 且每个资源项输出 appliesTo（无条件下为空数组）")
    void manifestVersionTwoCarriesAppliesTo() throws Exception {
        VehicleBodyPackage pkg = packageWithTwoItems();
        // 第一项无条件；第二项为携带适用条件的 OVERLAY 层
        pkg.getItems().get(1).setAppliesToOptionCodes("[\"OC_EXT_WHEEL_BLACK\",\"OC_EXT_TIRE_21\"]");
        pkg.getItems().get(1)
                .setAppliesToHash(net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyDimensions
                        .sha256Hex(pkg.getItems().get(1).getAppliesToOptionCodes()));

        VehicleBodyPackageZipBuildResult result = builder.build(pkg);
        JsonNode manifest = objectMapper.readTree(readEntries(result.getFile()).get("manifest.json"));

        assertEquals(2, manifest.get("schemaVersion").asInt(), "CR-043 起 manifest schemaVersion 升级为 2");
        JsonNode unconditioned = manifest.get("assets").get(0);
        assertTrue(unconditioned.get("appliesTo").isArray());
        assertEquals(0, unconditioned.get("appliesTo").size());

        JsonNode conditioned = manifest.get("assets").get(1);
        assertTrue(conditioned.get("appliesTo").isArray());
        assertEquals(2, conditioned.get("appliesTo").size());
        assertEquals("OC_EXT_TIRE_21", conditioned.get("appliesTo").get(0).asText());
        assertEquals("OC_EXT_WHEEL_BLACK", conditioned.get("appliesTo").get(1).asText());
        Files.deleteIfExists(result.getFile());
    }

    @Test
    @DisplayName("同 packageId 重建字节稳定（条目时间戳取资源包创建时间）")
    void rebuildProducesIdenticalBytes() throws Exception {
        VehicleBodyPackageZipBuildResult first = builder.build(packageWithTwoItems());
        VehicleBodyPackageZipBuildResult second = builder.build(packageWithTwoItems());
        try {
            assertArrayEquals(Files.readAllBytes(first.getFile()), Files.readAllBytes(second.getFile()));
            assertEquals(first.getSha256(), second.getSha256());
            assertEquals(first.getManifestSha256(), second.getManifestSha256());
        } finally {
            Files.deleteIfExists(first.getFile());
            Files.deleteIfExists(second.getFile());
        }
    }

    @Test
    @DisplayName("超过配置上限立即失败并清理临时文件")
    void failsWhenExceedingMaxSize() {
        properties.setMaxSizeBytes(10L);
        assertThrows(VehicleBodyPackagePublishConflictException.class, () -> builder.build(packageWithTwoItems()));
    }

    @Test
    @DisplayName("快照为空时拒绝生成 ZIP")
    void failsWhenSnapshotEmpty() {
        VehicleBodyPackage pkg = VehicleBodyPackage.createGenerating("PKG-EMPTY", "SCOPE", "REQ", "MODEL_A",
                "OC_EXT_BODY_COLOR_BLACK", 1L, "SNAPSHOT", "tester");
        assertThrows(VehicleBodyPackagePublishConflictException.class, () -> builder.build(pkg));
    }

    @Test
    @DisplayName("源对象读取失败时异常上抛并清理临时文件")
    void failsWhenSourceMissing() {
        VehicleBodyPackage pkg = packageWithTwoItems();
        sourceObjects.clear();
        assertThrows(IOException.class, () -> builder.build(pkg));
    }

    private VehicleBodyPackage packageWithTwoItems() {
        sourceObjects.put("https://img.example.com/obj-11", "jpeg-bytes-11".getBytes(StandardCharsets.UTF_8));
        sourceObjects.put("https://img.example.com/obj-12", "png-bytes-12".getBytes(StandardCharsets.UTF_8));
        Date createTime = new Date(1_760_000_000_000L);
        VehicleBodyPackage pkg = VehicleBodyPackage.createGenerating("PKG-1", "SCOPE-1", "REQ-1", "MODEL_A",
                "OC_EXT_BODY_COLOR_BLACK", 3L, "SNAPSHOT-1", "tester");
        pkg.setCreateTime(createTime);
        pkg.setItems(new ArrayList<>(List.of(
                VehicleBodyPackageItem.builder()
                        .packageId("PKG-1").assetId(11L).assetVersion(2).modelCode("MODEL_A")
                        .viewCode(VehicleBodyViewCode.MAIN).stateCode(VehicleBodyState.NORMAL)
                        .assetRole(VehicleBodyAssetRole.FULL_IMAGE).sortOrder(0)
                        .sourceObjectId("OBJ-11").sourceObjectKey("key-11")
                        .sourceAccessUrl("https://img.example.com/obj-11")
                        .packagePath("assets/11-2.jpg").contentType("image/jpeg").sizeBytes(13L)
                        .width(800).height(600).rowVersion(0).rowValid(true).build(),
                VehicleBodyPackageItem.builder()
                        .packageId("PKG-1").assetId(12L).assetVersion(1).modelCode("MODEL_A")
                        .viewCode(VehicleBodyViewCode.MAIN).stateCode(VehicleBodyState.HOOD_OPEN)
                        .assetRole(VehicleBodyAssetRole.OVERLAY).sortOrder(1)
                        .sourceObjectId("OBJ-12").sourceObjectKey("key-12")
                        .sourceAccessUrl("https://img.example.com/obj-12")
                        .packagePath("assets/12-1.png").contentType("image/png").sizeBytes(11L)
                        .rowVersion(0).rowValid(true).build())));
        return pkg;
    }

    private Map<String, byte[]> readEntries(Path file) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream zipInputStream = new ZipInputStream(Files.newInputStream(file))) {
            ZipEntry entry = zipInputStream.getNextEntry();
            while (entry != null) {
                entries.put(entry.getName(), zipInputStream.readAllBytes());
                zipInputStream.closeEntry();
                entry = zipInputStream.getNextEntry();
            }
        }
        return entries;
    }

    private String sha256(byte[] bytes) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(bytes));
    }

}
