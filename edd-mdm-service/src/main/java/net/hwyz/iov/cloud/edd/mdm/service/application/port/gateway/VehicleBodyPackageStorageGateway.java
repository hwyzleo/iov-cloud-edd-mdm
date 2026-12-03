package net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageDownloadUrl;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageUploadTicket;

/**
 * EDD-OSS 私有资源包能力端口（Product 子域，MDM-DSN-CR-042 F32 / §7）
 * <p>
 * 对应 EDD-OSS-DSN-CR-005 PrivatePackageService：调用方归属 edd-mdm、业务类型 MDM_VEHICLE_BODY_PACKAGE、
 * requestId 幂等、强制 Content-Type 与 SHA-256 元数据头、短期下载。实现必须 fail-closed。
 *
 * @author hwyz_leo
 */
public interface VehicleBodyPackageStorageGateway {

    /**
     * 申请私有资源包上传授权。
     *
     * @param requestId 幂等键（= packageId）
     * @param sizeBytes 声明字节数
     * @param sha256Hex 整包 SHA-256（64 位小写十六进制）
     * @return 上传票据
     */
    VehicleBodyPackageUploadTicket authorizeUpload(String requestId, Long sizeBytes, String sha256Hex);

    /**
     * 完成私有资源包上传核验。
     *
     * @param objectId 对象标识
     * @return 已核验对象
     */
    VehicleBodyPackageObject completeUpload(String objectId);

    /**
     * 申请短期下载地址（仅本人 UPLOADED 对象）。
     *
     * @param objectId 对象标识
     * @return 短期下载地址
     */
    VehicleBodyPackageDownloadUrl createDownloadUrl(String objectId);

}
