package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetReplaceCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetUploadCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyPackagePublishCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.query.VehicleBodyAssetQuery;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetHistoryDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetUploadResultDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyImageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyObjectTransferGateway;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyPackageStorageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetDimensionConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetStateInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorOptionInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOssUnavailableException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOverlayConditionInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyReferenceExistsException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.ProductDomainService;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageDownloadUrl;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.ModelMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.OptionCodeMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.OptionFamilyMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VariantMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyAssetHistoryMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyAssetMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyPackageItemMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyPackageMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyPackageSeqMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.ModelPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.OptionCodePo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.OptionFamilyPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VariantPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyAssetHistoryPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyAssetPo;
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
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

/**
 * 车型车体图资源与离线资源包数据库集成测试（MDM-DSN-CR-042 §10.2、US-138～US-140）
 * <p>
 * 覆盖 V33 迁移后的五表约束、维度唯一、asset+history 同事务、物理分页、引用保护（812156）、
 * 资源包快照冻结、版本递增、同快照幂等、GENERATING 作用域唯一、READY 查询与失败保留旧 READY。
 * EDD-OSS 与 COS 使用受控替身（真实 COS/Bucket 联调不在自动化测试范围内）。
 *
 * @author hwyz_leo
 */
@SpringBootTest(properties = {
        // 集成测试不依赖框架 Topic Provisioning（本机无框架侧 Topic Definition 声明）
        "iov.kafka.topic-provisioning.enabled=false",
        // 框架 Topic 目录要求至少声明一个定义，测试使用占位定义且不连 Broker
        "iov.kafka.topic-provisioning.topics[0].name=mdm-vehicle-body-it-placeholder",
        "iov.kafka.topic-provisioning.topics[0].partitions=1",
        "iov.kafka.topic-provisioning.topics[0].replication-factor=1",
        "edd.mdm.vehicle-body.package.worker-enabled=false"
})
@Transactional
@DisplayName("车体图资源与资源包集成测试")
class VehicleBodyIntegrationTest {

    private static final String MODEL = "VBMODEL_A";
    private static final String MODEL_WITHOUT_VARIANT = "VBMODEL_B";
    private static final String VARIANT = "VBVARIANT_A";
    private static final String COLOR = "OC_EXT_BODY_COLOR_BLACK";
    private static final String OTHER_COLOR = "OC_EXT_BODY_COLOR_WHITE";

    @Autowired
    private VehicleBodyAssetAppService vehicleBodyAssetAppService;
    @Autowired
    private VehicleBodyPackageAppService vehicleBodyPackageAppService;
    @Autowired
    private VehicleBodyPackageBuildService vehicleBodyPackageBuildService;
    @Autowired
    private VehicleBodyAssetRepository vehicleBodyAssetRepository;
    @Autowired
    private ProductDomainService productDomainService;
    @Autowired
    private OptionCodeAppService optionCodeAppService;
    @Autowired
    private VehicleBodyAssetMapper vehicleBodyAssetMapper;
    @Autowired
    private VehicleBodyAssetHistoryMapper vehicleBodyAssetHistoryMapper;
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
        insertModel(MODEL_WITHOUT_VARIANT);
        insertVariant(VARIANT, MODEL);
        insertFamily("OF_EXT_BODY_COLOR", "Body Color");
        insertOptionCode(COLOR, "OF_EXT_BODY_COLOR", "Black");
        insertOptionCode(OTHER_COLOR, "OF_EXT_BODY_COLOR", "White");
        insertFamily("OF_EXT_WHEEL", "Wheel");
        insertOptionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL", "Black Wheel");
        insertOptionCode("OC_EXT_WHEEL_SILVER", "OF_EXT_WHEEL", "Silver Wheel");
        insertFamily("OF_EXT_TIRE", "Tire");
        insertOptionCode("OC_EXT_TIRE_21", "OF_EXT_TIRE", "21 inch Tire");
        // CR-043 + 方案1：外挂备胎属于附件族（OF_ACC_*），通过白名单纳入外观叠加层条件
        insertFamily("OF_ACC_SPARE_TIRE", "Spare Tire");
        insertOptionCode("OC_ACC_SPARE_TIRE_EXTERNAL", "OF_ACC_SPARE_TIRE", "External Spare Tire");
    }

    @Test
    @DisplayName("V33 迁移生效：五表可写且维度唯一约束拒绝重复")
    void migrationAndDimensionUniqueConstraint() {
        VehicleBodyAssetDto created = createDraft(MODEL, null, "NORMAL", 0, false, COLOR);
        assertNotNull(created.getId());
        assertEquals(64, created.getDimensionHash().length());
        assertEquals(1, vehicleBodyAssetMapper.selectCount(new LambdaQueryWrapper<>()));
        assertThrows(VehicleBodyAssetDimensionConflictException.class,
                () -> createDraft(MODEL, null, "NORMAL", 0, false, COLOR));
    }

    @Test
    @DisplayName("asset 主操作与历史快照同事务，历史按版本降序可查")
    void assetHistoryWrittenInSameTransaction() {
        Long id = uploadAndActivate(MODEL, null, "NORMAL");
        List<VehicleBodyAssetHistoryDto> history = vehicleBodyAssetAppService.findHistory(id);
        assertEquals("ACTIVATE", history.get(0).getOperationType());
        assertTrue(history.stream().anyMatch(row -> "CREATE".equals(row.getOperationType())));
        assertTrue(history.stream().anyMatch(row -> "UPLOAD".equals(row.getOperationType())));
        assertEquals(id, history.get(0).getEntityId());
        assertFalse(history.get(0).getModelCode().isEmpty());
    }

    @Test
    @DisplayName("替换完成后切换 current 并自增版本，历史保留旧对象引用")
    void replacementSwitchesCurrentObject() {
        Long id = uploadAndActivate(MODEL, null, "NORMAL");
        VehicleBodyAssetDto before = vehicleBodyAssetAppService.getAsset(id);
        String oldObjectId = before.getCurrentObjectId();

        when(vehicleBodyImageGateway.generateUpload("car2.png", "image/png", 2048L))
                .thenReturn(ticket("OBJ-2", "KEY-2", "image/png"));
        when(vehicleBodyImageGateway.completeUpload("OBJ-2"))
                .thenReturn(uploaded("OBJ-2", "KEY-2", "image/png", 2048L));
        vehicleBodyAssetAppService.beginReplacement(id, VehicleBodyAssetReplaceCmd.builder()
                .originalFilename("car2.png").contentType("image/png").sizeBytes(2048L).build());
        VehicleBodyAssetDto completed = vehicleBodyAssetAppService.completeReplacement(id, "tester");

        assertEquals("OBJ-2", completed.getCurrentObjectId());
        assertEquals("image/png", completed.getCurrentContentType());
        assertFalse(oldObjectId.equals(completed.getCurrentObjectId()));
        assertEquals(before.getVersion() + 1, completed.getVersion());
        assertTrue(vehicleBodyAssetAppService.findHistory(id).stream()
                .anyMatch(row -> oldObjectId.equals(row.getCurrentObjectId())));
    }

    @Test
    @DisplayName("预览：无已确认对象时明确不可预览，确认后可预览")
    void previewReflectsConfirmedObject() {
        VehicleBodyAssetDto draft = createDraft(MODEL, null, "LOCKED", 0, false, COLOR);
        var preview = vehicleBodyAssetAppService.preview(draft.getId());
        assertFalse(preview.isPreviewable());
        assertNull(preview.getAccessUrl());

        Long confirmed = uploadAndActivate(MODEL, null, "NORMAL");
        assertTrue(vehicleBodyAssetAppService.preview(confirmed).isPreviewable());
    }

    @Test
    @DisplayName("列表使用数据库物理分页并按 id 倒序")
    void listUsesPhysicalPagination() {
        createDraft(MODEL, null, "NORMAL", 0, false, COLOR);
        createDraft(MODEL, null, "LOCKED", 0, false, COLOR);
        createDraft(MODEL, VARIANT, "NORMAL", 0, false, COLOR);

        VehicleBodyAssetQuery query = VehicleBodyAssetQuery.builder().page(1).size(2).build();
        List<VehicleBodyAssetDto> page1 = vehicleBodyAssetAppService.listAssets(query);
        assertEquals(2, page1.size());
        assertEquals(3, vehicleBodyAssetAppService.countAssets(query));
        assertTrue(page1.get(0).getId() > page1.get(1).getId());
        assertEquals(1, vehicleBodyAssetAppService.listAssets(
                VehicleBodyAssetQuery.builder().page(2).size(2).build()).size());
        assertEquals(1, vehicleBodyAssetAppService.listAssets(
                VehicleBodyAssetQuery.builder().page(1).size(10).stateCode("LOCKED").build()).size());
        assertEquals(1, vehicleBodyAssetAppService.listAssets(
                VehicleBodyAssetQuery.builder().page(1).size(10).variantCode(VARIANT).build()).size());
    }

    @Test
    @DisplayName("Model/Variant/车身颜色被有效资源引用时停用或删除被拒绝（812156）")
    void referenceProtectionBlocksDeactivateAndDelete() {
        createDraft(MODEL, VARIANT, "NORMAL", 0, false, COLOR);

        assertTrue(vehicleBodyAssetRepository.existsByModelCode(MODEL));
        assertTrue(vehicleBodyAssetRepository.existsByVariantCode(VARIANT));
        assertTrue(vehicleBodyAssetRepository.existsByBodyColorOptionCode(COLOR));
        assertFalse(vehicleBodyAssetRepository.existsByBodyColorOptionCode(OTHER_COLOR));

        // Variant：无活跃 Configuration 子级，命中车体图引用保护
        assertThrows(VehicleBodyReferenceExistsException.class,
                () -> productDomainService.deactivateVariant(VARIANT, "tester"));
        assertThrows(VehicleBodyReferenceExistsException.class,
                () -> productDomainService.deleteVariant(VARIANT, "tester"));

        // Model：使用无活跃 Variant 子级的车型，命中车体图引用保护
        createDraft(MODEL_WITHOUT_VARIANT, null, "NORMAL", 0, false, COLOR);
        assertThrows(VehicleBodyReferenceExistsException.class,
                () -> productDomainService.deactivateModel(MODEL_WITHOUT_VARIANT, "tester"));
        assertThrows(VehicleBodyReferenceExistsException.class,
                () -> productDomainService.deleteModel(MODEL_WITHOUT_VARIANT, "tester"));

        // OptionCode：作为车身颜色被引用，停用与删除均拒绝
        assertThrows(VehicleBodyReferenceExistsException.class,
                () -> optionCodeAppService.deactivateOptionCode(COLOR, "tester"));
        assertThrows(VehicleBodyReferenceExistsException.class,
                () -> optionCodeAppService.deleteOptionCode(COLOR, "tester"));
    }

    @Test
    @DisplayName("V34 迁移生效：适用条件三列落库、仅条件不同共存、optionCode 筛选命中、历史快照含条件")
    void overlayConditionPersistedAndFiltered() {
        Long blackId = uploadConditionedOverlay(List.of("OC_EXT_WHEEL_BLACK"), 1);
        Long silverId = uploadConditionedOverlay(List.of("OC_EXT_WHEEL_SILVER"), 2);
        Long noConditionId = uploadOverlay(MODEL, null, "HOOD_OPEN", 3);

        VehicleBodyAssetPo black = vehicleBodyAssetMapper.selectById(blackId);
        assertEquals(List.of("OC_EXT_WHEEL_BLACK"),
                VehicleBodyOverlayCondition.restore(black.getAppliesToOptionCodes()).getOptionCodes());
        assertEquals(64, black.getAppliesToHash().length());
        assertEquals(1, black.getAppliesToCount());
        // 仅适用条件不同 → 视为不同资源，两条共存而非维度冲突
        assertEquals(List.of("OC_EXT_WHEEL_SILVER"),
                VehicleBodyOverlayCondition.restore(vehicleBodyAssetMapper.selectById(silverId)
                        .getAppliesToOptionCodes()).getOptionCodes());
        assertNotEquals(black.getDimensionHash(), vehicleBodyAssetMapper.selectById(silverId).getDimensionHash());
        // 条件为空的存量语义：条件三列为 NULL / 0
        VehicleBodyAssetPo noCondition = vehicleBodyAssetMapper.selectById(noConditionId);
        assertNull(noCondition.getAppliesToOptionCodes());
        assertNull(noCondition.getAppliesToHash());
        assertEquals(0, noCondition.getAppliesToCount());

        List<Long> filtered = vehicleBodyAssetAppService.listAssets(VehicleBodyAssetQuery.builder()
                        .page(1).size(50).optionCode("OC_EXT_WHEEL_BLACK").build())
                .stream().map(VehicleBodyAssetDto::getId).toList();
        assertEquals(List.of(blackId), filtered, "optionCode 筛选必须只命中条件包含该码的资源");

        VehicleBodyAssetHistoryPo history = vehicleBodyAssetHistoryMapper.selectList(
                        new LambdaQueryWrapper<VehicleBodyAssetHistoryPo>()
                                .eq(VehicleBodyAssetHistoryPo::getEntityId, blackId)
                                .orderByDesc(VehicleBodyAssetHistoryPo::getSnapshotId))
                .get(0);
        assertEquals(List.of("OC_EXT_WHEEL_BLACK"),
                VehicleBodyOverlayCondition.restore(history.getAppliesToOptionCodes()).getOptionCodes(),
                "历史快照必须冻结适用条件，保证审计可复算");
        assertEquals(black.getAppliesToHash(), history.getAppliesToHash());
    }

    @Test
    @DisplayName("附件族备胎条件可落库并参与维度（白名单驱动，非前缀驱动）")
    void overlayConditionAcceptsAccessorySpareTire() {
        Long spareTireOverlayId = uploadOverlayWithCondition(List.of("OC_ACC_SPARE_TIRE_EXTERNAL"), 5);

        VehicleBodyAssetPo po = vehicleBodyAssetMapper.selectById(spareTireOverlayId);
        assertEquals(List.of("OC_ACC_SPARE_TIRE_EXTERNAL"),
                VehicleBodyOverlayCondition.restore(po.getAppliesToOptionCodes()).getOptionCodes());
        assertEquals(1, po.getAppliesToCount());

        List<Long> filtered = vehicleBodyAssetAppService.listAssets(VehicleBodyAssetQuery.builder()
                        .page(1).size(50).optionCode("OC_ACC_SPARE_TIRE_EXTERNAL").build())
                .stream().map(VehicleBodyAssetDto::getId).toList();
        assertEquals(List.of(spareTireOverlayId), filtered);
    }

    @Test
    @DisplayName("叠加层可选范围下发服务端白名单（含 OF_ACC_SPARE_TIRE，不含车身颜色族）")
    void overlayScopeExposesWhitelist() {
        var scope = vehicleBodyAssetAppService.getOverlayScope();
        assertTrue(scope.getFamilies().stream().anyMatch(item -> "OF_ACC_SPARE_TIRE".equals(item.getCode())),
                "附件族备胎必须在可选范围内");
        assertTrue(scope.getFamilies().stream().noneMatch(item -> "OF_EXT_BODY_COLOR".equals(item.getCode())),
                "车身颜色族不得作为叠加层条件族");
        assertEquals(5, scope.getMaxOptionCodes());
    }

    @Test
    @DisplayName("适用条件引用非白名单族时返回 812157，不落任何资源")
    void overlayConditionRejectsNonWhitelistedFamily() {
        Long before = vehicleBodyAssetMapper.selectCount(new LambdaQueryWrapper<>());
        when(vehicleBodyImageGateway.generateUpload(anyString(), anyString(), anyLong()))
                .thenReturn(ticket("OBJ-BAD", "KEY-BAD", "image/png"));
        assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                () -> vehicleBodyAssetAppService.createUpload(VehicleBodyAssetUploadCmd.builder()
                        .modelCode(MODEL).viewCode("MAIN").stateCode("HOOD_OPEN").assetRole("OVERLAY")
                        .sortOrder(1)
                        // 车身颜色族不允许作为叠加层适用条件
                        .appliesToOptionCodes(List.of(COLOR))
                        .originalFilename("o.png").contentType("image/png").sizeBytes(512L)
                        .operator("tester").build()));
        assertEquals(before, vehicleBodyAssetMapper.selectCount(new LambdaQueryWrapper<>()));
    }

    @Test
    @DisplayName("发布快照项冻结 OVERLAY 适用条件与摘要")
    void publishFreezesOverlayCondition() {
        uploadAndActivate(MODEL, VARIANT, "NORMAL");
        Long overlayId = uploadConditionedOverlay(List.of("OC_EXT_TIRE_21", "OC_EXT_WHEEL_BLACK"), 4);

        VehicleBodyPackageDto pkg = vehicleBodyPackageAppService.publish(publishCmd("REQ-COND"));
        VehicleBodyPackageItemPo item = vehicleBodyPackageItemMapper.selectOne(
                new LambdaQueryWrapper<VehicleBodyPackageItemPo>()
                        .eq(VehicleBodyPackageItemPo::getPackageId, pkg.getPackageId())
                        .eq(VehicleBodyPackageItemPo::getAssetId, overlayId));
        assertEquals(List.of("OC_EXT_TIRE_21", "OC_EXT_WHEEL_BLACK"),
                VehicleBodyOverlayCondition.restore(item.getAppliesToOptionCodes()).getOptionCodes());
        assertEquals(vehicleBodyAssetMapper.selectById(overlayId).getAppliesToHash(), item.getAppliesToHash());
    }

    @Test
    @DisplayName("发布：版本从 1 递增、快照项冻结、同作用域 GENERATING 唯一、同 requestId 幂等")
    void publishFreezesSnapshotAndIsIdempotent() {
        Long fullImageId = uploadAndActivate(MODEL, VARIANT, "NORMAL");
        uploadOverlay(MODEL, null, "HOOD_OPEN", 1);
        uploadOverlay(MODEL, null, "HOOD_OPEN", 2);

        VehicleBodyPackageDto first = vehicleBodyPackageAppService.publish(publishCmd("REQ-1"));
        assertEquals(VehicleBodyPackageStatus.GENERATING.name(), first.getStatus());
        assertEquals(1L, first.getPackageVersion());
        assertEquals(3, first.getItems().size());
        assertEquals("assets/" + fullImageId + "-3.jpg", first.getItems().get(0).getPackagePath());
        assertTrue(first.getItems().stream().allMatch(item -> item.getSourceObjectId() != null));
        assertTrue(first.getItems().stream().allMatch(item -> item.getPackagePath().startsWith("assets/")));
        assertEquals(64, first.getSnapshotHash().length());

        // 同作用域新 requestId → 返回当前 GENERATING 任务，不新增版本
        VehicleBodyPackageDto current = vehicleBodyPackageAppService.publish(publishCmd("REQ-2"));
        assertEquals(first.getPackageId(), current.getPackageId());
        assertEquals(1, vehicleBodyPackageMapper.selectCount(new LambdaQueryWrapper<>()));

        // 同 requestId 幂等返回
        assertEquals(first.getPackageId(),
                vehicleBodyPackageAppService.publish(publishCmd("REQ-1")).getPackageId());

        // 既有资产不变：快照冻结，不因随后发布而改变
        assertTrue(vehicleBodyPackageItemMapper.selectList(new LambdaQueryWrapper<VehicleBodyPackageItemPo>()
                .eq(VehicleBodyPackageItemPo::getPackageId, first.getPackageId()))
                .stream().allMatch(item -> item.getAssetVersion() != null));
    }

    @Test
    @DisplayName("构建成功置 READY：摘要与逐文件 SHA-256 回填，可查询最高版本并签发下载地址")
    void buildReadyThenQueryLatestReady() throws Exception {
        uploadAndActivate(MODEL, VARIANT, "NORMAL");
        VehicleBodyPackageDto publishing = vehicleBodyPackageAppService.publish(publishCmd("REQ-1"));

        stubBuildDependencies();
        vehicleBodyPackageBuildService.buildPending(10);

        VehicleBodyPackagePo readyPo = vehicleBodyPackageMapper.selectOne(
                new LambdaQueryWrapper<VehicleBodyPackagePo>()
                        .eq(VehicleBodyPackagePo::getPackageId, publishing.getPackageId()));
        assertEquals(VehicleBodyPackageStatus.READY.name(), readyPo.getStatus());
        assertNull(readyPo.getActiveScopeHash());
        assertNotNull(readyPo.getSha256());
        assertNotNull(readyPo.getManifestSha256());
        assertEquals(64, readyPo.getSha256().length());
        assertTrue(readyPo.getSizeBytes() > 0);
        List<VehicleBodyPackageItemPo> items = vehicleBodyPackageItemMapper.selectList(
                new LambdaQueryWrapper<VehicleBodyPackageItemPo>()
                        .eq(VehicleBodyPackageItemPo::getPackageId, publishing.getPackageId()));
        assertTrue(items.stream().allMatch(item -> item.getFileSha256() != null));

        when(vehicleBodyPackageStorageGateway.createDownloadUrl(anyString())).thenReturn(
                VehicleBodyPackageDownloadUrl.builder().downloadUrl("https://cos.example.com/download")
                        .expiresAt(1_900_000_000_000L).build());
        var resolved = vehicleBodyPackageAppService.resolve(null, MODEL, VARIANT, COLOR, null);
        assertEquals(publishing.getPackageId(), resolved.getPackageId());
        assertEquals(VehicleBodyPackageStatus.READY.name(), resolved.getStatus());
        assertEquals("https://cos.example.com/download", resolved.getDownloadUrl());
        assertEquals(VARIANT, resolved.getResolvedVariantCode());
    }

    @Test
    @DisplayName("新包构建失败置 FAILED 保留原因，既有 READY 仍可查询")
    void buildFailureKeepsPreviousReadyQueryable() throws Exception {
        uploadAndActivate(MODEL, VARIANT, "NORMAL");
        VehicleBodyPackageDto firstRun = vehicleBodyPackageAppService.publish(publishCmd("REQ-1"));
        stubBuildDependencies();
        vehicleBodyPackageBuildService.buildPending(10);

        when(vehicleBodyImageGateway.generateUpload("car2.png", "image/png", 2048L))
                .thenReturn(ticket("OBJ-9", "KEY-9", "image/png"));
        when(vehicleBodyImageGateway.completeUpload("OBJ-9"))
                .thenReturn(uploaded("OBJ-9", "KEY-9", "image/png", 2048L));
        Long assetId = vehicleBodyAssetAppService.listAssets(
                VehicleBodyAssetQuery.builder().page(1).size(1).build()).get(0).getId();
        vehicleBodyAssetAppService.beginReplacement(assetId, VehicleBodyAssetReplaceCmd.builder()
                .originalFilename("car2.png").contentType("image/png").sizeBytes(2048L).build());
        vehicleBodyAssetAppService.completeReplacement(assetId, "tester");

        VehicleBodyPackageDto secondRun = vehicleBodyPackageAppService.publish(publishCmd("REQ-3"));
        assertFalse(firstRun.getPackageId().equals(secondRun.getPackageId()));
        assertEquals(2L, secondRun.getPackageVersion());

        when(vehicleBodyPackageStorageGateway.authorizeUpload(anyString(), anyLong(), anyString()))
                .thenThrow(new VehicleBodyOssUnavailableException("私有资源包上传授权失败"));
        vehicleBodyPackageBuildService.buildPending(10);

        VehicleBodyPackagePo failedPo = vehicleBodyPackageMapper.selectOne(
                new LambdaQueryWrapper<VehicleBodyPackagePo>()
                        .eq(VehicleBodyPackagePo::getPackageId, secondRun.getPackageId()));
        assertEquals(VehicleBodyPackageStatus.FAILED.name(), failedPo.getStatus());
        assertEquals("OSS_UNAVAILABLE", failedPo.getFailureReason());

        when(vehicleBodyPackageStorageGateway.createDownloadUrl(anyString())).thenReturn(
                VehicleBodyPackageDownloadUrl.builder().downloadUrl("https://cos.example.com/download")
                        .expiresAt(1_900_000_000_000L).build());
        assertEquals(firstRun.getPackageId(),
                vehicleBodyPackageAppService.resolve(null, MODEL, VARIANT, COLOR, null).getPackageId(),
                "既有 READY 必须保持可查询");
    }

    @Test
    @DisplayName("非车身颜色族的 Option Code 被拒绝（812146）")
    void colorMustBelongToBodyColorFamily() {
        insertFamily("OF_INT_SEAT", "Seat Material");
        insertOptionCode("OC_INT_SEAT_BLACK", "OF_INT_SEAT", "SeatBlack");
        assertThrows(VehicleBodyColorOptionInvalidException.class,
                () -> createDraft(MODEL, null, "NORMAL", 0, false, "OC_INT_SEAT_BLACK"));
    }

    @Test
    @DisplayName("非 DRAFT 资源删除被拒绝，DRAFT 删除保留 DELETE 历史")
    void deleteOnlyDraft() {
        Long activeId = uploadAndActivate(MODEL, null, "NORMAL");
        assertThrows(VehicleBodyAssetStateInvalidException.class,
                () -> vehicleBodyAssetAppService.deleteAsset(activeId, "tester"));

        VehicleBodyAssetDto draft = createDraft(MODEL, null, "LOCKED", 0, false, COLOR);
        vehicleBodyAssetAppService.deleteAsset(draft.getId(), "tester");
        assertEquals("DELETE", vehicleBodyAssetAppService.findHistory(draft.getId()).get(0).getOperationType());
        assertTrue(vehicleBodyAssetAppService.listAssets(
                        VehicleBodyAssetQuery.builder().page(1).size(50).build())
                .stream().noneMatch(row -> draft.getId().equals(row.getId())));
    }

    @Test
    @DisplayName("resource pack seq：同快照不重复分配版本（幂等）")
    void packageSeqIncreasesStrictly() {
        uploadAndActivate(MODEL, VARIANT, "NORMAL");
        VehicleBodyPackageDto first = vehicleBodyPackageAppService.publish(publishCmd("REQ-1"));
        assertEquals(1L, first.getPackageVersion());

        // 直接置 READY 释放活动作用域后再次发布
        VehicleBodyPackagePo po = vehicleBodyPackageMapper.selectOne(new LambdaQueryWrapper<VehicleBodyPackagePo>()
                .eq(VehicleBodyPackagePo::getPackageId, first.getPackageId()));
        po.setStatus(VehicleBodyPackageStatus.READY.name());
        po.setActiveScopeHash(null);
        po.setOssObjectId(java.util.UUID.randomUUID().toString());
        vehicleBodyPackageMapper.updateById(po);

        // 资源未变化：同快照幂等返回既有 READY，不重复分配版本
        VehicleBodyPackageDto sameSnapshot = vehicleBodyPackageAppService.publish(publishCmd("REQ-2"));
        assertEquals(first.getPackageId(), sameSnapshot.getPackageId());
        assertEquals(1L, sameSnapshot.getPackageVersion());
    }

    private Long uploadAndActivate(String modelCode, String variantCode, String stateCode) {
        VehicleBodyAssetDto draft = createDraft(modelCode, variantCode, stateCode, 0, false, COLOR);
        when(vehicleBodyImageGateway.completeUpload(anyString())).thenReturn(uploaded(
                "OBJ-C-" + draft.getId(), "KEY-C-" + draft.getId(), "image/jpeg", 1024L));
        vehicleBodyAssetAppService.completeUpload(draft.getId(), "tester");
        return vehicleBodyAssetAppService.activate(draft.getId(), "tester").getId();
    }

    private Long uploadOverlay(String modelCode, String variantCode, String stateCode, int sortOrder) {
        VehicleBodyAssetDto draft = createDraft(modelCode, variantCode, stateCode, sortOrder, true, COLOR);
        when(vehicleBodyImageGateway.completeUpload(anyString())).thenReturn(uploaded(
                "OBJ-O-" + draft.getId(), "KEY-O-" + draft.getId(), "image/png", 512L));
        vehicleBodyAssetAppService.completeUpload(draft.getId(), "tester");
        return vehicleBodyAssetAppService.activate(draft.getId(), "tester").getId();
    }

    private VehicleBodyAssetDto createDraft(String modelCode, String variantCode, String stateCode, int sortOrder,
                                            boolean overlay, String bodyColorOptionCode) {
        String objectId = "OBJ-PENDING-" + System.nanoTime();
        when(vehicleBodyImageGateway.generateUpload(anyString(), anyString(), anyLong()))
                .thenReturn(ticket(objectId, "KEY-" + objectId, overlay ? "image/png" : "image/jpeg"));
        VehicleBodyAssetUploadResultDto result = vehicleBodyAssetAppService.createUpload(
                VehicleBodyAssetUploadCmd.builder()
                        .modelCode(modelCode)
                        .variantCode(variantCode)
                        .bodyColorOptionCode(bodyColorOptionCode)
                        .viewCode("MAIN")
                        .stateCode(stateCode)
                        .assetRole(overlay ? "OVERLAY" : "FULL_IMAGE")
                        .sortOrder(sortOrder)
                        .originalFilename("car.jpg")
                        .contentType(overlay ? "image/png" : "image/jpeg")
                        .sizeBytes(overlay ? 512L : 1024L)
                        .width(800)
                        .height(600)
                        .description("集成测试")
                        .operator("tester")
                        .build());
        assertEquals(objectId, result.getObjectId());
        assertNotNull(result.getUploadUrl());
        assertEquals(64, result.getAsset().getDimensionHash().length());
        return result.getAsset();
    }

    private Long uploadConditionedOverlay(List<String> appliesToOptionCodes, int sortOrder) {
        return uploadOverlayWithCondition(appliesToOptionCodes, sortOrder);
    }

    private Long uploadOverlayWithCondition(List<String> appliesToOptionCodes, int sortOrder) {
        String objectId = "OBJ-PENDING-" + System.nanoTime();
        when(vehicleBodyImageGateway.generateUpload(anyString(), anyString(), anyLong()))
                .thenReturn(ticket(objectId, "KEY-" + objectId, "image/png"));
        VehicleBodyAssetUploadResultDto result = vehicleBodyAssetAppService.createUpload(
                VehicleBodyAssetUploadCmd.builder()
                        .modelCode(MODEL)
                        .viewCode("MAIN")
                        .stateCode("NORMAL")
                        .assetRole("OVERLAY")
                        .sortOrder(sortOrder)
                        .appliesToOptionCodes(appliesToOptionCodes)
                        .originalFilename("overlay.png")
                        .contentType("image/png")
                        .sizeBytes(512L)
                        .operator("tester")
                        .build());
        assertEquals(appliesToOptionCodes.size(), result.getAsset().getAppliesToOptionCodes().size());
        when(vehicleBodyImageGateway.completeUpload(anyString())).thenReturn(uploaded(
                "OBJ-CO-" + result.getAsset().getId(), "KEY-CO-" + result.getAsset().getId(), "image/png", 512L));
        vehicleBodyAssetAppService.completeUpload(result.getAsset().getId(), "tester");
        return vehicleBodyAssetAppService.activate(result.getAsset().getId(), "tester").getId();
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
                .code(code).name("VB Model").nameLocal("车体图车型")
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
                .code(code).name("VB Variant").nameLocal("车体图版本").modelCode(modelCode)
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
