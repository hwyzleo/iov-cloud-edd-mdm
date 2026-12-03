package net.hwyz.iov.cloud.edd.mdm.service.domain.repository;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyAssetHistory;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;

import java.util.List;
import java.util.Optional;

/**
 * 车型车体图资源仓储（Product 子域，MDM-DSN-CR-042 §4.1、§4.2）
 * <p>
 * 主表操作与历史快照必须处于同一本地事务；删除草稿时先写 DELETE 快照再物理删除主记录。
 *
 * @author hwyz_leo
 */
public interface VehicleBodyAssetRepository {

    /**
     * 保存主记录并写入历史快照。
     *
     * @param asset         资源聚合
     * @param operationType 历史操作类型
     * @param operator      操作人
     * @return 保存后的资源
     */
    VehicleBodyAsset save(VehicleBodyAsset asset, String operationType, String operator);

    /**
     * 按技术主键查询。
     *
     * @param id 主键
     * @return 资源
     */
    Optional<VehicleBodyAsset> findById(Long id);

    /**
     * 按维度摘要查询。
     *
     * @param dimensionHash 维度摘要
     * @return 资源
     */
    Optional<VehicleBodyAsset> findByDimensionHash(String dimensionHash);

    /**
     * 按待确认对象标识查询（完成确认重试路径）。
     *
     * @param pendingObjectId 待确认对象标识
     * @return 资源
     */
    Optional<VehicleBodyAsset> findByPendingObjectId(String pendingObjectId);

    /**
     * 组合过滤分页查询（数据库物理分页）。
     *
     * @param modelCode          车型 code
     * @param variantCode        版本 code
     * @param bodyColorOptionCode 车身颜色 Option Code
     * @param stateCode          车体状态
     * @param assetRole          资源形态
     * @param status             生命周期状态
     * @param optionCode         适用选装 Option Code（匹配条件命中），可为空
     * @param page               页码，从 1 开始
     * @param size               每页条数
     * @return 分页资源
     */
    List<VehicleBodyAsset> findAll(int page, int size, String modelCode, String variantCode,
                                   String bodyColorOptionCode, String stateCode, String assetRole, String status,
                                   String optionCode);

    /**
     * 组合过滤计数。
     *
     * @param modelCode          车型 code
     * @param variantCode        版本 code
     * @param bodyColorOptionCode 车身颜色 Option Code
     * @param stateCode          车体状态
     * @param assetRole          资源形态
     * @param status             生命周期状态
     * @param optionCode         适用选装 Option Code（匹配条件命中），可为空
     * @return 总数
     */
    long count(String modelCode, String variantCode, String bodyColorOptionCode, String stateCode,
               String assetRole, String status, String optionCode);

    /**
     * 按作用域查询 ACTIVE 资源（Model + 颜色，含颜色无关 OVERLAY 与指定颜色 OVERLAY）。
     *
     * @param modelCode           车型 code
     * @param bodyColorOptionCode 车身颜色 Option Code
     * @return ACTIVE 资源列表
     */
    List<VehicleBodyAsset> findActiveByScope(String modelCode, String bodyColorOptionCode);

    /**
     * 按作用域查询 ACTIVE OVERLAY 层（含颜色无关层），用于适用选装条件解析。
     *
     * @param modelCode           车型 code
     * @param bodyColorOptionCode 车身颜色 Option Code
     * @return ACTIVE OVERLAY 列表（sortOrder、id 升序）
     */
    List<VehicleBodyAsset> findActiveOverlays(String modelCode, String bodyColorOptionCode);

    /**
     * 精确解析查询：variantCode 为 null 时按 IS NULL 过滤。
     *
     * @param modelCode           车型 code
     * @param variantCode         版本 code，可为空
     * @param bodyColorOptionCode 车身颜色 Option Code
     * @param viewCode            视角
     * @param stateCode           车体状态
     * @param assetRole           资源形态
     * @return 首个匹配资源
     */
    Optional<VehicleBodyAsset> findFirstByDimension(String modelCode, String variantCode,
                                                    String bodyColorOptionCode, VehicleBodyViewCode viewCode,
                                                    VehicleBodyState stateCode, VehicleBodyAssetRole assetRole);

    /**
     * 判断指定车型是否存在有效资源引用。
     *
     * @param modelCode 车型 code
     * @return true 表示存在引用
     */
    boolean existsByModelCode(String modelCode);

    /**
     * 判断指定版本是否存在有效资源引用。
     *
     * @param variantCode 版本 code
     * @return true 表示存在引用
     */
    boolean existsByVariantCode(String variantCode);

    /**
     * 判断指定车身颜色 Option Code 是否存在有效资源引用。
     *
     * @param bodyColorOptionCode 车身颜色 Option Code
     * @return true 表示存在引用
     */
    boolean existsByBodyColorOptionCode(String bodyColorOptionCode);

    /**
     * 物理删除草稿资源（先写 DELETE 历史快照）。
     *
     * @param asset    资源
     * @param operator 操作人
     */
    void delete(VehicleBodyAsset asset, String operator);

    /**
     * 按资源查询历史快照，版本降序。
     *
     * @param assetId 资源主键
     * @return 历史快照
     */
    List<VehicleBodyAssetHistory> findHistoryByAssetId(Long assetId);

    /**
     * 校验历史快照是否存在。
     *
     * @param snapshotId 快照主键
     * @return true 表示存在
     */
    boolean existsHistory(Long snapshotId);

    /**
     * 判断状态是否 ACTIVE 之外仍占用维度（供维度冲突校验使用）。
     *
     * @param dimensionHash 维度摘要
     * @param excludeId     需要排除的资源主键，可为空
     * @return true 表示已被占用
     */
    boolean existsByDimensionHashExcluding(String dimensionHash, Long excludeId);

    /**
     * 判断指定资源是否处于指定状态。
     *
     * @param id     资源主键
     * @param status 目标状态
     * @return true 表示匹配
     */
    boolean existsByIdAndStatus(Long id, VehicleBodyAssetStatus status);

}
