package net.hwyz.iov.cloud.edd.mdm.api.service;

import net.hwyz.iov.cloud.edd.mdm.api.fallback.VehicleBodyPackageServiceFallbackFactory;
import net.hwyz.iov.cloud.edd.mdm.api.vo.request.VehicleBodyPackageResolveRequest;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.VehicleBodyPackageResolveResponse;
import net.hwyz.iov.cloud.framework.common.constant.ServiceNameConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 车型车体图资源包服务接口（MDM-DSN-CR-042 §6.2）
 * <p>
 * 供移动后端/Service-Caller 主动查询当前 READY 包并取得短期下载地址；
 * 不推送 Kafka 事件，调用方以 packageId + packageVersion + sha256 发现变化。
 *
 * @author hwyz_leo
 */
@FeignClient(contextId = "vehicleBodyPackageService", value = ServiceNameConstants.EDD_MDM,
        path = "/api/service/vehicleBody/v1", fallbackFactory = VehicleBodyPackageServiceFallbackFactory.class)
public interface VehicleBodyPackageService {

    /**
     * 按 Configuration 或显式维度解析当前 READY 包并签发短期下载地址。
     *
     * @param request 解析请求
     * @return 包信息与下载地址
     */
    @PostMapping("/packages/resolve")
    VehicleBodyPackageResolveResponse resolve(@RequestBody VehicleBodyPackageResolveRequest request);

    /**
     * 按 packageId 读取 READY 包并重新签发短期下载地址。
     *
     * @param packageId 资源包外部标识
     * @return 包信息与下载地址
     */
    @GetMapping("/packages/{packageId}")
    VehicleBodyPackageResolveResponse getPackage(@PathVariable("packageId") String packageId);

}
