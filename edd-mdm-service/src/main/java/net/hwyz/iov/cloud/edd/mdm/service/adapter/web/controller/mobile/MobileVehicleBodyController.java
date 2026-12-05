package net.hwyz.iov.cloud.edd.mdm.service.adapter.web.controller.mobile;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.api.vo.request.MobileVehicleBodyResolveRequest;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.MobileVehicleBodyResolveResponse;
import net.hwyz.iov.cloud.edd.mdm.service.adapter.web.assembler.MobileVehicleBodyAssembler;
import net.hwyz.iov.cloud.edd.mdm.service.application.service.MobileVehicleBodyQueryAppService;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 车型 2D 车体图移动端只读接口（Product 子域，MDM-DSN-CR-044 §1、§2 / US-142）
 * <p>
 * 遵循平台 /api/mobile/** 约定：统一 ApiResponse 包装，鉴权与限流由 EDD-SGW 统一处理，
 * 方法级不声明 {@code @RequiresPermissions}。只读：不写包、不写资源、不写历史、不写 Outbox。
 * 不接收 VIN；无 READY 返回 812155，颜色未解析返回 812151，OSS 故障返回 812154。
 *
 * @author hwyz_leo
 */
@RestController
@RequestMapping("/api/mobile/vehicleBody/v1")
@RequiredArgsConstructor
public class MobileVehicleBodyController {

    private final MobileVehicleBodyQueryAppService mobileVehicleBodyQueryAppService;

    /**
     * 按 Configuration 或显式维度解析当前 READY 包，返回渲染清单与整包离线下载信息。
     *
     * @param request 解析请求
     * @return 移动端渲染结果
     */
    @PostMapping("/resolve")
    public ApiResponse<MobileVehicleBodyResolveResponse> resolve(@RequestBody MobileVehicleBodyResolveRequest request) {
        return ApiResponse.ok(MobileVehicleBodyAssembler.toResponse(
                mobileVehicleBodyQueryAppService.resolve(request.getConfigurationCode(), request.getModelCode(),
                        request.getVariantCode(), request.getBodyColorOptionCode(), request.getOptionCodes())));
    }

    /**
     * 按 packageId 读取 READY 包并重新签发整包与逐图地址。
     *
     * @param packageId 资源包外部标识
     * @return 移动端渲染结果
     */
    @GetMapping("/packages/{packageId}")
    public ApiResponse<MobileVehicleBodyResolveResponse> getPackage(@PathVariable("packageId") String packageId) {
        return ApiResponse.ok(MobileVehicleBodyAssembler.toResponse(
                mobileVehicleBodyQueryAppService.getReadyPackage(packageId)));
    }

}
