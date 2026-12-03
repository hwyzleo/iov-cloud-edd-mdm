package net.hwyz.iov.cloud.edd.mdm.service.adapter.web.controller.mpt;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.service.adapter.web.vo.request.VehicleBodyPackagePublishRequest;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyPackagePublishCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.query.VehicleBodyPackageQuery;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.service.VehicleBodyPackageAppService;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 车型 2D 车体图离线资源包后台管理接口（MDM-DSN-CR-042 §6.1）
 * <p>
 * 权限点：mdm:product:vehicleBody:package:publish / list / query。
 * publish 为显式发布，受理后返回 202 语义的 GENERATING 任务；ZIP 生成与上传由 Worker 异步完成。
 *
 * @author hwyz_leo
 */
@RestController
@RequestMapping("/api/mpt/vehicleBody/v1")
@RequiredArgsConstructor
public class MptVehicleBodyPackageController {

    private final VehicleBodyPackageAppService vehicleBodyPackageAppService;

    /**
     * 显式发布资源包。
     *
     * @param request 请求
     * @return 资源包任务
     */
    @PostMapping("/packages/publish")
    @RequiresPermissions("mdm:product:vehicleBody:package:publish")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<VehicleBodyPackageDto> publish(@RequestBody VehicleBodyPackagePublishRequest request) {
        return ApiResponse.ok(vehicleBodyPackageAppService.publish(VehicleBodyPackagePublishCmd.builder()
                .modelCode(request.getModelCode())
                .bodyColorOptionCode(request.getBodyColorOptionCode())
                .requestId(request.getRequestId())
                .build()));
    }

    /**
     * 资源包列表（按 Model/Color/Status 分页）。
     *
     * @param page                页码
     * @param size                每页条数
     * @param modelCode           车型 code
     * @param bodyColorOptionCode 车身颜色
     * @param status              状态
     * @return 分页结果
     */
    @GetMapping("/packages/list")
    @RequiresPermissions("mdm:product:vehicleBody:package:list")
    public ApiResponse<Map<String, Object>> list(@RequestParam(defaultValue = "1") Integer page,
                                                 @RequestParam(defaultValue = "10") Integer size,
                                                 @RequestParam(required = false) String modelCode,
                                                 @RequestParam(required = false) String bodyColorOptionCode,
                                                 @RequestParam(required = false) String status) {
        VehicleBodyPackageQuery query = VehicleBodyPackageQuery.builder()
                .page(page).size(size).modelCode(modelCode)
                .bodyColorOptionCode(bodyColorOptionCode).status(status)
                .build();
        List<VehicleBodyPackageDto> rows = vehicleBodyPackageAppService.listPackages(query);
        long total = vehicleBodyPackageAppService.countPackages(query);
        Map<String, Object> pageResult = new LinkedHashMap<>();
        pageResult.put("total", total);
        pageResult.put("rows", rows);
        return ApiResponse.ok(pageResult);
    }

    /**
     * 资源包详情（含快照项、摘要与失败原因）。
     *
     * @param packageId 资源包外部标识
     * @return 资源包
     */
    @GetMapping("/packages/{packageId}")
    @RequiresPermissions("mdm:product:vehicleBody:package:query")
    public ApiResponse<VehicleBodyPackageDto> getByPackageId(@PathVariable String packageId) {
        return ApiResponse.ok(vehicleBodyPackageAppService.getPackage(packageId));
    }

}
