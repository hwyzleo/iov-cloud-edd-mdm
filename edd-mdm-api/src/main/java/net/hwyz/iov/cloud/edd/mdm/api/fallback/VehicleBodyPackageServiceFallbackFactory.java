package net.hwyz.iov.cloud.edd.mdm.api.fallback;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.api.service.VehicleBodyPackageService;
import net.hwyz.iov.cloud.edd.mdm.api.vo.request.VehicleBodyPackageResolveRequest;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.VehicleBodyPackageResolveResponse;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 车型车体图资源包服务降级工厂（MDM-DSN-CR-042 §6.2）
 * <p>
 * 必须 fail-closed：不得返回伪造的 packageId、版本、摘要或下载地址。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class VehicleBodyPackageServiceFallbackFactory implements FallbackFactory<VehicleBodyPackageService> {

    @Override
    public VehicleBodyPackageService create(Throwable cause) {
        log.error("车型车体图资源包服务调用失败，进入降级", cause);
        return new VehicleBodyPackageService() {
            @Override
            public VehicleBodyPackageResolveResponse resolve(VehicleBodyPackageResolveRequest request) {
                throw new IllegalStateException("车型车体图资源包服务不可用，无法解析资源包", cause);
            }

            @Override
            public VehicleBodyPackageResolveResponse getPackage(String packageId) {
                throw new IllegalStateException("车型车体图资源包服务不可用，无法读取资源包[" + packageId + "]", cause);
            }
        };
    }

}
