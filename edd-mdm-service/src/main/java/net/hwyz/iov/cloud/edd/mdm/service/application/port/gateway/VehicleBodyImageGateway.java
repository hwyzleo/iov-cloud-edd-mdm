package net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageUploadTicket;

/**
 * EDD-OSS 图片能力端口（Product 子域，MDM-DSN-CR-042 F30 / §7）
 * <p>
 * 复用 EDD-OSS 现有 ImageService：MDM 只做薄封装，不持有 COS 长期密钥。
 * 实现必须 fail-closed：调用失败不得返回伪造的票据、objectId 或 UPLOADED。
 *
 * @author hwyz_leo
 */
public interface VehicleBodyImageGateway {

    /**
     * 申请图片上传票据。
     *
     * @param originalFilename 原始文件名（仅元数据）
     * @param contentType      声明 MIME
     * @param sizeBytes        声明字节数
     * @return 上传票据
     */
    VehicleBodyImageUploadTicket generateUpload(String originalFilename, String contentType, Long sizeBytes);

    /**
     * 完成图片上传确认（EDD-OSS HEAD 核验）。
     *
     * @param objectId 对象标识
     * @return 已核验对象
     */
    VehicleBodyImageObject completeUpload(String objectId);

}
