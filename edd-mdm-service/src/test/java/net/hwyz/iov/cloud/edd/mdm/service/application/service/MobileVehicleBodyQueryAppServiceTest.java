package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyRenderDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyPackageStorageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorUnresolvedException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOssUnavailableException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackageNotReadyException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyPackageItem;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageDownloadUrl;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyResolvedReference;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.VehicleBodyReferenceResolver;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.zip.VehicleBodyPackageZipBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 车体图移动端只读查询应用服务单元测试（MDM-DSN-CR-044 US-142）
 * <p>
 * 覆盖两种入参形态、812151 / 812154 / 812155 边界、逐图渲染字段映射与内部字段不外泄。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("车体图移动端只读查询")
class MobileVehicleBodyQueryAppServiceTest {

    private static final String MODEL = "MODEL_A";
    private static final String VARIANT = "VARIANT_A";
    private static final String COLOR = "OC_EXT_BODY_COLOR_BLACK";
    private static final String CONFIGURATION = "CFG000001";
    private static final String PACKAGE_ID = "PKG-1";
    private static final String OSS_OBJECT_ID = "OBJ-PKG";

    @Mock
    private VehicleBodyReferenceResolver vehicleBodyReferenceResolver;
    @Mock
    private VehicleBodyPackageRepository vehicleBodyPackageRepository;
    @Mock
    private VehicleBodyPackageStorageGateway vehicleBodyPackageStorageGateway;

    private MobileVehicleBodyQueryAppService appService;

    @BeforeEach
    void setUp() {
        appService = new MobileVehicleBodyQueryAppService(vehicleBodyReferenceResolver, vehicleBodyPackageRepository,
                vehicleBodyPackageStorageGateway);
    }

    @Test
    @DisplayName("configurationCode 路径：按作用域取最高版本 READY 包并签发整包地址")
    void resolveByConfiguration() {
        VehicleBodyResolvedReference reference = reference();
        when(vehicleBodyReferenceResolver.resolveByConfiguration(CONFIGURATION)).thenReturn(reference);
        when(vehicleBodyPackageRepository.findLatestReady(eq(reference.scopeHash())))
                .thenReturn(Optional.of(readyPackage()));
        when(vehicleBodyPackageStorageGateway.createDownloadUrl(OSS_OBJECT_ID)).thenReturn(downloadUrl());

        MobileVehicleBodyRenderDto result = appService.resolve(CONFIGURATION, null, null, null, null);

        assertEquals(PACKAGE_ID, result.getPackageId());
        assertEquals(7L, result.getPackageVersion());
        assertEquals("sha256-package", result.getSha256());
        assertEquals("sha256-manifest", result.getManifestSha256());
        assertEquals("https://cos.example.com/pkg.zip", result.getDownloadUrl());
        assertEquals(1_900_000_000_000L, result.getDownloadExpiresAt());
        assertEquals(VehicleBodyPackageZipBuilder.MANIFEST_SCHEMA_VERSION, result.getManifestSchemaVersion());
        verify(vehicleBodyReferenceResolver, never()).resolveByExplicit(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("显式维度路径：modelCode + bodyColorOptionCode 定位同一作用域")
    void resolveByExplicit() {
        VehicleBodyResolvedReference reference = reference();
        when(vehicleBodyReferenceResolver.resolveByExplicit(MODEL, null, COLOR)).thenReturn(reference);
        when(vehicleBodyPackageRepository.findLatestReady(eq(reference.scopeHash())))
                .thenReturn(Optional.of(readyPackage()));
        when(vehicleBodyPackageStorageGateway.createDownloadUrl(OSS_OBJECT_ID)).thenReturn(downloadUrl());

        MobileVehicleBodyRenderDto result = appService.resolve(null, MODEL, null, COLOR, null);

        assertEquals(PACKAGE_ID, result.getPackageId());
        verify(vehicleBodyReferenceResolver, never()).resolveByConfiguration(anyString());
    }

    @Test
    @DisplayName("入参不互斥或缺失返回 812151，且不查库、不签发地址")
    void resolveRejectsAmbiguousInput() {
        assertThrows(VehicleBodyColorUnresolvedException.class,
                () -> appService.resolve(null, null, null, null, null));
        assertThrows(VehicleBodyColorUnresolvedException.class,
                () -> appService.resolve(CONFIGURATION, MODEL, null, COLOR, null));
        verify(vehicleBodyPackageRepository, never()).findLatestReady(anyString());
        verify(vehicleBodyPackageStorageGateway, never()).createDownloadUrl(anyString());
    }

    @Test
    @DisplayName("无 READY 包返回 812155，不回退 GENERATING/FAILED 或其他颜色")
    void resolveWithoutReadyReturnsNotReady() {
        VehicleBodyResolvedReference reference = reference();
        when(vehicleBodyReferenceResolver.resolveByConfiguration(CONFIGURATION)).thenReturn(reference);
        when(vehicleBodyPackageRepository.findLatestReady(eq(reference.scopeHash()))).thenReturn(Optional.empty());

        assertThrows(VehicleBodyPackageNotReadyException.class,
                () -> appService.resolve(CONFIGURATION, null, null, null, null));
        verify(vehicleBodyPackageStorageGateway, never()).createDownloadUrl(anyString());
    }

    @Test
    @DisplayName("OSS 签发失败 fail-closed（812154），不返回伪造下载地址")
    void resolveFailsClosedWhenOssUnavailable() {
        VehicleBodyResolvedReference reference = reference();
        when(vehicleBodyReferenceResolver.resolveByConfiguration(CONFIGURATION)).thenReturn(reference);
        when(vehicleBodyPackageRepository.findLatestReady(eq(reference.scopeHash())))
                .thenReturn(Optional.of(readyPackage()));
        when(vehicleBodyPackageStorageGateway.createDownloadUrl(OSS_OBJECT_ID))
                .thenThrow(new VehicleBodyOssUnavailableException("EDD-OSS 不可用"));

        assertThrows(VehicleBodyOssUnavailableException.class,
                () -> appService.resolve(CONFIGURATION, null, null, null, null));
    }

    @Test
    @DisplayName("READY 包缺少私有对象标识时 fail-closed（812154）")
    void resolveFailsClosedWhenObjectIdMissing() {
        VehicleBodyResolvedReference reference = reference();
        VehicleBodyPackage withoutObject = readyPackage();
        withoutObject.setOssObjectId(null);
        when(vehicleBodyReferenceResolver.resolveByConfiguration(CONFIGURATION)).thenReturn(reference);
        when(vehicleBodyPackageRepository.findLatestReady(eq(reference.scopeHash())))
                .thenReturn(Optional.of(withoutObject));

        assertThrows(VehicleBodyOssUnavailableException.class,
                () -> appService.resolve(CONFIGURATION, null, null, null, null));
        verify(vehicleBodyPackageStorageGateway, never()).createDownloadUrl(anyString());
    }

    @Test
    @DisplayName("渲染清单逐图字段完整：appliesTo 规范化、sha256 取打包摘要、imageUrl 取冻结公有读地址")
    void manifestAssetsAreMappedFromFrozenSnapshot() {
        VehicleBodyResolvedReference reference = reference();
        when(vehicleBodyReferenceResolver.resolveByConfiguration(CONFIGURATION)).thenReturn(reference);
        when(vehicleBodyPackageRepository.findLatestReady(eq(reference.scopeHash())))
                .thenReturn(Optional.of(readyPackage()));
        when(vehicleBodyPackageStorageGateway.createDownloadUrl(OSS_OBJECT_ID)).thenReturn(downloadUrl());

        MobileVehicleBodyRenderDto result = appService.resolve(CONFIGURATION, null, null, null, null);

        assertEquals(2, result.getAssets().size());
        MobileVehicleBodyAssetDto fullImage = result.getAssets().get(0);
        assertEquals(11L, fullImage.getAssetId());
        assertEquals(3, fullImage.getAssetVersion());
        assertEquals(VARIANT, fullImage.getVariantCode());
        assertEquals(VehicleBodyViewCode.MAIN.name(), fullImage.getViewCode());
        assertEquals(VehicleBodyState.NORMAL.name(), fullImage.getStateCode());
        assertEquals(VehicleBodyAssetRole.FULL_IMAGE.name(), fullImage.getAssetRole());
        assertEquals(0, fullImage.getSortOrder());
        assertTrue(fullImage.getAppliesTo().isEmpty(), "无条件整图必须下发空数组而非 null");
        assertEquals(1080, fullImage.getWidth());
        assertEquals(1920, fullImage.getHeight());
        assertEquals(1024L, fullImage.getSizeBytes());
        assertEquals("sha-file-11", fullImage.getSha256(), "sha256 必须取打包实际计算的逐文件摘要");
        assertEquals("https://img.example.com/KEY-11", fullImage.getImageUrl());

        MobileVehicleBodyAssetDto overlay = result.getAssets().get(1);
        assertEquals(List.of("OC_EXT_WHEEL_BLACK", "OC_EXT_WHEEL_SILVER"), overlay.getAppliesTo(),
                "appliesTo 必须是规范化（升序去重）数组");
        assertEquals(VehicleBodyAssetRole.OVERLAY.name(), overlay.getAssetRole());
        assertEquals(1, overlay.getSortOrder());
    }

    @Test
    @DisplayName("optionCodes 仅透传：不参与包定位、不裁剪清单")
    void optionCodesDoNotNarrowPackageOrManifest() {
        VehicleBodyResolvedReference reference = reference();
        when(vehicleBodyReferenceResolver.resolveByConfiguration(CONFIGURATION)).thenReturn(reference);
        when(vehicleBodyPackageRepository.findLatestReady(eq(reference.scopeHash())))
                .thenReturn(Optional.of(readyPackage()));
        when(vehicleBodyPackageStorageGateway.createDownloadUrl(OSS_OBJECT_ID)).thenReturn(downloadUrl());

        MobileVehicleBodyRenderDto result = appService.resolve(CONFIGURATION, null, null, null,
                List.of("OC_EXT_WHEEL_SILVER", "OC_EXT_BODY_COLOR_BLACK"));

        assertEquals(2, result.getAssets().size(), "MDM 不做条件裁剪，全部快照项均下发由客户端筛选");
        ArgumentCaptor<String> scopeHash = ArgumentCaptor.forClass(String.class);
        verify(vehicleBodyPackageRepository).findLatestReady(scopeHash.capture());
        assertEquals(reference.scopeHash(), scopeHash.getValue());
    }

    @Test
    @DisplayName("按 packageId 查询 READY 包重新签发地址")
    void getReadyPackageIssuesDownloadUrl() {
        when(vehicleBodyPackageRepository.findByPackageId(PACKAGE_ID)).thenReturn(Optional.of(readyPackage()));
        when(vehicleBodyPackageStorageGateway.createDownloadUrl(OSS_OBJECT_ID)).thenReturn(
                VehicleBodyPackageDownloadUrl.builder().downloadUrl("https://cos.example.com/pkg2.zip")
                        .expiresAt(1_900_000_100_000L).build());

        MobileVehicleBodyRenderDto result = appService.getReadyPackage(PACKAGE_ID);

        assertEquals("https://cos.example.com/pkg2.zip", result.getDownloadUrl());
        assertEquals(2, result.getAssets().size());
        assertEquals(VehicleBodyPackageZipBuilder.MANIFEST_SCHEMA_VERSION, result.getManifestSchemaVersion());
    }

    @Test
    @DisplayName("按 packageId 查询：非 READY、不存在或空 ID 均返回 812155")
    void getReadyPackageRejectsNonReady() {
        VehicleBodyPackage generating = VehicleBodyPackage.createGenerating("PKG-GEN", "scope-hash", "REQ-1",
                MODEL, COLOR, 1L, "SNAPSHOT", "tester");
        when(vehicleBodyPackageRepository.findByPackageId("PKG-GEN")).thenReturn(Optional.of(generating));
        assertThrows(VehicleBodyPackageNotReadyException.class, () -> appService.getReadyPackage("PKG-GEN"));

        when(vehicleBodyPackageRepository.findByPackageId("PKG-404")).thenReturn(Optional.empty());
        assertThrows(VehicleBodyPackageNotReadyException.class, () -> appService.getReadyPackage("PKG-404"));
        assertThrows(VehicleBodyPackageNotReadyException.class, () -> appService.getReadyPackage(" "));
        verify(vehicleBodyPackageStorageGateway, never()).createDownloadUrl(anyString());
    }

    @Test
    @DisplayName("响应不含内部字段：渲染结果只暴露渲染所需属性")
    void renderDtoExposesOnlyRenderFields() {
        VehicleBodyResolvedReference reference = reference();
        when(vehicleBodyReferenceResolver.resolveByConfiguration(CONFIGURATION)).thenReturn(reference);
        when(vehicleBodyPackageRepository.findLatestReady(eq(reference.scopeHash())))
                .thenReturn(Optional.of(readyPackage()));
        when(vehicleBodyPackageStorageGateway.createDownloadUrl(OSS_OBJECT_ID)).thenReturn(downloadUrl());

        MobileVehicleBodyRenderDto result = appService.resolve(CONFIGURATION, null, null, null, null);

        assertNotNull(result);
        List<String> forbidden = List.of("ossObjectId", "ossObjectKey", "sourceObjectId", "sourceObjectKey",
                "createBy", "failureReason", "packagePath", "snapshotHash", "status");
        for (var field : MobileVehicleBodyRenderDto.class.getDeclaredFields()) {
            assertTrue(forbidden.stream().noneMatch(name -> name.equals(field.getName())),
                    "移动端渲染结果不得包含内部字段: " + field.getName());
        }
        for (var field : MobileVehicleBodyAssetDto.class.getDeclaredFields()) {
            assertTrue(forbidden.stream().noneMatch(name -> name.equals(field.getName())),
                    "移动端逐图渲染项不得包含内部字段: " + field.getName());
        }
    }

    private VehicleBodyResolvedReference reference() {
        return VehicleBodyResolvedReference.builder()
                .modelCode(MODEL)
                .variantCode(VARIANT)
                .bodyColorOptionCode(COLOR)
                .build();
    }

    private VehicleBodyPackageDownloadUrl downloadUrl() {
        return VehicleBodyPackageDownloadUrl.builder()
                .downloadUrl("https://cos.example.com/pkg.zip")
                .expiresAt(1_900_000_000_000L)
                .build();
    }

    private VehicleBodyPackage readyPackage() {
        VehicleBodyPackage pkg = VehicleBodyPackage.createGenerating(PACKAGE_ID, "scope-hash", "REQ-1", MODEL, COLOR,
                7L, "snapshot-hash", "tester");
        pkg.setOssObjectId(OSS_OBJECT_ID);
        pkg.setOssObjectKey("KEY-PKG");
        pkg.setSizeBytes(4096L);
        pkg.setSha256("sha256-package");
        pkg.setManifestSha256("sha256-manifest");
        pkg.setStatus(VehicleBodyPackageStatus.READY);
        pkg.setActiveScopeHash(null);
        pkg.setPublishedAt(new Date());
        pkg.addItem(item(11L, VehicleBodyAssetRole.FULL_IMAGE, VehicleBodyState.NORMAL, 0, null));
        String overlayCondition = VehicleBodyOverlayCondition.of(
                List.of("OC_EXT_WHEEL_SILVER", "OC_EXT_WHEEL_BLACK"), 5).getJson();
        pkg.addItem(item(12L, VehicleBodyAssetRole.OVERLAY, VehicleBodyState.HOOD_OPEN, 1, overlayCondition));
        return pkg;
    }

    private VehicleBodyPackageItem item(Long assetId, VehicleBodyAssetRole role, VehicleBodyState state,
                                        Integer sortOrder, String appliesToJson) {
        return VehicleBodyPackageItem.builder()
                .packageId(PACKAGE_ID)
                .assetId(assetId)
                .assetVersion(3)
                .modelCode(MODEL)
                .variantCode(VARIANT)
                .bodyColorOptionCode(COLOR)
                .viewCode(VehicleBodyViewCode.MAIN)
                .stateCode(state)
                .assetRole(role)
                .sortOrder(sortOrder)
                .appliesToOptionCodes(appliesToJson)
                .appliesToHash(appliesToJson == null ? null : "hash-" + assetId)
                .sourceObjectId("OBJ-" + assetId)
                .sourceObjectKey("KEY-" + assetId)
                .sourceAccessUrl("https://img.example.com/KEY-" + assetId)
                .packagePath("images/" + assetId + ".png")
                .contentType("image/png")
                .sizeBytes(1024L)
                .width(1080)
                .height(1920)
                .fileSha256("sha-file-" + assetId)
                .build();
    }

}
