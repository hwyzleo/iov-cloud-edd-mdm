package net.hwyz.iov.cloud.edd.mdm.service.domain.repository;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;

import java.util.List;
import java.util.Optional;

/**
 * 车型车体图资源包仓储（Product 子域，MDM-DSN-CR-042 §4.3、§4.4）
 * <p>
 * 资源包与快照项在同一发布事务中写入；状态更新带 row_version 条件。
 *
 * @author hwyz_leo
 */
public interface VehicleBodyPackageRepository {

    /**
     * 新增或更新资源包（含快照项）；状态更新带 row_version 条件。
     *
     * @param vehicleBodyPackage 资源包聚合
     * @return 保存后的聚合
     */
    VehicleBodyPackage save(VehicleBodyPackage vehicleBodyPackage);

    /**
     * 按外部标识查询。
     *
     * @param packageId 资源包 UUID
     * @return 资源包
     */
    Optional<VehicleBodyPackage> findByPackageId(String packageId);

    /**
     * 按作用域与幂等键查询。
     *
     * @param scopeHash 作用域摘要
     * @param requestId 发布幂等键
     * @return 资源包
     */
    Optional<VehicleBodyPackage> findByScopeAndRequestId(String scopeHash, String requestId);

    /**
     * 查询同作用域同快照的 READY 包。
     *
     * @param scopeHash    作用域摘要
     * @param snapshotHash 快照摘要
     * @return 资源包
     */
    Optional<VehicleBodyPackage> findReadyBySnapshot(String scopeHash, String snapshotHash);

    /**
     * 查询同作用域的 GENERATING 包。
     *
     * @param scopeHash 作用域摘要
     * @return 资源包
     */
    Optional<VehicleBodyPackage> findGenerating(String scopeHash);

    /**
     * 查询作用域内最高版本的 READY 包。
     *
     * @param scopeHash 作用域摘要
     * @return 资源包
     */
    Optional<VehicleBodyPackage> findLatestReady(String scopeHash);

    /**
     * 组合过滤分页查询（数据库物理分页）。
     *
     * @param page      页码
     * @param size      每页条数
     * @param modelCode 车型 code
     * @param bodyColorOptionCode 车身颜色
     * @param status    状态
     * @return 资源包列表
     */
    List<VehicleBodyPackage> findAll(int page, int size, String modelCode, String bodyColorOptionCode, String status);

    /**
     * 组合过滤计数。
     *
     * @param modelCode           车型 code
     * @param bodyColorOptionCode 车身颜色
     * @param status              状态
     * @return 总数
     */
    long count(String modelCode, String bodyColorOptionCode, String status);

    /**
     * 认领待构建任务：以 row_version 条件更新占用构建权，保证多实例下同一包只有一个 Worker 构建。
     *
     * @param packageId           资源包外部标识
     * @param expectedRowVersion  读取时的 row_version
     * @param owner               构建实例标识
     * @return true 表示认领成功
     */
    boolean claimForBuild(String packageId, int expectedRowVersion, String owner);

    /**
     * 扫描待构建的 GENERATING 资源包（Worker 恢复入口）。
     *
     * @param limit 单批上限
     * @return 资源包列表
     */
    List<VehicleBodyPackage> findPendingBuild(int limit);

}
