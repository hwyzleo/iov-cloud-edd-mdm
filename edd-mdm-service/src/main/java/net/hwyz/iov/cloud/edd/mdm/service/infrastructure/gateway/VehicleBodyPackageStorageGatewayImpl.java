package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.gateway;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyPackageStorageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOssUnavailableException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageDownloadUrl;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyPackageProperties;
import net.hwyz.iov.cloud.edd.oss.api.service.PrivatePackageService;
import net.hwyz.iov.cloud.edd.oss.api.vo.request.GeneratePrivatePackageUploadRequest;
import net.hwyz.iov.cloud.edd.oss.api.vo.response.PrivatePackageDownloadUrlResponse;
import net.hwyz.iov.cloud.edd.oss.api.vo.response.PrivatePackageObjectResponse;
import net.hwyz.iov.cloud.edd.oss.api.vo.response.PrivatePackageUploadResponse;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * EDD-OSS 私有资源包能力网关实现（Product 子域，MDM-DSN-CR-042 F32/F33 / §7）
 * <p>
 * 对接 EDD-OSS-DSN-CR-005 PrivatePackageService：
 * - businessType 固定 {@code MDM_VEHICLE_BODY_PACKAGE}，contentType 固定 {@code application/zip}；
 * - requestId = packageId，同声明重复申请由 OSS 幂等复用同一授权；
 * - fail-closed：任何异常统一映射 812154，不伪造 objectId、UPLOADED 或下载地址；
 * - 预签名 URL 与短期下载地址均不落库、不写日志正文。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehicleBodyPackageStorageGatewayImpl implements VehicleBodyPackageStorageGateway {

    /**
     * EDD-OSS 私有资源包业务类型（EDD-OSS-DSN-CR-005 §4.3）
     */
    public static final String BUSINESS_TYPE = "MDM_VEHICLE_BODY_PACKAGE";

    /**
     * 私有资源包 MIME
     */
    public static final String CONTENT_TYPE = "application/zip";

    private final PrivatePackageService privatePackageService;
    private final VehicleBodyPackageProperties vehicleBodyPackageProperties;

    @Override
    public VehicleBodyPackageUploadTicket authorizeUpload(String requestId, Long sizeBytes, String sha256Hex) {
        if (requestId == null || requestId.isBlank()) {
            throw new VehicleBodyOssUnavailableException("私有资源包 requestId 不能为空");
        }
        if (sizeBytes == null || sha256Hex == null) {
            throw new VehicleBodyOssUnavailableException("私有资源包声明大小与摘要不能为空");
        }
        long maxSize = vehicleBodyPackageProperties.getMaxSizeBytes();
        if (sizeBytes > maxSize) {
            throw new VehicleBodyOssUnavailableException(
                    "资源包声明大小 " + sizeBytes + " 超过配置上限 " + maxSize);
        }
        try {
            PrivatePackageUploadResponse response = privatePackageService.generateUpload(
                    GeneratePrivatePackageUploadRequest.builder()
                            .businessType(BUSINESS_TYPE)
                            .requestId(requestId)
                            .contentType(CONTENT_TYPE)
                            .sizeBytes(sizeBytes)
                            .sha256Hex(sha256Hex)
                            .ttlSeconds(vehicleBodyPackageProperties.getUploadTtlSeconds())
                            .build());
            if (response == null || response.getObjectId() == null || response.getObjectKey() == null
                    || response.getUploadUrl() == null) {
                throw new VehicleBodyOssUnavailableException("私有资源包授权返回不完整");
            }
            Map<String, String> headers = response.getHeaders() == null
                    ? new LinkedHashMap<>() : new LinkedHashMap<>(response.getHeaders());
            headers.putIfAbsent("Content-Type", CONTENT_TYPE);
            headers.putIfAbsent("x-cos-meta-sha256", sha256Hex);
            return VehicleBodyPackageUploadTicket.builder()
                    .objectId(response.getObjectId())
                    .objectKey(response.getObjectKey())
                    .uploadUrl(response.getUploadUrl())
                    .httpMethod(response.getHttpMethod())
                    .headers(headers)
                    .expiresAt(response.getExpiresAt())
                    .maxSizeBytes(response.getMaxSizeBytes())
                    .build();
        } catch (VehicleBodyOssUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("EDD-OSS 私有资源包上传授权失败 requestId={}", requestId, e);
            throw new VehicleBodyOssUnavailableException("私有资源包上传授权失败: " + e.getMessage());
        }
    }

    @Override
    public VehicleBodyPackageObject completeUpload(String objectId) {
        try {
            PrivatePackageObjectResponse response = privatePackageService.completeUpload(objectId);
            if (response == null || response.getObjectId() == null) {
                throw new VehicleBodyOssUnavailableException("私有资源包完成核验返回不完整: " + objectId);
            }
            return VehicleBodyPackageObject.builder()
                    .objectId(response.getObjectId())
                    .objectKey(response.getObjectKey())
                    .sizeBytes(response.getActualSizeBytes() != null
                            ? response.getActualSizeBytes() : response.getSizeBytes())
                    .sha256Hex(response.getActualSha256Hex() != null
                            ? response.getActualSha256Hex() : response.getSha256Hex())
                    .etag(response.getEtag())
                    .contentType(response.getContentType())
                    .status(response.getStatus())
                    .failureReason(response.getFailureReason())
                    .build();
        } catch (VehicleBodyOssUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("EDD-OSS 私有资源包完成核验失败 objectId={}", objectId, e);
            throw new VehicleBodyOssUnavailableException("私有资源包完成核验失败: " + e.getMessage());
        }
    }

    @Override
    public VehicleBodyPackageDownloadUrl createDownloadUrl(String objectId) {
        try {
            PrivatePackageDownloadUrlResponse response = privatePackageService.generateDownloadUrl(objectId);
            if (response == null || response.getDownloadUrl() == null) {
                throw new VehicleBodyOssUnavailableException("私有资源包下载地址签发失败: " + objectId);
            }
            return VehicleBodyPackageDownloadUrl.builder()
                    .downloadUrl(response.getDownloadUrl())
                    .expiresAt(response.getExpiresAt())
                    .build();
        } catch (VehicleBodyOssUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("EDD-OSS 私有资源包下载地址签发失败 objectId={}", objectId, e);
            throw new VehicleBodyOssUnavailableException("私有资源包下载地址签发失败: " + e.getMessage());
        }
    }

}
