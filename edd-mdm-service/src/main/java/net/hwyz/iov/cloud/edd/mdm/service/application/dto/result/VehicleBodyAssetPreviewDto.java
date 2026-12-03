package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源预览结果（MDM-DSN-CR-042 §6.1）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetPreviewDto {

    /**
     * 资源主键
     */
    private Long id;
    /**
     * 是否可预览：无已确认对象时为 false
     */
    private boolean previewable;
    /**
     * 当前对象标识
     */
    private String currentObjectId;
    /**
     * 当前图片访问地址
     */
    private String accessUrl;
    /**
     * 当前图片 MIME
     */
    private String contentType;
    /**
     * 当前图片字节数
     */
    private Long sizeBytes;
    /**
     * 当前对象 ETag
     */
    private String etag;
    /**
     * 声明宽度
     */
    private Integer width;
    /**
     * 声明高度
     */
    private Integer height;
    /**
     * 生命周期状态
     */
    private String status;

}
