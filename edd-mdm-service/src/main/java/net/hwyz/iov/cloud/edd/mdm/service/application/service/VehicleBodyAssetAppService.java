package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.application.assembler.VehicleBodyDomainAssembler;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetReplaceCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetUpdateCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetUploadCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.query.VehicleBodyAssetQuery;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetHistoryDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetPreviewDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetUploadResultDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyOverlayFamilyDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyOverlayScopeDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyImageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetDimensionConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetHistoryNotExistException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetNotExistException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetStateInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyStateOrRoleInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.OptionFamily;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyDimensions;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.OptionFamilyStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.OptionFamilyRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.VehicleBodyReferenceResolver;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyOverlayProperties;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 车型车体图资源应用服务（Product 子域，MDM-DSN-CR-042 US-138 / F30；MDM-DSN-CR-043 US-141）
 * <p>
 * 编排 EDD-OSS 图片上传票据、完成确认、替换与资源生命周期；预签名 uploadUrl 只在响应中返回，
 * 不落库、不进入历史快照、不写日志。OSS 网络调用不持有数据库长事务。
 * OVERLAY 的适用外饰选装条件在创建与元数据修改时透传、校验并参与维度摘要。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleBodyAssetAppService {

    private final VehicleBodyAssetRepository vehicleBodyAssetRepository;
    private final VehicleBodyImageGateway vehicleBodyImageGateway;
    private final VehicleBodyReferenceResolver vehicleBodyReferenceResolver;
    private final VehicleBodyOverlayProperties vehicleBodyOverlayProperties;
    private final OptionFamilyRepository optionFamilyRepository;
    private final VehicleBodyOperatorResolver vehicleBodyOperatorResolver;

    /**
     * 创建资源并申请 EDD-OSS 上传票据。
     *
     * @param cmd 上传命令
     * @return 资源与上传票据
     */
    @Transactional(rollbackFor = Exception.class)
    public VehicleBodyAssetUploadResultDto createUpload(VehicleBodyAssetUploadCmd cmd) {
        String operator = vehicleBodyOperatorResolver.resolve(cmd.getOperator());
        VehicleBodyDimensions dimensions = dimensionsOf(cmd.getModelCode(), cmd.getVariantCode(),
                cmd.getBodyColorOptionCode(), cmd.getViewCode(), cmd.getStateCode(), cmd.getAssetRole(),
                cmd.getSortOrder(), cmd.getAppliesToOptionCodes());
        validateReferences(dimensions);
        assertDimensionAvailable(dimensions.hash(), null);

        VehicleBodyAsset asset = VehicleBodyAsset.createDraft(dimensions, cmd.getOriginalFilename(),
                cmd.getContentType(), cmd.getSizeBytes(), cmd.getWidth(), cmd.getHeight(), cmd.getDescription(),
                operator);
        VehicleBodyImageUploadTicket ticket = vehicleBodyImageGateway.generateUpload(cmd.getOriginalFilename(),
                cmd.getContentType(), cmd.getSizeBytes());
        asset.attachPendingUpload(ticket, operator);
        VehicleBodyAsset saved = persist(asset, "CREATE", operator);
        log.info("创建车型车体图资源 id={}, model={}, color={}, state={}, role={}, appliesTo={}", saved.getId(),
                saved.getModelCode(), saved.getBodyColorOptionCode(), saved.getStateCode(), saved.getAssetRole(),
                saved.getAppliesToOptionCodes());
        return VehicleBodyAssetUploadResultDto.builder()
                .asset(VehicleBodyDomainAssembler.toDto(saved))
                .objectId(ticket.getObjectId())
                .objectKey(ticket.getObjectKey())
                .uploadUrl(ticket.getUploadUrl())
                .httpMethod(ticket.getHttpMethod())
                .contentType(ticket.getContentType())
                .expiresAt(ticket.getExpiresAt())
                .build();
    }

    /**
     * 叠加层适用选装条件的可选范围（MDM-DSN-CR-043 §11.3、§11.6）。
     * <p>
     * 选项族候选完全由服务端白名单决定（可包含附件族，如 OF_ACC_SPARE_TIRE），
     * 与校验逻辑共用同一份配置，前端不再按 OF_EXT_ 前缀推断；白名单中不存在或非 ACTIVE 的族不下发。
     *
     * @return 上限与可选族
     */
    public VehicleBodyOverlayScopeDto getOverlayScope() {
        List<VehicleBodyOverlayFamilyDto> families = new ArrayList<>();
        List<String> configured = vehicleBodyOverlayProperties.getAllowedOptionFamilies() == null
                ? List.of() : vehicleBodyOverlayProperties.getAllowedOptionFamilies();
        for (String familyCode : configured) {
            if (familyCode == null || familyCode.isBlank()) {
                continue;
            }
            OptionFamily optionFamily = optionFamilyRepository.findByCode(familyCode.trim()).orElse(null);
            if (optionFamily == null) {
                log.warn("叠加层白名单选项族不存在，已跳过下发: {}", familyCode);
                continue;
            }
            if (optionFamily.getStatus() != OptionFamilyStatus.ACTIVE) {
                log.warn("叠加层白名单选项族非 ACTIVE，已跳过下发: {} ({})", familyCode, optionFamily.getStatus());
                continue;
            }
            families.add(VehicleBodyOverlayFamilyDto.builder()
                    .code(optionFamily.getCode())
                    .name(optionFamily.getName())
                    .nameLocal(optionFamily.getNameLocal())
                    .build());
        }
        return VehicleBodyOverlayScopeDto.builder()
                .maxOptionCodes(vehicleBodyOverlayProperties.getMaxOptionCodes())
                .families(families)
                .build();
    }

    /**
     * 完成初次上传确认；重试复用同一 pendingObjectId。
     *
     * @param id       资源主键
     * @param operator 操作人
     * @return 资源 DTO
     */
    @Transactional(rollbackFor = Exception.class)
    public VehicleBodyAssetDto completeUpload(Long id, String operator) {
        String actualOperator = vehicleBodyOperatorResolver.resolve(operator);
        VehicleBodyAsset asset = load(id);
        if (asset.getCurrentObjectId() != null && asset.getPendingObjectId() == null) {
            log.info("车体图资源已完成上传确认，幂等返回 id={}", id);
            return VehicleBodyDomainAssembler.toDto(asset);
        }
        String pendingObjectId = asset.getPendingObjectId();
        if (pendingObjectId == null) {
            throw new VehicleBodyAssetStateInvalidException(asset.stateName(), "缺少待确认上传对象");
        }
        asset.completeUpload(vehicleBodyImageGateway.completeUpload(pendingObjectId), actualOperator);
        VehicleBodyAsset saved = persist(asset, "UPLOAD", actualOperator);
        return VehicleBodyDomainAssembler.toDto(saved);
    }

    /**
     * 创建替换上传任务：保留旧 current 直至替换完成。
     *
     * @param id  资源主键
     * @param cmd 替换命令
     * @return 资源与上传票据
     */
    @Transactional(rollbackFor = Exception.class)
    public VehicleBodyAssetUploadResultDto beginReplacement(Long id, VehicleBodyAssetReplaceCmd cmd) {
        String operator = vehicleBodyOperatorResolver.resolve(cmd.getOperator());
        VehicleBodyAsset asset = load(id);
        asset.beginReplacement(null, cmd.getOriginalFilename(), cmd.getContentType(), cmd.getSizeBytes(), operator);
        VehicleBodyImageUploadTicket ticket = vehicleBodyImageGateway.generateUpload(cmd.getOriginalFilename(),
                cmd.getContentType(), cmd.getSizeBytes());
        asset.attachPendingUpload(ticket, operator);
        VehicleBodyAsset saved = persist(asset, "REPLACE", operator);
        return VehicleBodyAssetUploadResultDto.builder()
                .asset(VehicleBodyDomainAssembler.toDto(saved))
                .objectId(ticket.getObjectId())
                .objectKey(ticket.getObjectKey())
                .uploadUrl(ticket.getUploadUrl())
                .httpMethod(ticket.getHttpMethod())
                .contentType(ticket.getContentType())
                .expiresAt(ticket.getExpiresAt())
                .build();
    }

    /**
     * 完成替换：一次性切换 current 并自增版本，旧对象不物理删除。
     *
     * @param id       资源主键
     * @param operator 操作人
     * @return 资源 DTO
     */
    @Transactional(rollbackFor = Exception.class)
    public VehicleBodyAssetDto completeReplacement(Long id, String operator) {
        String actualOperator = vehicleBodyOperatorResolver.resolve(operator);
        VehicleBodyAsset asset = load(id);
        String pendingObjectId = asset.getPendingObjectId();
        if (pendingObjectId == null) {
            if (asset.getCurrentObjectId() != null) {
                log.info("车体图资源无待确认替换对象，幂等返回 id={}", id);
                return VehicleBodyDomainAssembler.toDto(asset);
            }
            throw new VehicleBodyAssetStateInvalidException(asset.stateName(), "缺少待确认替换对象");
        }
        asset.completeReplacement(vehicleBodyImageGateway.completeUpload(pendingObjectId), actualOperator);
        VehicleBodyAsset saved = persist(asset, "REPLACE", actualOperator);
        return VehicleBodyDomainAssembler.toDto(saved);
    }

    /**
     * 修改维度或展示元数据（不写 OSS）。
     *
     * @param id  资源主键
     * @param cmd 修改命令
     * @return 资源 DTO
     */
    @Transactional(rollbackFor = Exception.class)
    public VehicleBodyAssetDto updateMetadata(Long id, VehicleBodyAssetUpdateCmd cmd) {
        String operator = vehicleBodyOperatorResolver.resolve(cmd.getOperator());
        VehicleBodyAsset asset = load(id);
        VehicleBodyDimensions dimensions = null;
        if (hasAnyDimensionInput(cmd)) {
            dimensions = dimensionsOf(
                    firstNonBlank(cmd.getModelCode(), asset.getModelCode()),
                    cmd.getVariantCode(),
                    cmd.getBodyColorOptionCode(),
                    firstNonBlank(cmd.getViewCode(), nameOf(asset.getViewCode())),
                    firstNonBlank(cmd.getStateCode(), nameOf(asset.getStateCode())),
                    firstNonBlank(cmd.getAssetRole(), nameOf(asset.getAssetRole())),
                    cmd.getSortOrder() == null ? asset.getSortOrder() : cmd.getSortOrder(),
                    mergeAppliesToOptionCodes(cmd, asset));
            validateReferences(dimensions);
            assertDimensionAvailable(dimensions.hash(), id);
        }
        asset.modifyMetadata(dimensions, cmd.getWidth(), cmd.getHeight(), cmd.getDescription(), operator);
        VehicleBodyAsset saved = persist(asset, "UPDATE", operator);
        return VehicleBodyDomainAssembler.toDto(saved);
    }

    /**
     * 删除草稿资源（保留 DELETE 历史快照，不删除 OSS 对象）。
     *
     * @param id       资源主键
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteAsset(Long id, String operator) {
        String actualOperator = vehicleBodyOperatorResolver.resolve(operator);
        VehicleBodyAsset asset = load(id);
        asset.deleteDraft();
        vehicleBodyAssetRepository.delete(asset, actualOperator);
        log.info("删除车型车体图草稿资源 id={}, operator={}", id, actualOperator);
    }

    /**
     * 激活资源。
     *
     * @param id       资源主键
     * @param operator 操作人
     * @return 资源 DTO
     */
    @Transactional(rollbackFor = Exception.class)
    public VehicleBodyAssetDto activate(Long id, String operator) {
        String actualOperator = vehicleBodyOperatorResolver.resolve(operator);
        VehicleBodyAsset asset = load(id);
        asset.activate(actualOperator);
        return VehicleBodyDomainAssembler.toDto(persist(asset, "ACTIVATE", actualOperator));
    }

    /**
     * 停用资源；已发布资源包不被修改。
     *
     * @param id       资源主键
     * @param operator 操作人
     * @return 资源 DTO
     */
    @Transactional(rollbackFor = Exception.class)
    public VehicleBodyAssetDto deactivate(Long id, String operator) {
        String actualOperator = vehicleBodyOperatorResolver.resolve(operator);
        VehicleBodyAsset asset = load(id);
        asset.deactivate(actualOperator);
        return VehicleBodyDomainAssembler.toDto(persist(asset, "DEACTIVATE", actualOperator));
    }

    /**
     * 查询资源详情。
     *
     * @param id 资源主键
     * @return 资源 DTO
     */
    public VehicleBodyAssetDto getAsset(Long id) {
        return VehicleBodyDomainAssembler.toDto(load(id));
    }

    /**
     * 组合过滤分页查询。
     *
     * @param query 查询条件
     * @return 资源列表
     */
    public List<VehicleBodyAssetDto> listAssets(VehicleBodyAssetQuery query) {
        VehicleBodyAssetQuery actual = normalize(query);
        return vehicleBodyAssetRepository.findAll(actual.getPage(), actual.getSize(), actual.getModelCode(),
                        actual.getVariantCode(), actual.getBodyColorOptionCode(), actual.getStateCode(),
                        actual.getAssetRole(), actual.getStatus(), actual.getOptionCode()).stream()
                .map(VehicleBodyDomainAssembler::toDto)
                .toList();
    }

    /**
     * 组合过滤计数。
     *
     * @param query 查询条件
     * @return 总数
     */
    public long countAssets(VehicleBodyAssetQuery query) {
        VehicleBodyAssetQuery actual = normalize(query);
        return vehicleBodyAssetRepository.count(actual.getModelCode(), actual.getVariantCode(),
                actual.getBodyColorOptionCode(), actual.getStateCode(), actual.getAssetRole(), actual.getStatus(),
                actual.getOptionCode());
    }

    /**
     * 版本降序历史快照。
     *
     * @param id 资源主键
     * @return 历史快照
     */
    public List<VehicleBodyAssetHistoryDto> findHistory(Long id) {
        if (id == null) {
            throw new VehicleBodyAssetNotExistException("null");
        }
        List<VehicleBodyAssetHistoryDto> history = vehicleBodyAssetRepository.findHistoryByAssetId(id).stream()
                .map(VehicleBodyDomainAssembler::toHistoryDto)
                .toList();
        if (history.isEmpty()) {
            // 无任何快照时：主表存在则视为历史缺失，主表不存在则由 812143 表达
            load(id);
            throw new VehicleBodyAssetHistoryNotExistException(String.valueOf(id));
        }
        return history;
    }

    /**
     * 当前对象预览信息；无已确认对象时 previewable=false。
     *
     * @param id 资源主键
     * @return 预览 DTO
     */
    public VehicleBodyAssetPreviewDto preview(Long id) {
        return VehicleBodyDomainAssembler.toPreviewDto(load(id));
    }

    private VehicleBodyAsset load(Long id) {
        if (id == null) {
            throw new VehicleBodyAssetNotExistException("null");
        }
        return vehicleBodyAssetRepository.findById(id)
                .orElseThrow(() -> new VehicleBodyAssetNotExistException(String.valueOf(id)));
    }

    private VehicleBodyAsset persist(VehicleBodyAsset asset, String operationType, String operator) {
        try {
            return vehicleBodyAssetRepository.save(asset, operationType, operator);
        } catch (DuplicateKeyException e) {
            throw new VehicleBodyAssetDimensionConflictException(asset.getDimensionHash());
        }
    }

    private void assertDimensionAvailable(String dimensionHash, Long excludeId) {
        if (vehicleBodyAssetRepository.existsByDimensionHashExcluding(dimensionHash, excludeId)) {
            throw new VehicleBodyAssetDimensionConflictException(dimensionHash);
        }
    }

    private void validateReferences(VehicleBodyDimensions dimensions) {
        vehicleBodyReferenceResolver.validateModelAndVariant(dimensions.getModelCode(), dimensions.getVariantCode());
        if (dimensions.getBodyColorOptionCode() != null) {
            vehicleBodyReferenceResolver.validateBodyColor(dimensions.getBodyColorOptionCode());
        }
        vehicleBodyReferenceResolver.validateOverlayConditions(dimensions.getAppliesToOptionCodes());
    }

    private VehicleBodyDimensions dimensionsOf(String modelCode, String variantCode, String bodyColorOptionCode,
                                               String viewCode, String stateCode, String assetRole,
                                               Integer sortOrder, List<String> appliesToOptionCodes) {
        VehicleBodyViewCode view = VehicleBodyViewCode.fromValue(blankToDefault(viewCode, VehicleBodyViewCode.MAIN.name()))
                .orElseThrow(() -> new VehicleBodyStateOrRoleInvalidException("视角取值非法: " + viewCode));
        VehicleBodyState state = VehicleBodyState.fromValue(blankToDefault(stateCode,
                        VehicleBodyState.DEFAULT_STATE.name()))
                .orElseThrow(() -> new VehicleBodyStateOrRoleInvalidException("车体状态取值非法: " + stateCode));
        VehicleBodyAssetRole role = VehicleBodyAssetRole.fromValue(assetRole)
                .orElseThrow(() -> new VehicleBodyStateOrRoleInvalidException("资源形态取值非法: " + assetRole));
        VehicleBodyOverlayCondition overlayCondition = VehicleBodyOverlayCondition.of(appliesToOptionCodes,
                vehicleBodyOverlayProperties.getMaxOptionCodes());
        return VehicleBodyDimensions.of(modelCode, variantCode, bodyColorOptionCode, view, state, role, sortOrder,
                overlayCondition);
    }

    /**
     * 修改命令的条件合并语义：null 表示保持不变，空集合表示清空，非空表示替换。
     *
     * @param cmd   修改命令
     * @param asset 当前资源
     * @return 合并后的条件码
     */
    private static List<String> mergeAppliesToOptionCodes(VehicleBodyAssetUpdateCmd cmd, VehicleBodyAsset asset) {
        if (cmd.getAppliesToOptionCodes() != null) {
            return cmd.getAppliesToOptionCodes();
        }
        VehicleBodyOverlayCondition current = asset.overlayCondition();
        return current == null ? null : current.getOptionCodes();
    }

    private static boolean hasAnyDimensionInput(VehicleBodyAssetUpdateCmd cmd) {
        return cmd.getModelCode() != null || cmd.getVariantCode() != null || cmd.getBodyColorOptionCode() != null
                || cmd.getViewCode() != null || cmd.getStateCode() != null || cmd.getAssetRole() != null
                || cmd.getSortOrder() != null || cmd.getAppliesToOptionCodes() != null;
    }

    private static VehicleBodyAssetQuery normalize(VehicleBodyAssetQuery query) {
        VehicleBodyAssetQuery actual = query == null ? new VehicleBodyAssetQuery() : query;
        if (actual.getPage() == null || actual.getPage() < 1) {
            actual.setPage(1);
        }
        if (actual.getSize() == null || actual.getSize() < 1) {
            actual.setSize(10);
        }
        return actual;
    }

    private static String blankToDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static String firstNonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String nameOf(Enum<?> value) {
        return value == null ? null : value.name();
    }

}
