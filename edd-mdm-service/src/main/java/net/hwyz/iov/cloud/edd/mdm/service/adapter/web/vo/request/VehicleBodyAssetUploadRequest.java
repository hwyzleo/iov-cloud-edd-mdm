package net.hwyz.iov.cloud.edd.mdm.service.adapter.web.vo.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MPT 车型车体图资源创建上传任务请求（MDM-DSN-CR-042 §6.1）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetUploadRequest {

    private String modelCode;
    private String variantCode;
    private String bodyColorOptionCode;
    private String viewCode;
    private String stateCode;
    private String assetRole;
    private Integer sortOrder;
    /**
     * 适用外饰选装 Option Code 集合（仅 OVERLAY，MDM-DSN-CR-043 §11.6）
     */
    private java.util.List<String> appliesToOptionCodes;
    private String originalFilename;
    private String contentType;
    private Long sizeBytes;
    private Integer width;
    private Integer height;
    private String description;

}
