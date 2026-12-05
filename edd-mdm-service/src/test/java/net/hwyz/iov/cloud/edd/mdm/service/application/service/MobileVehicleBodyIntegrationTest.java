package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetUploadCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyPackagePublishCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyRenderDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetUploadResultDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyImageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyObjectTransferGateway;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyPackageStorageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackageNotReadyException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageDownloadUrl;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.ModelMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.OptionCodeMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.OptionFamilyMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VariantMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyAssetMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyPackageItemMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyPackageMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyPackageSeqMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.ModelPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.OptionCodePo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.OptionFamilyPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VariantPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyPackageItemPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyPackagePo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

/**
 * 车体图移动端只读查询集成测试（MDM-DSN-CR-044 US-142）
 * <p>
 * 在真实 MySQL（V33/V34 结构与既有发布流程）上验证：移动端清单与不可变 READY 快照逐项一致
 * （assetId/version、appliesTo、逐文件 sha256、图片公有读地址、宽高大小），
 * 无 READY 返回 812155，按 packageId 重新签发地址，且 optionCodes 不裁剪清单。
 * EDD-OSS 与 COS 使用受控替身（真实 COS 联调不在自动化测试范围内）。
 *
 * @author hwyz_leo
 */
@SpringBootTest(properties = {
        "iov.kafka.topic-provisioning.enabled=false",
        "iov.kafka.topic-provisioning.topics[0].name=mdm-mobile-vehicle-body-it-placeholder",
        "iov.kafka.topic-provisioning.topics[0].partitions=1",
        "iov.kafka.topic-provisioning.topics[0].replication-factor=1",
        "edd.mdm.vehicle-body.package.worker-enabled=false"
})
@Transactional
@DisplayName("车体图移动端只读查询集成测试")
class MobileVehicleBodyIntegrationTest {

    private static final String MODEL = "VBMODEL_MOBILE";
    private static final String VARIANT = "VBVARIANT_MOBILE";
    private static final String COLOR = "OC_EXT_BODY_COLOR_BLACK";

    @Autowired
    private VehicleBodyAssetAppService vehicleBodyAssetAppService;
    @Autowired
    private VehicleBodyPackageAppService vehicleBodyPackageAppService;
    @Autowired
    private VehicleBodyPackageBuildService vehicleBodyPackageBuildService;
    @Autowired
    private MobileVehicleBodyQueryAppService mobileVehicleBodyQueryAppService;
    @Autowired
    private VehicleBodyAssetMapper vehicleBodyAssetMapper;
    @Autowired
    private VehicleBodyPackageMapper vehicleBodyPackageMapper;
    @Autowired
    private VehicleBodyPackageItemMapper vehicleBodyPackageItemMapper;
    @Autowired
    private VehicleBodyPackageSeqMapper vehicleBodyPackageSeqMapper;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private VariantMapper variantMapper;
    @Autowired
    private OptionFamilyMapper optionFamilyMapper;
    @Autowired
    private OptionCodeMapper optionCodeMapper;

    @MockBean
    private VehicleBodyImageGateway vehicleBodyImageGateway;
    @MockBean
    private VehicleBodyPackageStorageGateway vehicleBodyPackageStorageGateway;
    @MockBean
    private VehicleBodyObjectTransferGateway vehicleBodyObjectTransferGateway;

    @BeforeEach
    void setUp() {
        vehicleBodyPackageItemMapper.delete(new LambdaQueryWrapper<>());
        vehicleBodyPackageMapper.delete(new LambdaQueryWrapper<>());
        vehicleBodyPackageSeqMapper.delete(new LambdaQueryWrapper<>());
        vehicleBodyAssetMapper.delete(new LambdaQueryWrapper<>());
        optionCodeMapper.delete(new LambdaQueryWrapper<OptionCodePo>().ne(OptionCodePo::getCode, "-"));
        optionFamilyMapper.delete(new LambdaQueryWrapper<OptionFamilyPo>().ne(OptionFamilyPo::getCode, "-"));
        variantMapper.delete(new LambdaQueryWrapper<VariantPo>().ne(VariantPo::getCode, "-"));
        modelMapper.delete(new LambdaQueryWrapper<ModelPo>().ne(ModelPo::getCode, "-"));

        insertModel(MODEL);
        insertVariant(VARIANT, MODEL);
        insertFamily("OF_EXT_BODY_COLOR", "Body Color");
        insertOptionCode(COLOR, "OF_EXT_BODY_COLOR", "Black");
        insertFamily("OF_EXT_WHEEL", "Wheel");
        insertOptionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL", "Black Wheel");
        insertOptionCode("OC_EXT_WHEEL_SILVER", "OF_EXT_WHEEL", "Silver Wheel");
    }

    @Test
    @DisplayName("移动端清单与 READY 快照逐项一致：sha256/appliesTo/图片地址/宽高大小")
    void manifestMatchesReadySnapshot() throws Exception {
        Long fullImageId = uploadAndActivate("NORMAL", 0, false, null);
        Long overlayId = uploadAndActivate("NORMAL", 1, true, List.of("OC_EXT_WHEEL_SILVER", "OC_EXT_WHEEL_BLACK"));

        VehicleBodyPackageDto publishing = vehicleBodyPackageAppService.publish(publishCmd("REQ-MOBILE-1"));
        stubBuildDependencies();
        vehicleBodyPackageBuildService.buildPending(10);

        stubDownloadUrl("https://cos.example.com/mobile.zip", 1_900_000_000_000L);
        MobileVehicleBodyRenderDto render = mobileVehicleBodyQueryAppService.resolve(null, MODEL, VARIANT, COLOR,
                List.of("OC_EXT_WHEEL_SILVER"));

        assertEquals(publishing.getPackageId(), render.getPackageId());
        assertEquals(1L, render.getPackageVersion());
        assertEquals("https://cos.example.com/mobile.zip", render.getDownloadUrl());
        assertEquals(1_900_000_000_000L, render.getDownloadExpiresAt());
        assertEquals(2, render.getManifestSchemaVersion());
        assertNotNull(render.getSha256());
        assertNotNull(render.getManifestSha256());

        List<VehicleBodyPackageItemPo> items = vehicleBodyPackageItemMapper.selectList(
                new LambdaQueryWrapper<VehicleBodyPackageItemPo>()
                        .eq(VehicleBodyPackageItemPo::getPackageId, publishing.getPackageId()));
        assertEquals(items.size(), render.getAssets().size());

        Map<Long, MobileVehicleBodyAssetDto> byAssetId = render.getAssets().stream()
                .collect(java.util.stream.Collectors.toMap(MobileVehicleBodyAssetDto::getAssetId, asset -> asset));
        for (VehicleBodyPackageItemPo item : items) {
            MobileVehicleBodyAssetDto asset = byAssetId.get(item.getAssetId());
            assertNotNull(asset, "移动端清单必须覆盖快照内每个资源: " + item.getAssetId());
            assertEquals(item.getAssetVersion(), asset.getAssetVersion());
            assertEquals(item.getViewCode(), asset.getViewCode());
            assertEquals(item.getStateCode(), asset.getStateCode());
            assertEquals(item.getAssetRole(), asset.getAssetRole());
            assertEquals(item.getSortOrder(), asset.getSortOrder());
            assertEquals(item.getWidth(), asset.getWidth());
            assertEquals(item.getHeight(), asset.getHeight());
            assertEquals(item.getFileSha256(), asset.getSha256(), "sha256 必须等于打包实际计算的逐文件摘要");
            assertEquals(item.getSourceAccessUrl(), asset.getImageUrl(), "imageUrl 必须与包内图片同源");
            assertNotNull(asset.getImageUrl());
            List<String> expectedAppliesTo = item.getAppliesToOptionCodes() == null
                    ? List.of()
                    : VehicleBodyOverlayCondition.restore(item.getAppliesToOptionCodes()).getOptionCodes();
            assertEquals(expectedAppliesTo, asset.getAppliesTo());
        }

        MobileVehicleBodyAssetDto fullImage = byAssetId.get(fullImageId);
        assertTrue(fullImage.getAppliesTo().isEmpty(), "无条件整图下发空数组");
        assertEquals("FULL_IMAGE", fullImage.getAssetRole());
        MobileVehicleBodyAssetDto overlay = byAssetId.get(overlayId);
        assertEquals(List.of("OC_EXT_WHEEL_BLACK", "OC_EXT_WHEEL_SILVER"), overlay.getAppliesTo(),
                "appliesTo 必须为规范化升序数组，且不随请求 optionCodes 裁剪");
        assertEquals("OVERLAY", overlay.getAssetRole());
    }

    @Test
    @DisplayName("同作用域无 READY 包返回 812155（含 GENERATING 场景），不回退其他状态")
    void resolveWithoutReadyReturns812155() throws Exception {
        assertThrows(VehicleBodyPackageNotReadyException.class,
                () -> mobileVehicleBodyQueryAppService.resolve(null, MODEL, VARIANT, COLOR, null));

        uploadAndActivate("NORMAL", 0, false, null);
        VehicleBodyPackageDto publishing = vehicleBodyPackageAppService.publish(publishCmd("REQ-MOBILE-2"));
        assertEquals(VehicleBodyPackageStatus.GENERATING.name(), publishing.getStatus());
        assertThrows(VehicleBodyPackageNotReadyException.class,
                () -> mobileVehicleBodyQueryAppService.resolve(null, MODEL, VARIANT, COLOR, null),
                "GENERATING 不得作为移动端返回结果");
        assertThrows(VehicleBodyPackageNotReadyException.class,
                () -> mobileVehicleBodyQueryAppService.getReadyPackage(publishing.getPackageId()));
    }

    @Test
    @DisplayName("按 packageId 重新签发地址：与 resolve 返回同一清单")
    void getPackageReissuesUrlsForSameSnapshot() throws Exception {
        uploadAndActivate("NORMAL", 0, false, null);
        uploadAndActivate("HOOD_OPEN", 1, true, List.of("OC_EXT_WHEEL_BLACK"));
        VehicleBodyPackageDto publishing = vehicleBodyPackageAppService.publish(publishCmd("REQ-MOBILE-3"));
        stubBuildDependencies();
        vehicleBodyPackageBuildService.buildPending(10);

        stubDownloadUrl("https://cos.example.com/by-id.zip", 1_900_000_200_000L);
        MobileVehicleBodyRenderDto byId = mobileVehicleBodyQueryAppService.getReadyPackage(publishing.getPackageId());
        MobileVehicleBodyRenderDto resolved = mobileVehicleBodyQueryAppService.resolve(null, MODEL, null, COLOR, null);

        assertEquals(resolved.getPackageId(), byId.getPackageId());
        assertEquals(resolved.getSha256(), byId.getSha256());
        assertEquals(resolved.getManifestSha256(), byId.getManifestSha256());
        assertEquals(resolved.getAssets().size(), byId.getAssets().size());
        assertEquals("https://cos.example.com/by-id.zip", byId.getDownloadUrl());
        assertEquals(1_900_000_200_000L, byId.getDownloadExpiresAt());
    }

    @Test
    @DisplayName("移动端不接收 VIN 语义：仅 configurationCode 或显式维度可定位，且不含内部字段")
    void resolveRejectsAmbiguousInputAndHidesInternalFields() throws Exception {
        assertThrows(net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorUnresolvedException.class,
                () -> mobileVehicleBodyQueryAppService.resolve(null, null, null, null, null));
        assertThrows(net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorUnresolvedException.class,
                () -> mobileVehicleBodyQueryAppService.resolve("CFG000001", MODEL, null, COLOR, null));

        uploadAndActivate("NORMAL", 0, false, null);
        vehicleBodyPackageAppService.publish(publishCmd("REQ-MOBILE-4"));
        stubBuildDependencies();
        vehicleBodyPackageBuildService.buildPending(10);
        stubDownloadUrl("https://cos.example.com/mobile4.zip", 1_900_000_300_000L);

        MobileVehicleBodyRenderDto render = mobileVehicleBodyQueryAppService.resolve(null, MODEL, null, COLOR, null);
        Set<String> fieldNames = java.util.Arrays.stream(MobileVehicleBodyRenderDto.class.getDeclaredFields())
                .map(java.lang.reflect.Field::getName).collect(java.util.stream.Collectors.toSet());
        assertFalse(fieldNames.contains("ossObjectId"));
        assertFalse(fieldNames.contains("ossObjectKey"));
        assertFalse(fieldNames.contains("createBy"));
        assertFalse(fieldNames.contains("failureReason"));
        assertEquals(1, render.getAssets().size());
    }

    private void stubDownloadUrl(String url, Long expiresAt) {
        when(vehicleBodyPackageStorageGateway.createDownloadUrl(anyString()))
                .thenReturn(VehicleBodyPackageDownloadUrl.builder().downloadUrl(url).expiresAt(expiresAt).build());
    }

    private Long uploadAndActivate(String stateCode, int sortOrder, boolean overlay,
                                   List<String> appliesToOptionCodes) {
        String objectId = "OBJ-MOBILE-" + System.nanoTime();
        when(vehicleBodyImageGateway.generateUpload(anyString(), anyString(), anyLong()))
                .thenReturn(ticket(objectId, "KEY-" + objectId, overlay ? "image/png" : "image/jpeg"));
        VehicleBodyAssetUploadResultDto result = vehicleBodyAssetAppService.createUpload(
                VehicleBodyAssetUploadCmd.builder()
                        .modelCode(MODEL)
                        .variantCode(VARIANT)
                        .bodyColorOptionCode(COLOR)
                        .viewCode("MAIN")
                        .stateCode(stateCode)
                        .assetRole(overlay ? "OVERLAY" : "FULL_IMAGE")
                        .sortOrder(sortOrder)
                        .appliesToOptionCodes(appliesToOptionCodes)
                        .originalFilename(overlay ? "overlay.png" : "car.jpg")
                        .contentType(overlay ? "image/png" : "image/jpeg")
                        .sizeBytes(overlay ? 512L : 1024L)
                        .width(800)
                        .height(600)
                        .operator("tester")
                        .build());
        Long assetId = result.getAsset().getId();
        when(vehicleBodyImageGateway.completeUpload(anyString())).thenReturn(uploaded(objectId, "KEY-" + objectId,
                overlay ? "image/png" : "image/jpeg", overlay ? 512L : 1024L));
        vehicleBodyAssetAppService.completeUpload(assetId, "tester");
        vehicleBodyAssetAppService.activate(assetId, "tester");
        VehicleBodyAssetDto activated = vehicleBodyAssetAppService.getAsset(assetId);
        assertEquals("ACTIVE", activated.getStatus());
        return assetId;
    }

    private VehicleBodyPackagePublishCmd publishCmd(String requestId) {
        return VehicleBodyPackagePublishCmd.builder()
                .modelCode(MODEL).bodyColorOptionCode(COLOR).requestId(requestId).operator("tester").build();
    }

    private VehicleBodyImageUploadTicket ticket(String objectId, String objectKey, String contentType) {
        return VehicleBodyImageUploadTicket.builder()
                .objectId(objectId).objectKey(objectKey)
                .uploadUrl("https://cos.example.com/" + objectId)
                .httpMethod("PUT").contentType(contentType)
                .expiresAt(System.currentTimeMillis() + 600000L)
                .build();
    }

    private VehicleBodyImageObject uploaded(String objectId, String objectKey, String contentType, Long size) {
        return VehicleBodyImageObject.builder()
                .objectId(objectId).objectKey(objectKey)
                .accessUrl("https://img.example.com/" + objectKey)
                .contentType(contentType).sizeBytes(size).etag("etag-" + objectId).status("UPLOADED")
                .build();
    }

    private void stubBuildDependencies() throws Exception {
        when(vehicleBodyPackageStorageGateway.authorizeUpload(anyString(), anyLong(), anyString()))
                .thenAnswer(invocation -> VehicleBodyPackageUploadTicket.builder()
                        .objectId(java.util.UUID.randomUUID().toString())
                        .objectKey("pkg/key-" + invocation.getArgument(0))
                        .uploadUrl("https://cos.example.com/pkg-" + invocation.getArgument(0))
                        .httpMethod("PUT")
                        .headers(Map.of("Content-Type", "application/zip",
                                "x-cos-meta-sha256", invocation.getArgument(2)))
                        .expiresAt(System.currentTimeMillis() + 600000L)
                        .maxSizeBytes(536870912L)
                        .build());
        doNothing().when(vehicleBodyObjectTransferGateway)
                .upload(any(VehicleBodyPackageUploadTicket.class), any(Path.class), anyLong());
        when(vehicleBodyObjectTransferGateway.open(anyString()))
                .thenAnswer(invocation -> new ByteArrayInputStream("image-bytes".getBytes()));
        when(vehicleBodyPackageStorageGateway.completeUpload(anyString()))
                .thenAnswer(invocation -> VehicleBodyPackageObject.builder()
                        .objectId(invocation.getArgument(0))
                        .objectKey("pkg/key-" + invocation.getArgument(0))
                        .sizeBytes(2048L).sha256Hex("sha256").etag("etag")
                        .contentType("application/zip").status("UPLOADED").build());
    }

    private void insertModel(String code) {
        Date now = new Date();
        modelMapper.insert(ModelPo.builder()
                .code(code).name("Mobile Model").nameLocal("移动端车型")
                .carLineCode("CARLINE_VB").platformCode("PLATFORM_VB")
                .sourceSystem("LOCAL").ingestionChannel("LOCAL").ingestionTime(now)
                .version(1).status("ACTIVE")
                .createBy("test").createTime(now).modifyBy("test").modifyTime(now)
                .rowVersion(0).rowValid(true)
                .build());
    }

    private void insertVariant(String code, String modelCode) {
        Date now = new Date();
        variantMapper.insert(VariantPo.builder()
                .code(code).name("Mobile Variant").nameLocal("移动端版本").modelCode(modelCode)
                .sourceSystem("LOCAL").ingestionChannel("LOCAL").ingestionTime(now)
                .version(1).status("ACTIVE")
                .createBy("test").createTime(now).modifyBy("test").modifyTime(now)
                .rowVersion(0).rowValid(true)
                .build());
    }

    private void insertFamily(String code, String name) {
        Date now = new Date();
        optionFamilyMapper.insert(OptionFamilyPo.builder()
                .code(code).name(name).nameLocal(name).category("EXTERIOR")
                .sourceSystem("LOCAL").ingestionChannel("LOCAL").ingestionTime(now)
                .version(1).status("ACTIVE")
                .createBy("test").createTime(now).modifyBy("test").modifyTime(now)
                .rowVersion(0).rowValid(true)
                .build());
    }

    private void insertOptionCode(String code, String familyCode, String name) {
        Date now = new Date();
        optionCodeMapper.insert(OptionCodePo.builder()
                .code(code).name(name).nameLocal(name).optionFamilyCode(familyCode)
                .sourceSystem("LOCAL").ingestionChannel("LOCAL").ingestionTime(now)
                .version(1).status("ACTIVE")
                .createBy("test").createTime(now).modifyBy("test").modifyTime(now)
                .rowVersion(0).rowValid(true)
                .build());
    }

}
