package net.hwyz.iov.cloud.edd.mdm.service.domain.repository;

/**
 * 车型车体图资源包版本序列仓储（Product 子域，MDM-DSN-CR-042 §4.5）
 * <p>
 * 按 scopeHash 行锁分配严格递增的 packageVersion，序号只增不复用。
 *
 * @author hwyz_leo
 */
public interface VehicleBodyPackageSeqRepository {

    /**
     * 在同一事务内分配下一个版本号。
     *
     * @param scopeHash 作用域摘要
     * @param operator  操作人
     * @return 本次可用的 packageVersion
     */
    long nextVersion(String scopeHash, String operator);

}
