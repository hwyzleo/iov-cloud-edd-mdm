package net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackagePublishConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyPackageItem;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 车型车体图离线资源包聚合根（Product 子域，MDM-DSN-CR-042 §3.5）
 * <p>
 * 以 Model + Body Color Option Code 为作用域；PackageItem 在发布事务中冻结，生成后不可变。
 * GENERATING 不修改既有 READY；READY / FAILED 为终态，失败后通过新发布请求重试。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackage {

    private Long id;
    private String packageId;
    private String scopeHash;
    private String activeScopeHash;
    private String requestId;
    private String modelCode;
    private String bodyColorOptionCode;
    private Long packageVersion;
    private String snapshotHash;
    private VehicleBodyPackageStatus status;
    private String failureReason;
    private String ossObjectId;
    private String ossObjectKey;
    private Long sizeBytes;
    private String sha256;
    private String manifestSha256;
    private Date publishedAt;

    private String createBy;
    private Date createTime;
    private String modifyBy;
    private Date modifyTime;
    private Integer rowVersion;
    private Boolean rowValid;

    @Builder.Default
    private List<VehicleBodyPackageItem> items = new ArrayList<>();

    /**
     * 创建生成中的资源包（同一事务内由序列发号得到 packageVersion）。
     *
     * @param packageId            外部标识
     * @param scopeHash            作用域摘要
     * @param requestId            发布幂等键
     * @param modelCode            车型 code
     * @param bodyColorOptionCode  车身颜色 Option Code
     * @param packageVersion       作用域内递增版本
     * @param snapshotHash         冻结资源清单摘要
     * @param operator             操作人
     * @return 生成中的资源包
     */
    public static VehicleBodyPackage createGenerating(String packageId, String scopeHash, String requestId,
                                                      String modelCode, String bodyColorOptionCode,
                                                      Long packageVersion, String snapshotHash, String operator) {
        Date now = new Date();
        return VehicleBodyPackage.builder()
                .packageId(packageId)
                .scopeHash(scopeHash)
                .activeScopeHash(scopeHash)
                .requestId(requestId)
                .modelCode(modelCode)
                .bodyColorOptionCode(bodyColorOptionCode)
                .packageVersion(packageVersion)
                .snapshotHash(snapshotHash)
                .status(VehicleBodyPackageStatus.GENERATING)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .rowVersion(0)
                .rowValid(true)
                .items(new ArrayList<>())
                .build();
    }

    /**
     * 置为 READY：写入 OSS 对象、整包与 manifest 摘要，并释放活动作用域。
     *
     * @param object       已核验的私有资源包对象
     * @param sizeBytes    整包字节数
     * @param sha256       整包 SHA-256
     * @param manifestSha256 manifest.json SHA-256
     * @param fileSha256   逐文件摘要（assetId -> sha256），生成后回填
     * @param operator     操作人
     */
    public void markReady(VehicleBodyPackageObject object, Long sizeBytes, String sha256, String manifestSha256,
                          java.util.Map<Long, String> fileSha256, String operator) {
        requireGenerating("置为 READY");
        if (object == null || !object.isUploaded() || object.getObjectId() == null || object.getObjectKey() == null) {
            throw new VehicleBodyPackagePublishConflictException("私有资源包对象未完成核验，不能置 READY");
        }
        this.ossObjectId = object.getObjectId();
        this.ossObjectKey = object.getObjectKey();
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.manifestSha256 = manifestSha256;
        this.status = VehicleBodyPackageStatus.READY;
        this.failureReason = null;
        this.activeScopeHash = null;
        this.publishedAt = new Date();
        if (fileSha256 != null) {
            this.items.forEach(item -> item.setFileSha256(fileSha256.get(item.getAssetId())));
        }
        touch(operator);
    }

    /**
     * 置为 FAILED：保留稳定失败原因，不覆盖既有 READY，并释放活动作用域。
     *
     * @param failureReason 稳定失败原因
     * @param operator      操作人
     */
    public void markFailed(String failureReason, String operator) {
        requireGenerating("置为 FAILED");
        this.status = VehicleBodyPackageStatus.FAILED;
        this.failureReason = failureReason == null || failureReason.isBlank() ? "BUILD_FAILED" : failureReason;
        this.activeScopeHash = null;
        touch(operator);
    }

    /**
     * 是否生成中。
     *
     * @return true 表示 GENERATING
     */
    public boolean isGenerating() {
        return this.status == VehicleBodyPackageStatus.GENERATING;
    }

    /**
     * 是否已就绪。
     *
     * @return true 表示 READY
     */
    public boolean isReady() {
        return this.status == VehicleBodyPackageStatus.READY;
    }

    /**
     * 追加快照项。
     *
     * @param item 快照项
     */
    public void addItem(VehicleBodyPackageItem item) {
        this.items.add(item);
    }

    private void requireGenerating(String action) {
        if (this.status != VehicleBodyPackageStatus.GENERATING) {
            throw new VehicleBodyPackagePublishConflictException(
                    "资源包[" + packageId + "]状态为 " + (status == null ? "UNKNOWN" : status.name())
                            + "，不允许" + action);
        }
    }

    private void touch(String operator) {
        this.modifyBy = operator;
        this.modifyTime = new Date();
    }

}
