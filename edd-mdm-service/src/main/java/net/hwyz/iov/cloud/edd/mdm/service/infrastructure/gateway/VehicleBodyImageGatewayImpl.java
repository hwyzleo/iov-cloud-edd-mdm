package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.gateway;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyImageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOssUnavailableException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageUploadTicket;
import net.hwyz.iov.cloud.edd.oss.api.service.ImageService;
import net.hwyz.iov.cloud.edd.oss.api.vo.request.GenerateImageUploadRequest;
import net.hwyz.iov.cloud.edd.oss.api.vo.response.ImageObjectResponse;
import net.hwyz.iov.cloud.edd.oss.api.vo.response.ImageUploadResponse;
import org.springframework.stereotype.Component;

/**
 * EDD-OSS 图片能力网关实现（Product 子域，MDM-DSN-CR-042 F30 / §7）
 * <p>
 * 复用 EDD-OSS 现有 ImageService：Feign 自动携带 X-Caller-Service=edd-mdm，MDM 不持有 COS 长期密钥。
 * fail-closed：调用异常统一映射 812154，不生成伪对象或伪 URL；预签名 uploadUrl 只返回不落库、不写日志。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehicleBodyImageGatewayImpl implements VehicleBodyImageGateway {

    private final ImageService imageService;

    @Override
    public VehicleBodyImageUploadTicket generateUpload(String originalFilename, String contentType, Long sizeBytes) {
        try {
            ImageUploadResponse response = imageService.generateUpload(GenerateImageUploadRequest.builder()
                    .originalFilename(originalFilename)
                    .contentType(contentType)
                    .size(sizeBytes)
                    .build());
            if (response == null || response.getObjectId() == null || response.getObjectKey() == null
                    || response.getUploadUrl() == null) {
                throw new VehicleBodyOssUnavailableException("图片上传申请返回不完整");
            }
            return VehicleBodyImageUploadTicket.builder()
                    .objectId(response.getObjectId())
                    .objectKey(response.getObjectKey())
                    .uploadUrl(response.getUploadUrl())
                    .httpMethod(response.getHttpMethod())
                    .contentType(response.getContentType())
                    .expiresAt(response.getExpiresAt())
                    .build();
        } catch (VehicleBodyOssUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("EDD-OSS 图片上传申请失败", e);
            throw new VehicleBodyOssUnavailableException("图片上传申请失败: " + e.getMessage());
        }
    }

    @Override
    public VehicleBodyImageObject completeUpload(String objectId) {
        try {
            ImageObjectResponse response = imageService.completeUpload(objectId);
            if (response == null || response.getObjectId() == null) {
                throw new VehicleBodyOssUnavailableException("图片完成确认返回不完整: " + objectId);
            }
            return VehicleBodyImageObject.builder()
                    .objectId(response.getObjectId())
                    .objectKey(response.getObjectKey())
                    .accessUrl(response.getAccessUrl())
                    .contentType(response.getActualContentType() != null
                            ? response.getActualContentType() : response.getDeclaredContentType())
                    .sizeBytes(response.getActualSize() != null ? response.getActualSize() : response.getDeclaredSize())
                    .etag(response.getEtag())
                    .status(response.getStatus())
                    .build();
        } catch (VehicleBodyOssUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("EDD-OSS 图片完成确认失败 objectId={}", objectId, e);
            throw new VehicleBodyOssUnavailableException("图片完成确认失败: " + e.getMessage());
        }
    }

}
