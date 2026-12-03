package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyPackagePublishCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageResolveResultDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyPackageStorageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorUnresolvedException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackageIncompleteException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackageNotReadyException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackagePublishConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageDownloadUrl;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyResolvedReference;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageSeqRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.VehicleBodyReferenceResolver;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy.VehicleBodySnapshotPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 车体图资源包应用服务单元测试（MDM-DSN-CR-042 F32/F33 / US-140）
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("资源包发布门禁、幂等与 Service 查询")
class VehicleBodyPackageAppServiceTest {

    private static final String MODEL = "MODEL_A";
    private static final String COLOR = "OC_EXT_BODY_COLOR_BLACK";
    private static final String REQUEST_ID = "REQ-1";
    private static final String SCOPE_HASH = "scope-hash";

    @Mock
    private VehicleBodyAssetRepository vehicleBodyAssetRepository;
    @Mock
    private VehicleBodyPackageRepository vehicleBodyPackageRepository;
    @Mock
    private VehicleBodyPackageSeqRepository vehicleBodyPackageSeqRepository;
    @Mock
    private VehicleBodyPackageStorageGateway vehicleBodyPackageStorageGateway;
    @Mock
    private VehicleBodyReferenceResolver vehicleBodyReferenceResolver;

    private VehicleBodyPackageAppService appService;

    @BeforeEach
    void setUp() {
        appService = new VehicleBodyPackageAppService(vehicleBodyAssetRepository, vehicleBodyPackageRepository,
                vehicleBodyPackageSeqRepository, vehicleBodyPackageStorageGateway, vehicleBodyReferenceResolver,
                new VehicleBodySnapshotPolicy(), new VehicleBodyOperatorResolver());
    }

    @Test
    @DisplayName("缺少 NORMAL 整图时拒绝发布（812149）且不分配版本")
    void rejectsWhenMissingNormalFullImage() {
        when(vehicleBodyPackageRepository.findByScopeAndRequestId(anyString(), eq(REQUEST_ID)))
                .thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findActiveByScope(MODEL, COLOR))
                .thenReturn(List.of(asset(1L, VehicleBodyAssetRole.FULL_IMAGE, VehicleBodyState.HOOD_OPEN)));

        assertThrows(VehicleBodyPackageIncompleteException.class, () -> appService.publish(publishCmd()));
        verify(vehicleBodyPackageSeqRepository, never()).nextVersion(anyString(), anyString());
    }

    @Test
    @DisplayName("同 requestId 的 READY 包幂等返回，不再重新发布")
    void returnsExistingReadyForSameRequest() {
        VehicleBodyPackage ready = readyPackage(2L);
        when(vehicleBodyPackageRepository.findByScopeAndRequestId(anyString(), eq(REQUEST_ID)))
                .thenReturn(Optional.of(ready));

        VehicleBodyPackageDto dto = appService.publish(publishCmd());

        assertEquals(ready.getPackageId(), dto.getPackageId());
        assertEquals("READY", dto.getStatus());
        verify(vehicleBodyAssetRepository, never()).findActiveByScope(any(), any());
        verify(vehicleBodyPackageSeqRepository, never()).nextVersion(anyString(), anyString());
    }

    @Test
    @DisplayName("同 requestId 的 FAILED 包要求更换 requestId（812150）")
    void rejectsReuseOfFailedRequest() {
        VehicleBodyPackage failed = VehicleBodyPackage.createGenerating("PKG-FAILED", SCOPE_HASH, REQUEST_ID, MODEL,
                COLOR, 1L, "SNAPSHOT", "tester");
        failed.markFailed("ZIP_BUILD_FAILED", "tester");
        when(vehicleBodyPackageRepository.findByScopeAndRequestId(anyString(), eq(REQUEST_ID)))
                .thenReturn(Optional.of(failed));

        assertThrows(VehicleBodyPackagePublishConflictException.class, () -> appService.publish(publishCmd()));
    }

    @Test
    @DisplayName("相同资源快照已有 READY 时幂等返回，不增加版本")
    void returnsReadyForSameSnapshot() {
        when(vehicleBodyPackageRepository.findByScopeAndRequestId(anyString(), eq(REQUEST_ID)))
                .thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findActiveByScope(MODEL, COLOR))
                .thenReturn(List.of(normalFullImage(1L)));
        VehicleBodyPackage ready = readyPackage(1L);
        when(vehicleBodyPackageRepository.findReadyBySnapshot(anyString(), anyString()))
                .thenReturn(Optional.of(ready));

        assertEquals(ready.getPackageId(), appService.publish(publishCmd()).getPackageId());
        verify(vehicleBodyPackageSeqRepository, never()).nextVersion(anyString(), anyString());
    }

    @Test
    @DisplayName("同作用域存在 GENERATING 时返回当前任务")
    void returnsCurrentGeneratingTask() {
        when(vehicleBodyPackageRepository.findByScopeAndRequestId(anyString(), eq(REQUEST_ID)))
                .thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findActiveByScope(MODEL, COLOR))
                .thenReturn(List.of(normalFullImage(1L)));
        when(vehicleBodyPackageRepository.findReadyBySnapshot(anyString(), anyString())).thenReturn(Optional.empty());
        VehicleBodyPackage generating = VehicleBodyPackage.createGenerating("PKG-GEN", SCOPE_HASH, REQUEST_ID,
                MODEL, COLOR, 4L, "SNAPSHOT", "tester");
        when(vehicleBodyPackageRepository.findGenerating(anyString())).thenReturn(Optional.of(generating));

        assertEquals("PKG-GEN", appService.publish(publishCmd()).getPackageId());
        verify(vehicleBodyPackageSeqRepository, never()).nextVersion(anyString(), anyString());
    }

    @Test
    @DisplayName("首次发布：分配递增版本、冻结快照项与包内安全路径")
    void publishCreatesSnapshotItems() {
        when(vehicleBodyPackageRepository.findByScopeAndRequestId(anyString(), eq(REQUEST_ID)))
                .thenReturn(Optional.empty());
        VehicleBodyAsset fullImage = normalFullImage(1L);
        VehicleBodyAsset overlay = asset(2L, VehicleBodyAssetRole.OVERLAY, VehicleBodyState.HOOD_OPEN);
        overlay.setSortOrder(1);
        when(vehicleBodyAssetRepository.findActiveByScope(MODEL, COLOR)).thenReturn(List.of(overlay, fullImage));
        when(vehicleBodyPackageRepository.findReadyBySnapshot(anyString(), anyString())).thenReturn(Optional.empty());
        when(vehicleBodyPackageRepository.findGenerating(anyString())).thenReturn(Optional.empty());
        when(vehicleBodyPackageSeqRepository.nextVersion(anyString(), anyString())).thenReturn(7L);
        when(vehicleBodyPackageRepository.save(any(VehicleBodyPackage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VehicleBodyPackageDto dto = appService.publish(publishCmd());

        ArgumentCaptor<VehicleBodyPackage> captor = ArgumentCaptor.forClass(VehicleBodyPackage.class);
        verify(vehicleBodyPackageRepository).save(captor.capture());
        VehicleBodyPackage saved = captor.getValue();
        assertEquals(7L, saved.getPackageVersion());
        assertEquals(VehicleBodyPackageStatus.GENERATING, saved.getStatus());
        assertEquals(SCOPE_HASH.length() > 0, saved.getSnapshotHash().length() == 64);
        assertEquals(2, saved.getItems().size());
        // FULL_IMAGE 排在 OVERLAY 之前，路径为系统生成的安全相对路径
        assertEquals("assets/1-2.jpg", saved.getItems().get(0).getPackagePath());
        assertEquals("assets/2-2.jpg", saved.getItems().get(1).getPackagePath());
        assertEquals("https://img.example.com/KEY-1", saved.getItems().get(0).getSourceAccessUrl());
        assertEquals("GENERATING", dto.getStatus());
    }

    @Test
    @DisplayName("发布快照冻结 OVERLAY 适用选装条件与摘要，供 manifest appliesTo 复算")
    void publishFreezesOverlayCondition() {
        when(vehicleBodyPackageRepository.findByScopeAndRequestId(anyString(), eq(REQUEST_ID)))
                .thenReturn(Optional.empty());
        VehicleBodyAsset fullImage = normalFullImage(1L);
        VehicleBodyAsset overlay = asset(2L, VehicleBodyAssetRole.OVERLAY, VehicleBodyState.NORMAL);
        overlay.setSortOrder(1);
        overlay.setAppliesToOptionCodes("[\"OC_EXT_WHEEL_BLACK\"]");
        overlay.setAppliesToHash("applies-hash-black");
        overlay.setAppliesToCount(1);
        when(vehicleBodyAssetRepository.findActiveByScope(MODEL, COLOR)).thenReturn(List.of(fullImage, overlay));
        when(vehicleBodyPackageRepository.findReadyBySnapshot(anyString(), anyString())).thenReturn(Optional.empty());
        when(vehicleBodyPackageRepository.findGenerating(anyString())).thenReturn(Optional.empty());
        when(vehicleBodyPackageSeqRepository.nextVersion(anyString(), anyString())).thenReturn(1L);
        when(vehicleBodyPackageRepository.save(any(VehicleBodyPackage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VehicleBodyPackageDto dto = appService.publish(publishCmd());

        var overlayItem = dto.getItems().stream()
                .filter(item -> "OVERLAY".equals(item.getAssetRole())).findFirst().orElseThrow();
        assertEquals(List.of("OC_EXT_WHEEL_BLACK"), overlayItem.getAppliesToOptionCodes(),
                "发布时必须冻结适用条件，不得随资源后续修改漂移");
        var fullImageItem = dto.getItems().stream()
                .filter(item -> "FULL_IMAGE".equals(item.getAssetRole())).findFirst().orElseThrow();
        assertTrue(fullImageItem.getAppliesToOptionCodes().isEmpty());
    }

    @Test
    @DisplayName("并发插入唯一键冲突映射为 812150")
    void duplicateKeyMapsToPublishConflict() {
        when(vehicleBodyPackageRepository.findByScopeAndRequestId(anyString(), eq(REQUEST_ID)))
                .thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findActiveByScope(MODEL, COLOR))
                .thenReturn(List.of(normalFullImage(1L)));
        when(vehicleBodyPackageRepository.findReadyBySnapshot(anyString(), anyString())).thenReturn(Optional.empty());
        when(vehicleBodyPackageRepository.findGenerating(anyString())).thenReturn(Optional.empty());
        when(vehicleBodyPackageSeqRepository.nextVersion(anyString(), anyString())).thenReturn(1L);
        when(vehicleBodyPackageRepository.save(any(VehicleBodyPackage.class)))
                .thenThrow(new DuplicateKeyException("UK_VBP_ACTIVE_SCOPE"));

        assertThrows(VehicleBodyPackagePublishConflictException.class, () -> appService.publish(publishCmd()));
    }

    @Test
    @DisplayName("无 READY 包时返回 812155，不回退 GENERATING/FAILED 或其他颜色")
    void resolveWithoutReadyReturnsNotReady() {
        when(vehicleBodyReferenceResolver.resolveByConfiguration("CFG000001")).thenReturn(reference());
        when(vehicleBodyPackageRepository.findLatestReady(anyString())).thenReturn(Optional.empty());

        assertThrows(VehicleBodyPackageNotReadyException.class, () -> appService.resolve("CFG000001", null, null,
                null, null));
    }

    @Test
    @DisplayName("解析成功返回最高版本 READY 包与短期下载地址")
    void resolveReturnsDownloadUrl() {
        when(vehicleBodyReferenceResolver.resolveByConfiguration("CFG000001")).thenReturn(reference());
        when(vehicleBodyPackageRepository.findLatestReady(anyString())).thenReturn(Optional.of(readyPackage(5L)));
        when(vehicleBodyPackageStorageGateway.createDownloadUrl("OBJ-PKG")).thenReturn(
                VehicleBodyPackageDownloadUrl.builder().downloadUrl("https://cos.example.com/zip")
                        .expiresAt(1_900_000_000_000L).build());

        VehicleBodyPackageResolveResultDto result = appService.resolve("CFG000001", null, null, null, null);

        assertEquals("PKG-1", result.getPackageId());
        assertEquals("VARIANT_A", result.getResolvedVariantCode());
        assertEquals("https://cos.example.com/zip", result.getDownloadUrl());
        assertEquals(1_900_000_000_000L, result.getDownloadExpiresAt());
    }

    @Test
    @DisplayName("输入形态不互斥或缺失时返回 812151")
    void resolveRejectsAmbiguousInput() {
        assertThrows(VehicleBodyColorUnresolvedException.class,
                () -> appService.resolve(null, null, null, null, null));
        assertThrows(VehicleBodyColorUnresolvedException.class,
                () -> appService.resolve("CFG000001", MODEL, null, COLOR, null));
    }

    @Test
    @DisplayName("按 packageId 查询：非 READY 返回 812155")
    void getReadyPackageRejectsNonReady() {
        VehicleBodyPackage generating = VehicleBodyPackage.createGenerating("PKG-GEN", SCOPE_HASH, REQUEST_ID,
                MODEL, COLOR, 1L, "SNAPSHOT", "tester");
        when(vehicleBodyPackageRepository.findByPackageId("PKG-GEN")).thenReturn(Optional.of(generating));
        assertThrows(VehicleBodyPackageNotReadyException.class, () -> appService.getReadyPackage("PKG-GEN"));

        when(vehicleBodyPackageRepository.findByPackageId("PKG-404")).thenReturn(Optional.empty());
        assertThrows(VehicleBodyPackageNotReadyException.class, () -> appService.getReadyPackage("PKG-404"));
    }

    @Test
    @DisplayName("按 packageId 查询 READY 包重新签发下载地址")
    void getReadyPackageIssuesDownloadUrl() {
        when(vehicleBodyPackageRepository.findByPackageId("PKG-1")).thenReturn(Optional.of(readyPackage(2L)));
        when(vehicleBodyPackageStorageGateway.createDownloadUrl("OBJ-PKG")).thenReturn(
                VehicleBodyPackageDownloadUrl.builder().downloadUrl("https://cos.example.com/zip2")
                        .expiresAt(1_900_000_000_000L).build());
        VehicleBodyPackageResolveResultDto result = appService.getReadyPackage("PKG-1");
        assertEquals("https://cos.example.com/zip2", result.getDownloadUrl());
        assertNotNull(result.getSha256());
    }

    private VehicleBodyPackagePublishCmd publishCmd() {
        VehicleBodyPackagePublishCmd cmd = new VehicleBodyPackagePublishCmd();
        cmd.setModelCode(MODEL);
        cmd.setBodyColorOptionCode(COLOR);
        cmd.setRequestId(REQUEST_ID);
        cmd.setOperator("tester");
        return cmd;
    }

    private VehicleBodyResolvedReference reference() {
        return VehicleBodyResolvedReference.builder().modelCode(MODEL).variantCode("VARIANT_A")
                .bodyColorOptionCode(COLOR).build();
    }

    private VehicleBodyAsset normalFullImage(Long id) {
        return asset(id, VehicleBodyAssetRole.FULL_IMAGE, VehicleBodyState.NORMAL);
    }

    private VehicleBodyAsset asset(Long id, VehicleBodyAssetRole role, VehicleBodyState state) {
        Date now = new Date();
        return VehicleBodyAsset.builder()
                .id(id)
                .dimensionHash("dimension-hash-" + id)
                .modelCode(MODEL)
                .bodyColorOptionCode(COLOR)
                .viewCode(VehicleBodyViewCode.MAIN)
                .stateCode(state)
                .assetRole(role)
                .sortOrder(0)
                .currentObjectId("OBJ-" + id)
                .currentObjectKey("KEY-" + id)
                .currentAccessUrl("https://img.example.com/KEY-" + id)
                .currentContentType("image/jpeg")
                .currentSizeBytes(1024L)
                .currentEtag("etag-" + id)
                .version(2)
                .status(net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetStatus.ACTIVE)
                .createTime(now)
                .modifyTime(now)
                .rowVersion(0)
                .rowValid(true)
                .build();
    }

    private VehicleBodyPackage readyPackage(Long version) {
        VehicleBodyPackage pkg = VehicleBodyPackage.createGenerating("PKG-1", SCOPE_HASH, REQUEST_ID, MODEL, COLOR,
                version, "SNAPSHOT", "tester");
        pkg.setOssObjectId("OBJ-PKG");
        pkg.setOssObjectKey("KEY-PKG");
        pkg.setSizeBytes(4096L);
        pkg.setSha256("sha256-package");
        pkg.setManifestSha256("sha256-manifest");
        pkg.setStatus(VehicleBodyPackageStatus.READY);
        pkg.setActiveScopeHash(null);
        pkg.setPublishedAt(new Date());
        assertTrue(pkg.isReady());
        return pkg;
    }

}
