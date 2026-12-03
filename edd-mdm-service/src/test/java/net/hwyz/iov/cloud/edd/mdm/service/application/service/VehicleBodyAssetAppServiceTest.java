package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetReplaceCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetUpdateCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetUploadCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetUploadResultDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyImageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetDimensionConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetFileInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetStateInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOssUnavailableException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOverlayConditionConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyStateOrRoleInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.OptionFamily;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.OptionFamilyStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyDimensions;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.OptionFamilyRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.VehicleBodyReferenceResolver;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyOverlayProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 车体图资源应用服务单元测试（MDM-DSN-CR-042 F30 / US-138）
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("车体图资源上传编排与 fail-closed")
class VehicleBodyAssetAppServiceTest {

    private static final String MODEL = "MODEL_A";
    private static final String COLOR = "OC_EXT_BODY_COLOR_BLACK";

    @Mock
    private VehicleBodyAssetRepository vehicleBodyAssetRepository;
    @Mock
    private VehicleBodyImageGateway vehicleBodyImageGateway;
    @Mock
    private VehicleBodyReferenceResolver vehicleBodyReferenceResolver;
    @Mock
    private OptionFamilyRepository optionFamilyRepository;

    private VehicleBodyAssetAppService appService;

    @BeforeEach
    void setUp() {
        appService = new VehicleBodyAssetAppService(vehicleBodyAssetRepository, vehicleBodyImageGateway,
                vehicleBodyReferenceResolver, new VehicleBodyOverlayProperties(), optionFamilyRepository,
                new VehicleBodyOperatorResolver());
    }

    @Test
    @DisplayName("创建上传任务：只在资源上保存对象标识，预签名地址仅出现在响应中")
    void createUploadKeepsPresignedUrlOutOfAggregate() {
        when(vehicleBodyAssetRepository.existsByDimensionHashExcluding(anyString(), eq(null))).thenReturn(false);
        when(vehicleBodyImageGateway.generateUpload("car.jpg", "image/jpeg", 1024L)).thenReturn(ticket());
        when(vehicleBodyAssetRepository.save(any(VehicleBodyAsset.class), eq("CREATE"), anyString()))
                .thenAnswer(invocation -> {
                    VehicleBodyAsset asset = invocation.getArgument(0);
                    asset.setId(88L);
                    return asset;
                });

        VehicleBodyAssetUploadResultDto result = appService.createUpload(uploadCmd());

        ArgumentCaptor<VehicleBodyAsset> captor = ArgumentCaptor.forClass(VehicleBodyAsset.class);
        verify(vehicleBodyAssetRepository).save(captor.capture(), eq("CREATE"), eq("tester"));
        VehicleBodyAsset saved = captor.getValue();
        assertEquals("OBJ-1", saved.getPendingObjectId());
        assertEquals("KEY-1", saved.getPendingObjectKey());
        assertNull(saved.getCurrentObjectId());
        assertTrue(saved.getPendingExpiresAt() != null);

        assertEquals("OBJ-1", result.getObjectId());
        assertEquals("https://cos.example.com/presigned", result.getUploadUrl());
        assertEquals("PUT", result.getHttpMethod());
        assertEquals(88L, result.getAsset().getId());
        // 资源 DTO 不携带预签名地址
        assertFalse(result.getAsset().getCurrentAccessUrl() != null);
    }

    @Test
    @DisplayName("维度重复在调用 OSS 之前即被拒绝（812144）")
    void dimensionConflictRejectedBeforeOss() {
        when(vehicleBodyAssetRepository.existsByDimensionHashExcluding(anyString(), eq(null))).thenReturn(true);
        assertThrows(VehicleBodyAssetDimensionConflictException.class, () -> appService.createUpload(uploadCmd()));
        verify(vehicleBodyImageGateway, never()).generateUpload(any(), any(), any());
        verify(vehicleBodyAssetRepository, never()).save(any(), any(), any());
    }

    @Test
    @DisplayName("OSS 不可用时 fail-closed，不落任何资源")
    void ossFailureIsFailClosed() {
        when(vehicleBodyAssetRepository.existsByDimensionHashExcluding(anyString(), eq(null))).thenReturn(false);
        when(vehicleBodyImageGateway.generateUpload(any(), any(), any()))
                .thenThrow(new VehicleBodyOssUnavailableException("图片上传申请失败"));
        assertThrows(VehicleBodyOssUnavailableException.class, () -> appService.createUpload(uploadCmd()));
        verify(vehicleBodyAssetRepository, never()).save(any(), any(), any());
    }

    @Test
    @DisplayName("非法视角/角色与文件声明在调用 OSS 之前被拒绝")
    void invalidFixedValuesRejected() {
        VehicleBodyAssetUploadCmd badRole = uploadCmd();
        badRole.setAssetRole("BANNER");
        assertThrows(VehicleBodyStateOrRoleInvalidException.class, () -> appService.createUpload(badRole));

        VehicleBodyAssetUploadCmd badView = uploadCmd();
        badView.setViewCode("SIDE");
        assertThrows(VehicleBodyStateOrRoleInvalidException.class, () -> appService.createUpload(badView));

        VehicleBodyAssetUploadCmd badFile = uploadCmd();
        badFile.setContentType("image/svg+xml");
        assertThrows(VehicleBodyAssetFileInvalidException.class, () -> appService.createUpload(badFile));

        verify(vehicleBodyImageGateway, never()).generateUpload(any(), any(), any());
    }

    @Test
    @DisplayName("FULL_IMAGE 缺少颜色时拒绝创建")
    void fullImageRequiresColor() {
        VehicleBodyAssetUploadCmd cmd = uploadCmd();
        cmd.setBodyColorOptionCode(null);
        assertThrows(VehicleBodyStateOrRoleInvalidException.class, () -> appService.createUpload(cmd));
    }

    @Test
    @DisplayName("complete 幂等：已有 current 且无 pending 时不再调用 OSS")
    void completeUploadIsIdempotent() {
        VehicleBodyAsset asset = uploadedAsset();
        when(vehicleBodyAssetRepository.findById(1L)).thenReturn(Optional.of(asset));

        VehicleBodyAssetDto dto = appService.completeUpload(1L, "tester");

        assertEquals("OBJ-1", dto.getCurrentObjectId());
        verify(vehicleBodyImageGateway, never()).completeUpload(any());
        verify(vehicleBodyAssetRepository, never()).save(any(), any(), any());
    }

    @Test
    @DisplayName("complete 成功时写入 current 并清空 pending")
    void completeUploadWritesCurrent() {
        VehicleBodyAsset asset = pendingAsset();
        when(vehicleBodyAssetRepository.findById(1L)).thenReturn(Optional.of(asset));
        when(vehicleBodyImageGateway.completeUpload("OBJ-1")).thenReturn(uploaded("OBJ-1", "KEY-1"));
        when(vehicleBodyAssetRepository.save(any(VehicleBodyAsset.class), eq("UPLOAD"), anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        appService.completeUpload(1L, "tester");

        assertEquals("OBJ-1", asset.getCurrentObjectId());
        assertNull(asset.getPendingObjectId());
        assertTrue(asset.isPreviewable());
    }

    @Test
    @DisplayName("替换任务先申请票据，旧 current 保持不变")
    void beginReplacementKeepsCurrent() {
        VehicleBodyAsset asset = uploadedAsset();
        when(vehicleBodyAssetRepository.findById(1L)).thenReturn(Optional.of(asset));
        when(vehicleBodyImageGateway.generateUpload("new.png", "image/png", 2048L)).thenReturn(
                VehicleBodyImageUploadTicket.builder().objectId("OBJ-2").objectKey("KEY-2")
                        .uploadUrl("https://cos.example.com/presigned-2").httpMethod("PUT")
                        .contentType("image/png").expiresAt(System.currentTimeMillis() + 600000L).build());
        when(vehicleBodyAssetRepository.save(any(VehicleBodyAsset.class), eq("REPLACE"), anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        appService.beginReplacement(1L, VehicleBodyAssetReplaceCmd.builder()
                .originalFilename("new.png").contentType("image/png").sizeBytes(2048L).build());

        assertEquals("OBJ-1", asset.getCurrentObjectId());
        assertEquals("OBJ-2", asset.getPendingObjectId());
        assertEquals("image/png", asset.getPendingContentType());
    }

    @Test
    @DisplayName("未上传资源不可激活，且无待确认对象时 complete 报状态非法")
    void activateRequiresUploadedObject() {
        VehicleBodyAsset draft = VehicleBodyAsset.createDraft(dimensions(), "car.jpg", "image/jpeg", 1024L,
                null, null, null, "tester");
        draft.setId(1L);
        when(vehicleBodyAssetRepository.findById(1L)).thenReturn(Optional.of(draft));

        assertThrows(VehicleBodyAssetStateInvalidException.class, () -> appService.activate(1L, "tester"));
        assertThrows(VehicleBodyAssetStateInvalidException.class, () -> appService.completeUpload(1L, "tester"));
    }

    @Test
    @DisplayName("非 DRAFT 资源拒绝删除")
    void deleteRequiresDraft() {
        VehicleBodyAsset asset = uploadedAsset();
        asset.setStatus(VehicleBodyAssetStatus.ACTIVE);
        when(vehicleBodyAssetRepository.findById(1L)).thenReturn(Optional.of(asset));
        assertThrows(VehicleBodyAssetStateInvalidException.class, () -> appService.deleteAsset(1L, "tester"));
        verify(vehicleBodyAssetRepository, never()).delete(any(), any());
    }

    @Test
    @DisplayName("资源不存在返回 812143")
    void notExist() {
        when(vehicleBodyAssetRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetNotExistException.class,
                () -> appService.getAsset(404L));
    }

    @Test
    @DisplayName("OVERLAY 创建携带适用选装条件：落库固化条件，FULL_IMAGE 携带条件在调用 OSS 前被拒（812158）")
    void createUploadCarriesOverlayCondition() {
        when(vehicleBodyAssetRepository.existsByDimensionHashExcluding(anyString(), eq(null))).thenReturn(false);
        when(vehicleBodyImageGateway.generateUpload(anyString(), anyString(), anyLong())).thenReturn(ticket());
        when(vehicleBodyAssetRepository.save(any(VehicleBodyAsset.class), eq("CREATE"), anyString()))
                .thenAnswer(invocation -> {
                    VehicleBodyAsset asset = invocation.getArgument(0);
                    asset.setId(91L);
                    return asset;
                });

        VehicleBodyAssetUploadCmd overlayCmd = uploadCmd();
        overlayCmd.setAssetRole("OVERLAY");
        overlayCmd.setSortOrder(2);
        overlayCmd.setAppliesToOptionCodes(List.of("OC_EXT_WHEEL_BLACK", "OC_EXT_TIRE_21"));

        appService.createUpload(overlayCmd);

        ArgumentCaptor<VehicleBodyAsset> captor = ArgumentCaptor.forClass(VehicleBodyAsset.class);
        verify(vehicleBodyAssetRepository).save(captor.capture(), eq("CREATE"), eq("tester"));
        VehicleBodyAsset saved = captor.getValue();
        assertEquals("[\"OC_EXT_TIRE_21\",\"OC_EXT_WHEEL_BLACK\"]", saved.getAppliesToOptionCodes(),
                "条件 JSON 必须经规范化（升序）后落库");
        assertEquals(2, saved.getAppliesToCount());
        assertNotNull(saved.getAppliesToHash());
        assertEquals(VehicleBodyDimensions.sha256Hex(saved.getAppliesToOptionCodes()), saved.getAppliesToHash());

        VehicleBodyAssetUploadCmd fullImageCmd = uploadCmd();
        fullImageCmd.setAppliesToOptionCodes(List.of("OC_EXT_WHEEL_BLACK"));
        assertThrows(VehicleBodyOverlayConditionConflictException.class,
                () -> appService.createUpload(fullImageCmd));
        verify(vehicleBodyImageGateway, times(1)).generateUpload(any(), any(), any());
    }

    @Test
    @DisplayName("修改元数据：空条件数组清空条件，null 保持原条件")
    void updateMetadataMergesOverlayCondition() {
        VehicleBodyOverlayCondition condition = VehicleBodyOverlayCondition.of(List.of("OC_EXT_WHEEL_BLACK"), 5);
        VehicleBodyDimensions conditioned = VehicleBodyDimensions.of(MODEL, null, COLOR,
                VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 1, condition);
        VehicleBodyAsset asset = VehicleBodyAsset.createDraft(conditioned, "o.png", "image/png", 512L, null, null,
                null, "tester");
        asset.setId(5L);
        when(vehicleBodyAssetRepository.findById(5L)).thenReturn(Optional.of(asset));
        when(vehicleBodyAssetRepository.existsByDimensionHashExcluding(anyString(), anyLong())).thenReturn(false);
        when(vehicleBodyAssetRepository.save(any(VehicleBodyAsset.class), eq("UPDATE"), anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VehicleBodyAssetUpdateCmd keepCmd = new VehicleBodyAssetUpdateCmd();
        keepCmd.setDescription("改说明");
        keepCmd.setOperator("tester");
        appService.updateMetadata(5L, keepCmd);
        assertEquals(condition.getJson(), asset.getAppliesToOptionCodes(), "null 条件表示不修改");

        VehicleBodyAssetUpdateCmd clearCmd = new VehicleBodyAssetUpdateCmd();
        clearCmd.setAppliesToOptionCodes(List.of());
        clearCmd.setOperator("tester");
        appService.updateMetadata(5L, clearCmd);
        assertNull(asset.getAppliesToOptionCodes());
        assertEquals(0, asset.getAppliesToCount());
        assertNotEquals(condition.getHash(), asset.getAppliesToHash());
    }

    @Test
    @DisplayName("叠加层可选范围由服务端白名单下发：附件族 OF_ACC_SPARE_TIRE 同样可下发，非 ACTIVE/不存在则跳过")
    void overlayScopeFollowsServerWhitelist() {
        when(optionFamilyRepository.findByCode("OF_EXT_WHEEL"))
                .thenReturn(Optional.of(OptionFamily.builder().code("OF_EXT_WHEEL").name("Wheel")
                        .nameLocal("轮毂").status(OptionFamilyStatus.ACTIVE).build()));
        when(optionFamilyRepository.findByCode("OF_ACC_SPARE_TIRE"))
                .thenReturn(Optional.of(OptionFamily.builder().code("OF_ACC_SPARE_TIRE").name("Spare Tire")
                        .nameLocal("备胎").status(OptionFamilyStatus.ACTIVE).build()));
        when(optionFamilyRepository.findByCode("OF_EXT_TIRE"))
                .thenReturn(Optional.of(OptionFamily.builder().code("OF_EXT_TIRE").name("Tire")
                        .nameLocal("轮胎").status(OptionFamilyStatus.INACTIVE).build()));
        when(optionFamilyRepository.findByCode("OF_EXT_LIGHTING")).thenReturn(Optional.empty());
        when(optionFamilyRepository.findByCode("OF_EXT_TWO_TONE_BODY")).thenReturn(Optional.empty());
        when(optionFamilyRepository.findByCode("OF_EXT_CALIPER_COLOR")).thenReturn(Optional.empty());
        when(optionFamilyRepository.findByCode("OF_EXT_STYLE_PACKAGE")).thenReturn(Optional.empty());

        var scope = appService.getOverlayScope();

        assertEquals(5, scope.getMaxOptionCodes());
        assertEquals(java.util.List.of("OF_EXT_WHEEL", "OF_ACC_SPARE_TIRE"),
                scope.getFamilies().stream().map(item -> item.getCode()).toList());
        assertEquals("备胎", scope.getFamilies().get(1).getNameLocal());
    }

    private VehicleBodyAssetUploadCmd uploadCmd() {
        VehicleBodyAssetUploadCmd cmd = new VehicleBodyAssetUploadCmd();
        cmd.setModelCode(MODEL);
        cmd.setBodyColorOptionCode(COLOR);
        cmd.setViewCode("MAIN");
        cmd.setStateCode("NORMAL");
        cmd.setAssetRole("FULL_IMAGE");
        cmd.setSortOrder(0);
        cmd.setOriginalFilename("car.jpg");
        cmd.setContentType("image/jpeg");
        cmd.setSizeBytes(1024L);
        cmd.setOperator("tester");
        return cmd;
    }

    private VehicleBodyDimensions dimensions() {
        return VehicleBodyDimensions.of(MODEL, null, COLOR, VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL,
                VehicleBodyAssetRole.FULL_IMAGE, 0);
    }

    private VehicleBodyImageUploadTicket ticket() {
        return VehicleBodyImageUploadTicket.builder()
                .objectId("OBJ-1")
                .objectKey("KEY-1")
                .uploadUrl("https://cos.example.com/presigned")
                .httpMethod("PUT")
                .contentType("image/jpeg")
                .expiresAt(System.currentTimeMillis() + 600000L)
                .build();
    }

    private VehicleBodyAsset pendingAsset() {
        VehicleBodyAsset asset = VehicleBodyAsset.createDraft(dimensions(), "car.jpg", "image/jpeg", 1024L,
                null, null, null, "tester");
        asset.setId(1L);
        asset.attachPendingUpload(ticket(), "tester");
        return asset;
    }

    private VehicleBodyAsset uploadedAsset() {
        VehicleBodyAsset asset = pendingAsset();
        asset.completeUpload(uploaded("OBJ-1", "KEY-1"), "tester");
        return asset;
    }

    private VehicleBodyImageObject uploaded(String objectId, String objectKey) {
        return VehicleBodyImageObject.builder()
                .objectId(objectId)
                .objectKey(objectKey)
                .accessUrl("https://img.example.com/" + objectKey)
                .contentType("image/jpeg")
                .sizeBytes(1024L)
                .etag("etag-" + objectId)
                .status("UPLOADED")
                .build();
    }

}
