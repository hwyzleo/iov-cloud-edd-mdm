package net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetFileInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetStateInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyDimensions;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyUploadStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;

import java.util.Date;

/**
 * 车型 2D 车体图资源聚合根（Product 子域，MDM-DSN-CR-042 §3.1）
 * <p>
 * 只保存车型/版本/颜色/视角/状态/形态/排序等业务元数据与 EDD-OSS 对象引用；
 * 图片二进制在 EDD-OSS。预签名 URL 永不进入聚合与历史快照。
 * <p>
 * 生命周期：DRAFT → ACTIVE → INACTIVE；只有 DRAFT 允许物理删除。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAsset {

    /**
     * 支持的图片 MIME（与 EDD-OSS 图片能力一致）
     */
    private static final java.util.Set<String> SUPPORTED_CONTENT_TYPES =
            java.util.Set.of("image/jpeg", "image/png", "image/webp");

    /**
     * EDD-OSS 单图上限：10 MiB
     */
    private static final long MAX_IMAGE_SIZE_BYTES = 10L * 1024 * 1024;

    private Long id;
    private String dimensionHash;
    private String modelCode;
    private String variantCode;
    private String bodyColorOptionCode;
    private VehicleBodyViewCode viewCode;
    private VehicleBodyState stateCode;
    private VehicleBodyAssetRole assetRole;
    private Integer sortOrder;
    /**
     * 适用选装条件规范化 JSON 数组（升序去重），null 表示无条件（MDM-DSN-CR-043 §11.2）
     */
    private String appliesToOptionCodes;
    /**
     * 适用选装条件摘要，参与 dimensionHash 计算
     */
    private String appliesToHash;
    /**
     * 适用选装条件码数量
     */
    private Integer appliesToCount;

    private String currentObjectId;
    private String currentObjectKey;
    private String currentAccessUrl;
    private String currentContentType;
    private Long currentSizeBytes;
    private String currentEtag;

    private String pendingObjectId;
    private String pendingObjectKey;
    private String pendingOriginalFilename;
    private String pendingContentType;
    private Long pendingDeclaredSizeBytes;
    private Date pendingExpiresAt;
    private VehicleBodyUploadStatus uploadStatus;

    private Integer width;
    private Integer height;
    private String description;

    private String sourceSystem;
    private String sourceId;
    private String sourceVersion;
    private String ingestionChannel;
    private Date ingestionTime;
    private String sourcePayloadHash;

    private Integer version;
    private Date effectiveFrom;
    private Date effectiveTo;
    private VehicleBodyAssetStatus status;

    private String createBy;
    private Date createTime;
    private String modifyBy;
    private Date modifyTime;
    private Integer rowVersion;
    private Boolean rowValid;

    /**
     * 创建草稿资源并登记待上传声明；创建时不含任何 current 对象。
     *
     * @param dimensions          维度七元组（含 OVERLAY 适用选装条件）
     * @param originalFilename    原始文件名，仅元数据
     * @param contentType         声明 MIME
     * @param declaredSizeBytes   声明字节数
     * @param width               可选声明宽度
     * @param height              可选声明高度
     * @param description         资源说明
     * @param operator            操作人
     * @return 新创建的草稿资源
     */
    public static VehicleBodyAsset createDraft(VehicleBodyDimensions dimensions, String originalFilename,
                                               String contentType, Long declaredSizeBytes, Integer width,
                                               Integer height, String description, String operator) {
        validateImageDeclaration(contentType, declaredSizeBytes);
        Date now = new Date();
        return VehicleBodyAsset.builder()
                .dimensionHash(dimensions.hash())
                .modelCode(dimensions.getModelCode())
                .variantCode(dimensions.getVariantCode())
                .bodyColorOptionCode(dimensions.getBodyColorOptionCode())
                .viewCode(dimensions.getViewCode())
                .stateCode(dimensions.getStateCode())
                .assetRole(dimensions.getAssetRole())
                .sortOrder(dimensions.getSortOrder())
                .appliesToOptionCodes(dimensions.getAppliesToOptionCodesJson())
                .appliesToHash(dimensions.getAppliesToHash())
                .appliesToCount(dimensions.getAppliesToCount())
                .pendingOriginalFilename(originalFilename)
                .pendingContentType(contentType)
                .pendingDeclaredSizeBytes(declaredSizeBytes)
                .uploadStatus(VehicleBodyUploadStatus.PENDING)
                .width(width)
                .height(height)
                .description(description)
                .sourceSystem("LOCAL")
                .ingestionChannel("LOCAL")
                .ingestionTime(now)
                .version(1)
                .status(VehicleBodyAssetStatus.DRAFT)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .rowVersion(0)
                .rowValid(true)
                .build();
    }

    /**
     * 绑定 EDD-OSS 返回的上传票据（不保存 uploadUrl）。
     *
     * @param ticket           上传票据
     * @param operator         操作人
     */
    public void attachPendingUpload(VehicleBodyImageUploadTicket ticket, String operator) {
        if (ticket == null || ticket.getObjectId() == null || ticket.getObjectKey() == null) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "绑定空上传票据");
        }
        this.pendingObjectId = ticket.getObjectId();
        this.pendingObjectKey = ticket.getObjectKey();
        this.pendingExpiresAt = ticket.getExpiresAt() == null ? null : new Date(ticket.getExpiresAt());
        this.uploadStatus = VehicleBodyUploadStatus.PENDING;
        touch(operator);
    }

    /**
     * 初次上传完成确认：仅 EDD-OSS 返回 UPLOADED 时才写入 current 并清空 pending。
     *
     * @param object   已核验图片对象
     * @param operator 操作人
     */
    public void completeUpload(VehicleBodyImageObject object, String operator) {
        requireVerified(object);
        if (this.currentObjectId != null && !this.currentObjectId.equals(object.getObjectId())) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "已有当前对象，请使用替换流程");
        }
        applyVerifiedObject(object, operator);
    }

    /**
     * 开始替换：保留旧 current 直至替换完成，仅登记新的待上传声明。
     *
     * @param dimensions        若维度需要调整则传入新维度，可为空
     * @param originalFilename  原始文件名
     * @param contentType       声明 MIME
     * @param declaredSizeBytes 声明字节数
     * @param operator          操作人
     */
    public void beginReplacement(VehicleBodyDimensions dimensions, String originalFilename, String contentType,
                                 Long declaredSizeBytes, String operator) {
        validateImageDeclaration(contentType, declaredSizeBytes);
        if (this.status == VehicleBodyAssetStatus.ACTIVE && this.currentObjectId == null) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "缺少当前对象，无法替换");
        }
        if (dimensions != null) {
            assertDimensionImmutable(dimensions);
        }
        this.pendingObjectId = null;
        this.pendingObjectKey = null;
        this.pendingOriginalFilename = originalFilename;
        this.pendingContentType = contentType;
        this.pendingDeclaredSizeBytes = declaredSizeBytes;
        this.pendingExpiresAt = null;
        this.uploadStatus = VehicleBodyUploadStatus.PENDING;
        touch(operator);
    }

    /**
     * 替换完成确认：一次性切换到新对象并清空 pending，旧对象不被物理删除。
     *
     * @param object   已核验图片对象
     * @param operator 操作人
     */
    public void completeReplacement(VehicleBodyImageObject object, String operator) {
        requireVerified(object);
        applyVerifiedObject(object, operator);
    }

    /**
     * 修改维度或展示元数据（不触碰 OSS 对象）。
     *
     * @param dimensions  新维度，可为空表示仅改展示元数据
     * @param width       可选声明宽度
     * @param height      可选声明高度
     * @param description 资源说明
     * @param operator    操作人
     */
    public void modifyMetadata(VehicleBodyDimensions dimensions, Integer width, Integer height, String description,
                               String operator) {
        if (dimensions != null) {
            this.modelCode = dimensions.getModelCode();
            this.variantCode = dimensions.getVariantCode();
            this.bodyColorOptionCode = dimensions.getBodyColorOptionCode();
            this.viewCode = dimensions.getViewCode();
            this.stateCode = dimensions.getStateCode();
            this.assetRole = dimensions.getAssetRole();
            this.sortOrder = dimensions.getSortOrder();
            this.appliesToOptionCodes = dimensions.getAppliesToOptionCodesJson();
            this.appliesToHash = dimensions.getAppliesToHash();
            this.appliesToCount = dimensions.getAppliesToCount();
            this.dimensionHash = dimensions.hash();
        }
        this.width = width;
        this.height = height;
        this.description = description;
        touch(operator);
    }

    /**
     * 激活资源：必须有完整且已核验的 current 对象。
     *
     * @param operator 操作人
     */
    public void activate(String operator) {
        if (this.status == VehicleBodyAssetStatus.ACTIVE) {
            return;
        }
        if (!hasCompleteCurrentObject()) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "缺少已确认的当前对象，不允许激活");
        }
        this.status = VehicleBodyAssetStatus.ACTIVE;
        this.effectiveFrom = new Date();
        this.effectiveTo = null;
        this.version = nextVersion();
        touch(operator);
    }

    /**
     * 停用资源；已发布资源包不被修改。
     *
     * @param operator 操作人
     */
    public void deactivate(String operator) {
        if (this.status == VehicleBodyAssetStatus.INACTIVE) {
            return;
        }
        if (this.status != VehicleBodyAssetStatus.ACTIVE) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "仅 ACTIVE 资源允许停用");
        }
        this.status = VehicleBodyAssetStatus.INACTIVE;
        this.effectiveTo = new Date();
        this.version = nextVersion();
        touch(operator);
    }

    /**
     * 标记上传失败；不否定仍存在的旧 current 对象。
     *
     * @param operator 操作人
     */
    public void markUploadFailed(String operator) {
        this.uploadStatus = VehicleBodyUploadStatus.FAILED;
        touch(operator);
    }

    /**
     * 删除草稿资源（仅 DRAFT 允许物理删除）。
     */
    public void deleteDraft() {
        if (this.status != VehicleBodyAssetStatus.DRAFT) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "仅 DRAFT 资源允许删除");
        }
    }

    /**
     * 是否具备完整可用的当前对象。
     *
     * @return true 表示 current 对象字段完整
     */
    public boolean hasCompleteCurrentObject() {
        return this.currentObjectId != null && this.currentObjectKey != null
                && this.currentContentType != null && this.currentSizeBytes != null;
    }

    /**
     * 是否可预览：只有已确认对象才允许预览。
     *
     * @return true 表示可预览
     */
    public boolean isPreviewable() {
        return hasCompleteCurrentObject();
    }

    /**
     * 判断是否为草稿。
     *
     * @return true 表示 DRAFT
     */
    public boolean isDraft() {
        return this.status == VehicleBodyAssetStatus.DRAFT;
    }

    /**
     * 判断是否为激活状态。
     *
     * @return true 表示 ACTIVE
     */
    public boolean isActive() {
        return this.status == VehicleBodyAssetStatus.ACTIVE;
    }

    /**
     * 当前维度值对象。
     *
     * @return 维度
     */
    public VehicleBodyDimensions dimensions() {
        return VehicleBodyDimensions.of(modelCode, variantCode, bodyColorOptionCode, viewCode, stateCode, assetRole,
                sortOrder, overlayCondition());
    }

    /**
     * 当前适用选装条件（由库内规范化 JSON 还原），无条件返回 null。
     *
     * @return 条件值对象
     */
    public VehicleBodyOverlayCondition overlayCondition() {
        return VehicleBodyOverlayCondition.restore(appliesToOptionCodes);
    }

    /**
     * 状态名称，供异常与日志使用。
     *
     * @return 状态名
     */
    public String stateName() {
        return status == null ? "UNKNOWN" : status.name();
    }

    private void applyVerifiedObject(VehicleBodyImageObject object, String operator) {
        this.currentObjectId = object.getObjectId();
        this.currentObjectKey = object.getObjectKey();
        this.currentAccessUrl = object.getAccessUrl();
        this.currentContentType = object.getContentType();
        this.currentSizeBytes = object.getSizeBytes();
        this.currentEtag = object.getEtag();
        this.pendingObjectId = null;
        this.pendingObjectKey = null;
        this.pendingOriginalFilename = null;
        this.pendingContentType = null;
        this.pendingDeclaredSizeBytes = null;
        this.pendingExpiresAt = null;
        this.uploadStatus = VehicleBodyUploadStatus.UPLOADED;
        this.version = nextVersion();
        touch(operator);
    }

    private void assertDimensionImmutable(VehicleBodyDimensions dimensions) {
        if (!this.dimensionHash.equals(dimensions.hash())) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "替换不得变更资源维度，请使用元数据修改");
        }
    }

    private void requireVerified(VehicleBodyImageObject object) {
        if (object == null || object.getObjectId() == null) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "缺少 EDD-OSS 对象信息");
        }
        if (!object.isUploaded()) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "EDD-OSS 对象未完成核验");
        }
        if (object.getObjectKey() == null || object.getContentType() == null || object.getSizeBytes() == null) {
            throw new VehicleBodyAssetStateInvalidException(stateName(), "EDD-OSS 对象元数据不完整");
        }
    }

    private static void validateImageDeclaration(String contentType, Long declaredSizeBytes) {
        if (contentType == null || !SUPPORTED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new VehicleBodyAssetFileInvalidException("仅支持 JPEG/PNG/WebP，实际声明: " + contentType);
        }
        if (declaredSizeBytes == null || declaredSizeBytes <= 0 || declaredSizeBytes > MAX_IMAGE_SIZE_BYTES) {
            throw new VehicleBodyAssetFileInvalidException("图片声明大小必须在 1~10485760 字节之间: "
                    + declaredSizeBytes);
        }
    }

    private int nextVersion() {
        return this.version == null ? 2 : this.version + 1;
    }

    private void touch(String operator) {
        this.modifyBy = operator;
        this.modifyTime = new Date();
    }

}
