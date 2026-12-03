package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageSeqRepository;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper.VehicleBodyPackageSeqMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyPackageSeqPo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.Date;

/**
 * 车型车体图资源包版本序列仓储实现（Product 子域，MDM-DSN-CR-042 §4.5）
 * <p>
 * 以 scope_hash 行锁（SELECT ... FOR UPDATE）串行化同作用域的版本分配：
 * 每个 Model+Color 作用域一行，next_version 为下一可分配版本，分配后原子递增，序号只增不复用。
 * 调用方必须处于事务中，版本分配与 Package/PackageItem 快照写入共享同一本地事务。
 *
 * @author hwyz_leo
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class VehicleBodyPackageSeqRepositoryImpl implements VehicleBodyPackageSeqRepository {

    private final VehicleBodyPackageSeqMapper vehicleBodyPackageSeqMapper;

    @Override
    public long nextVersion(String scopeHash, String operator) {
        VehicleBodyPackageSeqPo seqPo = vehicleBodyPackageSeqMapper.selectForUpdate(scopeHash);
        if (seqPo == null) {
            try {
                seqPo = VehicleBodyPackageSeqPo.builder()
                        .scopeHash(scopeHash)
                        .nextVersion(1L)
                        .createBy(operator)
                        .createTime(new Date())
                        .modifyBy(operator)
                        .modifyTime(new Date())
                        .rowVersion(0)
                        .rowValid(true)
                        .build();
                vehicleBodyPackageSeqMapper.insert(seqPo);
            } catch (DuplicateKeyException ignore) {
                log.debug("mdm_vehicle_body_package_seq 已被并发事务初始化: {}", scopeHash);
            }
            seqPo = vehicleBodyPackageSeqMapper.selectForUpdate(scopeHash);
            if (seqPo == null) {
                throw new IllegalStateException("mdm_vehicle_body_package_seq 初始化失败: " + scopeHash);
            }
        }
        long version = seqPo.getNextVersion();
        int affected = vehicleBodyPackageSeqMapper.incrementNextVersion(scopeHash, operator);
        if (affected == 0) {
            throw new IllegalStateException("mdm_vehicle_body_package_seq 自增失败: " + scopeHash);
        }
        return version;
    }

}
