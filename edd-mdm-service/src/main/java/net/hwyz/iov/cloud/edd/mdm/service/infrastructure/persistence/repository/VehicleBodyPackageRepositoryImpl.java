package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackagePublishConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyPackageItem;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageRepository;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.converter.VehicleBodyPackageConverter;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyPackageItemMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyPackageMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyPackageItemPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyPackagePo;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 车型车体图资源包仓储实现（Product 子域，MDM-DSN-CR-042 §4.3、§4.4）
 * <p>
 * 资源包与快照项在同一发布事务中创建；状态更新带 row_version 条件，冲突时抛出发布冲突。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class VehicleBodyPackageRepositoryImpl implements VehicleBodyPackageRepository {

    private final VehicleBodyPackageMapper vehicleBodyPackageMapper;
    private final VehicleBodyPackageItemMapper vehicleBodyPackageItemMapper;
    private final VehicleBodyPackageConverter vehicleBodyPackageConverter;

    @Override
    public VehicleBodyPackage save(VehicleBodyPackage vehicleBodyPackage) {
        VehicleBodyPackagePo po = vehicleBodyPackageConverter.toPo(vehicleBodyPackage);
        if (po.getId() == null) {
            vehicleBodyPackageMapper.insert(po);
            vehicleBodyPackage.setId(po.getId());
            for (VehicleBodyPackageItem item : vehicleBodyPackage.getItems()) {
                VehicleBodyPackageItemPo itemPo = vehicleBodyPackageConverter.toItemPo(item);
                vehicleBodyPackageItemMapper.insert(itemPo);
                item.setId(itemPo.getId());
            }
        } else {
            int loadedRowVersion = vehicleBodyPackage.getRowVersion() == null
                    ? 0 : vehicleBodyPackage.getRowVersion();
            po.setRowVersion(loadedRowVersion + 1);
            LambdaUpdateWrapper<VehicleBodyPackagePo> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(VehicleBodyPackagePo::getId, po.getId());
            wrapper.eq(VehicleBodyPackagePo::getRowVersion, loadedRowVersion);
            // MyBatis-Plus 默认跳过 null 字段，终态必须显式清空 active_scope_hash/failure_reason
            wrapper.set(VehicleBodyPackagePo::getActiveScopeHash, po.getActiveScopeHash());
            wrapper.set(VehicleBodyPackagePo::getFailureReason, po.getFailureReason());
            int affected = vehicleBodyPackageMapper.update(po, wrapper);
            if (affected == 0) {
                throw new VehicleBodyPackagePublishConflictException(
                        "资源包[" + vehicleBodyPackage.getPackageId() + "]状态并发更新冲突");
            }
            for (VehicleBodyPackageItem item : vehicleBodyPackage.getItems()) {
                if (item.getId() == null || item.getFileSha256() == null) {
                    continue;
                }
                LambdaUpdateWrapper<VehicleBodyPackageItemPo> itemWrapper = new LambdaUpdateWrapper<>();
                itemWrapper.eq(VehicleBodyPackageItemPo::getId, item.getId());
                itemWrapper.set(VehicleBodyPackageItemPo::getFileSha256, item.getFileSha256());
                itemWrapper.set(VehicleBodyPackageItemPo::getRowVersion, item.getRowVersion() == null
                        ? 1 : item.getRowVersion() + 1);
                vehicleBodyPackageItemMapper.update(null, itemWrapper);
            }
        }
        return findByPackageId(vehicleBodyPackage.getPackageId())
                .orElseThrow(() -> new VehicleBodyPackagePublishConflictException(
                        "资源包[" + vehicleBodyPackage.getPackageId() + "]保存后不可读"));
    }

    @Override
    public Optional<VehicleBodyPackage> findByPackageId(String packageId) {
        LambdaQueryWrapper<VehicleBodyPackagePo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyPackagePo::getPackageId, packageId);
        wrapper.eq(VehicleBodyPackagePo::getRowValid, true);
        return Optional.ofNullable(vehicleBodyPackageMapper.selectOne(wrapper))
                .map(po -> loadItems(vehicleBodyPackageConverter.toDomain(po)));
    }

    @Override
    public Optional<VehicleBodyPackage> findByScopeAndRequestId(String scopeHash, String requestId) {
        LambdaQueryWrapper<VehicleBodyPackagePo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyPackagePo::getScopeHash, scopeHash);
        wrapper.eq(VehicleBodyPackagePo::getRequestId, requestId);
        wrapper.eq(VehicleBodyPackagePo::getRowValid, true);
        return Optional.ofNullable(vehicleBodyPackageMapper.selectOne(wrapper)).map(po -> loadItems(vehicleBodyPackageConverter.toDomain(po)));
    }

    @Override
    public Optional<VehicleBodyPackage> findReadyBySnapshot(String scopeHash, String snapshotHash) {
        LambdaQueryWrapper<VehicleBodyPackagePo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyPackagePo::getScopeHash, scopeHash);
        wrapper.eq(VehicleBodyPackagePo::getSnapshotHash, snapshotHash);
        wrapper.eq(VehicleBodyPackagePo::getStatus, VehicleBodyPackageStatus.READY.name());
        wrapper.eq(VehicleBodyPackagePo::getRowValid, true);
        wrapper.orderByDesc(VehicleBodyPackagePo::getPackageVersion);
        wrapper.last("LIMIT 1");
        return Optional.ofNullable(vehicleBodyPackageMapper.selectOne(wrapper)).map(po -> loadItems(vehicleBodyPackageConverter.toDomain(po)));
    }

    @Override
    public Optional<VehicleBodyPackage> findGenerating(String scopeHash) {
        LambdaQueryWrapper<VehicleBodyPackagePo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyPackagePo::getScopeHash, scopeHash);
        wrapper.eq(VehicleBodyPackagePo::getStatus, VehicleBodyPackageStatus.GENERATING.name());
        wrapper.eq(VehicleBodyPackagePo::getRowValid, true);
        wrapper.orderByDesc(VehicleBodyPackagePo::getPackageVersion);
        wrapper.last("LIMIT 1");
        return Optional.ofNullable(vehicleBodyPackageMapper.selectOne(wrapper)).map(po -> loadItems(vehicleBodyPackageConverter.toDomain(po)));
    }

    @Override
    public Optional<VehicleBodyPackage> findLatestReady(String scopeHash) {
        LambdaQueryWrapper<VehicleBodyPackagePo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyPackagePo::getScopeHash, scopeHash);
        wrapper.eq(VehicleBodyPackagePo::getStatus, VehicleBodyPackageStatus.READY.name());
        wrapper.eq(VehicleBodyPackagePo::getRowValid, true);
        wrapper.orderByDesc(VehicleBodyPackagePo::getPackageVersion);
        wrapper.last("LIMIT 1");
        return Optional.ofNullable(vehicleBodyPackageMapper.selectOne(wrapper)).map(po -> loadItems(vehicleBodyPackageConverter.toDomain(po)));
    }

    @Override
    public List<VehicleBodyPackage> findAll(int page, int size, String modelCode, String bodyColorOptionCode,
                                            String status) {
        Page<VehicleBodyPackagePo> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<VehicleBodyPackagePo> wrapper = buildListWrapper(modelCode, bodyColorOptionCode, status);
        wrapper.orderByDesc(VehicleBodyPackagePo::getId);
        return vehicleBodyPackageMapper.selectPage(pageParam, wrapper).getRecords().stream()
                .map(po -> loadItems(vehicleBodyPackageConverter.toDomain(po)))
                .collect(Collectors.toList());
    }

    @Override
    public long count(String modelCode, String bodyColorOptionCode, String status) {
        return vehicleBodyPackageMapper.selectCount(buildListWrapper(modelCode, bodyColorOptionCode, status));
    }

    @Override
    public boolean claimForBuild(String packageId, int expectedRowVersion, String owner) {
        LambdaUpdateWrapper<VehicleBodyPackagePo> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(VehicleBodyPackagePo::getPackageId, packageId);
        wrapper.eq(VehicleBodyPackagePo::getStatus, VehicleBodyPackageStatus.GENERATING.name());
        wrapper.eq(VehicleBodyPackagePo::getRowVersion, expectedRowVersion);
        wrapper.set(VehicleBodyPackagePo::getModifyBy, owner);
        wrapper.set(VehicleBodyPackagePo::getModifyTime, new java.util.Date());
        wrapper.set(VehicleBodyPackagePo::getRowVersion, expectedRowVersion + 1);
        return vehicleBodyPackageMapper.update(null, wrapper) == 1;
    }

    @Override
    public List<VehicleBodyPackage> findPendingBuild(int limit) {
        LambdaQueryWrapper<VehicleBodyPackagePo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyPackagePo::getStatus, VehicleBodyPackageStatus.GENERATING.name());
        wrapper.eq(VehicleBodyPackagePo::getRowValid, true);
        wrapper.orderByAsc(VehicleBodyPackagePo::getCreateTime);
        wrapper.last("LIMIT " + Math.max(1, limit));
        return vehicleBodyPackageMapper.selectList(wrapper).stream()
                .map(po -> loadItems(vehicleBodyPackageConverter.toDomain(po)))
                .collect(Collectors.toList());
    }

    private VehicleBodyPackage loadItems(VehicleBodyPackage vehicleBodyPackage) {
        LambdaQueryWrapper<VehicleBodyPackageItemPo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyPackageItemPo::getPackageId, vehicleBodyPackage.getPackageId());
        wrapper.eq(VehicleBodyPackageItemPo::getRowValid, true);
        wrapper.orderByAsc(VehicleBodyPackageItemPo::getSortOrder);
        wrapper.orderByAsc(VehicleBodyPackageItemPo::getId);
        List<VehicleBodyPackageItem> items = vehicleBodyPackageItemMapper.selectList(wrapper).stream()
                .map(vehicleBodyPackageConverter::toItemDomain)
                .collect(Collectors.toList());
        vehicleBodyPackage.setItems(items);
        return vehicleBodyPackage;
    }

    private LambdaQueryWrapper<VehicleBodyPackagePo> buildListWrapper(String modelCode, String bodyColorOptionCode,
                                                                     String status) {
        LambdaQueryWrapper<VehicleBodyPackagePo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VehicleBodyPackagePo::getRowValid, true);
        wrapper.eq(modelCode != null && !modelCode.isBlank(), VehicleBodyPackagePo::getModelCode, modelCode);
        wrapper.eq(bodyColorOptionCode != null && !bodyColorOptionCode.isBlank(),
                VehicleBodyPackagePo::getBodyColorOptionCode, bodyColorOptionCode);
        wrapper.eq(status != null && !status.isBlank(), VehicleBodyPackagePo::getStatus, status);
        return wrapper;
    }

}
