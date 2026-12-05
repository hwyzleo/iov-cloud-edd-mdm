package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 车体图移动端逐图渲染项（MDM-DSN-CR-044 §2.1 / US-142）
 * <p>
 * 全部字段取自发布事务冻结的资源包快照项，保证与离线包内图片一一对应（同 sha256、同访问地址来源）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MobileVehicleBodyAssetDto {

    /**
     * 资源主键
     */
    private Long assetId;
    /**
     * 资源版本
     */
    private Integer assetVersion;
    /**
     * 版本 code，可为空
     */
    private String variantCode;
    /**
     * 视角
     */
    private String viewCode;
    /**
     * 车体状态
     */
    private String stateCode;
    /**
     * 资源形态
     */
    private String assetRole;
    /**
     * 叠加顺序
     */
    private Integer sortOrder;
    /**
     * 适用选装条件，无条件下为空数组
     */
    private List<String> appliesTo;
    /**
     * 图片宽度
     */
    private Integer width;
    /**
     * 图片高度
     */
    private Integer height;
    /**
     * 图片字节数
     */
    private Long sizeBytes;
    /**
     * 图片 SHA-256（打包时实际计算）
     */
    private String sha256;
    /**
     * 逐图访问地址（发布时冻结的图片公有读地址）
     */
    private String imageUrl;

}
