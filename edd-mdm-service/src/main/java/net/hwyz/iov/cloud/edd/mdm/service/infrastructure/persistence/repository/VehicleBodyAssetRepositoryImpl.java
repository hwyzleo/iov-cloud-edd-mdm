package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetStateInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyAssetHistory;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOperationType;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.converter.VehicleBodyAssetConverter;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyAssetHistoryMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyAssetMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyAssetHistoryPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyAssetPo;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 车型车体图资源仓储实现（Product 子域，MDM-DSN-CR-042 §4.1、§4.2）
 * <p>
 * 主表变更与历史快照在同一本地事务内完成；状态变更使用 row_version 条件更新。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class VehicleBodyAssetRepositoryImpl implements VehicleBodyAssetRepository {

    private final VehicleBodyAssetMapper vehicleBodyAssetMapper;
    private final VehicleBodyAssetHistoryMapper vehicleBodyAssetHistoryMapper;
    private final VehicleBodyAssetConverter vehicleBodyAssetConverter;

    @Override
    public VehicleBodyAsset save(VehicleBodyAsset asset, String operationType, String operator) {
        VehicleBodyAssetPo po = vehicleBodyAssetConverter.toPo(asset);
        if (po.getId() == null) {
            vehicleBodyAssetMapper.insert(po);
            asset.setId(po.getId());
        } else {
            int loadedRowVersion = asset.getRowVersion() == null ? 0 : asset.getRowVersion();
            po.setRowVersion(loadedRowVersion + 1);
            LambdaUpdateWrapper<VehicleBodyAssetPo> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(VehicleBodyAssetPo::getId, po.getId());
            wrapper.eq(VehicleBodyAssetPo::getRowVersion, loadedRowVersion);
            int affected = vehicleBodyAssetMapper.update(po, wrapper);
            if (affected == 0) {
                throw new VehicleBodyAssetStateInvalidException(
                        statusName(asset), "并发更新冲突（row_version 不匹配）");
            }
        }
        if (operationType != null) {
            VehicleBodyAssetHistoryPo historyPo = vehicleBodyAssetConverter.toHistoryPo(asset,
                    VehicleBodyOperationType.valueOf(operationType), operator);
            vehicleBodyAssetHistoryMapper.insert(historyPo);
        }
        return vehicleBodyAssetConverter.toDomain(vehicleBodyAssetMapper.selectById(po.getId()));
    }

    @Override
    public Optional<VehicleBodyAsset> findById(Long id) {
        return Optional.ofNullable(vehicleBodyAssetConverter.toDomain(vehicleBodyAssetMapper.selectById(id)))
                .filter(asset -> Boolean.TRUE.equals(asset.getRowValid()));
    }

    @Override
    public Optional<VehicleBodyAsset> findByDimensionHash(String dimensionHash) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getDimensionHash, dimensionHash);
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        return Optional.ofNullable(vehicleBodyAssetMapper.selectOne(wrapper))
                .map(vehicleBodyAssetConverter::toDomain);
    }

    @Override
    public Optional<VehicleBodyAsset> findByPendingObjectId(String pendingObjectId) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getPendingObjectId, pendingObjectId);
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        wrapper.orderByDesc(VehicleBodyAssetPo::getId);
        List<VehicleBodyAssetPo> rows = vehicleBodyAssetMapper.selectList(wrapper);
        return rows.isEmpty() ? Optional.empty()
                : Optional.ofNullable(vehicleBodyAssetConverter.toDomain(rows.get(0)));
    }

    @Override
    public List<VehicleBodyAsset> findAll(int page, int size, String modelCode, String variantCode,
                                          String bodyColorOptionCode, String stateCode, String assetRole,
                                          String status, String optionCode) {
        Page<VehicleBodyAssetPo> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = buildListWrapper(modelCode, variantCode,
                bodyColorOptionCode, stateCode, assetRole, status, optionCode);
        wrapper.orderByDesc(VehicleBodyAssetPo::getId);
        return vehicleBodyAssetMapper.selectPage(pageParam, wrapper).getRecords().stream()
                .map(vehicleBodyAssetConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long count(String modelCode, String variantCode, String bodyColorOptionCode, String stateCode,
                      String assetRole, String status, String optionCode) {
        return vehicleBodyAssetMapper.selectCount(buildListWrapper(modelCode, variantCode, bodyColorOptionCode,
                stateCode, assetRole, status, optionCode));
    }

    @Override
    public List<VehicleBodyAsset> findActiveByScope(String modelCode, String bodyColorOptionCode) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getModelCode, modelCode);
        wrapper.eq(VehicleBodyAssetPo::getViewCode, VehicleBodyViewCode.MAIN.name());
        wrapper.eq(VehicleBodyAssetPo::getStatus, VehicleBodyAssetStatus.ACTIVE.name());
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        wrapper.and(nested -> nested.eq(VehicleBodyAssetPo::getBodyColorOptionCode, bodyColorOptionCode)
                .or().isNull(VehicleBodyAssetPo::getBodyColorOptionCode));
        wrapper.orderByAsc(VehicleBodyAssetPo::getSortOrder);
        wrapper.orderByAsc(VehicleBodyAssetPo::getId);
        return vehicleBodyAssetMapper.selectList(wrapper).stream()
                .map(vehicleBodyAssetConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<VehicleBodyAsset> findActiveOverlays(String modelCode, String bodyColorOptionCode) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getModelCode, modelCode);
        wrapper.eq(VehicleBodyAssetPo::getViewCode, VehicleBodyViewCode.MAIN.name());
        wrapper.eq(VehicleBodyAssetPo::getAssetRole, VehicleBodyAssetRole.OVERLAY.name());
        wrapper.eq(VehicleBodyAssetPo::getStatus, VehicleBodyAssetStatus.ACTIVE.name());
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        wrapper.and(nested -> nested.eq(VehicleBodyAssetPo::getBodyColorOptionCode, bodyColorOptionCode)
                .or().isNull(VehicleBodyAssetPo::getBodyColorOptionCode));
        wrapper.orderByAsc(VehicleBodyAssetPo::getSortOrder);
        wrapper.orderByAsc(VehicleBodyAssetPo::getId);
        return vehicleBodyAssetMapper.selectList(wrapper).stream()
                .map(vehicleBodyAssetConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<VehicleBodyAsset> findFirstByDimension(String modelCode, String variantCode,
                                                           String bodyColorOptionCode,
                                                           VehicleBodyViewCode viewCode,
                                                           VehicleBodyState stateCode,
                                                           VehicleBodyAssetRole assetRole) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getModelCode, modelCode);
        if (variantCode == null) {
            wrapper.isNull(VehicleBodyAssetPo::getVariantCode);
        } else {
            wrapper.eq(VehicleBodyAssetPo::getVariantCode, variantCode);
        }
        wrapper.eq(VehicleBodyAssetPo::getBodyColorOptionCode, bodyColorOptionCode);
        wrapper.eq(VehicleBodyAssetPo::getViewCode, viewCode.name());
        wrapper.eq(VehicleBodyAssetPo::getStateCode, stateCode.name());
        wrapper.eq(VehicleBodyAssetPo::getAssetRole, assetRole.name());
        wrapper.eq(VehicleBodyAssetPo::getStatus, VehicleBodyAssetStatus.ACTIVE.name());
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        wrapper.orderByAsc(VehicleBodyAssetPo::getSortOrder);
        wrapper.orderByAsc(VehicleBodyAssetPo::getId);
        wrapper.last("LIMIT 1");
        return Optional.ofNullable(vehicleBodyAssetMapper.selectOne(wrapper))
                .map(vehicleBodyAssetConverter::toDomain);
    }

    @Override
    public boolean existsByModelCode(String modelCode) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getModelCode, modelCode);
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        return vehicleBodyAssetMapper.selectCount(wrapper) > 0;
    }

    @Override
    public boolean existsByVariantCode(String variantCode) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getVariantCode, variantCode);
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        return vehicleBodyAssetMapper.selectCount(wrapper) > 0;
    }

    @Override
    public boolean existsByBodyColorOptionCode(String bodyColorOptionCode) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getBodyColorOptionCode, bodyColorOptionCode);
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        return vehicleBodyAssetMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void delete(VehicleBodyAsset asset, String operator) {
        VehicleBodyAssetHistoryPo historyPo = vehicleBodyAssetConverter.toHistoryPo(asset,
                VehicleBodyOperationType.DELETE, operator);
        vehicleBodyAssetHistoryMapper.insert(historyPo);
        vehicleBodyAssetMapper.deleteById(asset.getId());
    }

    @Override
    public List<VehicleBodyAssetHistory> findHistoryByAssetId(Long assetId) {
        LambdaQueryWrapper<VehicleBodyAssetHistoryPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetHistoryPo::getEntityId, assetId);
        wrapper.orderByDesc(VehicleBodyAssetHistoryPo::getVersion);
        wrapper.orderByDesc(VehicleBodyAssetHistoryPo::getSnapshotId);
        return vehicleBodyAssetHistoryMapper.selectList(wrapper).stream()
                .map(vehicleBodyAssetConverter::toHistoryDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsHistory(Long snapshotId) {
        return vehicleBodyAssetHistoryMapper.selectById(snapshotId) != null;
    }

    @Override
    public boolean existsByDimensionHashExcluding(String dimensionHash, Long excludeId) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getDimensionHash, dimensionHash);
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        if (excludeId != null) {
            wrapper.ne(VehicleBodyAssetPo::getId, excludeId);
        }
        return vehicleBodyAssetMapper.selectCount(wrapper) > 0;
    }

    @Override
    public boolean existsByIdAndStatus(Long id, VehicleBodyAssetStatus status) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getId, id);
        wrapper.eq(VehicleBodyAssetPo::getStatus, status.name());
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        return vehicleBodyAssetMapper.selectCount(wrapper) > 0;
    }

    private LambdaQueryWrapper<VehicleBodyAssetPo> buildListWrapper(String modelCode, String variantCode,
                                                                   String bodyColorOptionCode, String stateCode,
                                                                   String assetRole, String status,
                                                                   String optionCode) {
        LambdaQueryWrapper<VehicleBodyAssetPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyAssetPo::getRowValid, true);
        wrapper.eq(isNotBlank(modelCode), VehicleBodyAssetPo::getModelCode, modelCode);
        wrapper.eq(isNotBlank(variantCode), VehicleBodyAssetPo::getVariantCode, variantCode);
        wrapper.eq(isNotBlank(bodyColorOptionCode), VehicleBodyAssetPo::getBodyColorOptionCode, bodyColorOptionCode);
        wrapper.eq(isNotBlank(stateCode), VehicleBodyAssetPo::getStateCode, stateCode);
        wrapper.eq(isNotBlank(assetRole), VehicleBodyAssetPo::getAssetRole, assetRole);
        wrapper.eq(isNotBlank(status), VehicleBodyAssetPo::getStatus, status);
        if (isNotBlank(optionCode)) {
            // 适用选装条件为库内规范化 JSON 数组；命中语义为「数组包含该 Option Code」
            wrapper.apply("JSON_CONTAINS(applies_to_option_codes, JSON_QUOTE({0}))", optionCode);
        }
        return wrapper;
    }

    private static boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static String statusName(VehicleBodyAsset asset) {
        return asset.getStatus() == null ? "UNKNOWN" : asset.getStatus().name();
    }

}
