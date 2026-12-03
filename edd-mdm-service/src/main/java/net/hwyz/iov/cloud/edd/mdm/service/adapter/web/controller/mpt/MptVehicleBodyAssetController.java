package net.hwyz.iov.cloud.edd.mdm.service.adapter.web.controller.mpt;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.service.adapter.web.vo.request.VehicleBodyAssetReplaceRequest;
import net.hwyz.iov.cloud.edd.mdm.service.adapter.web.vo.request.VehicleBodyAssetUpdateRequest;
import net.hwyz.iov.cloud.edd.mdm.service.adapter.web.vo.request.VehicleBodyAssetUploadRequest;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetReplaceCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetUpdateCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyAssetUploadCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.query.VehicleBodyAssetQuery;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetHistoryDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetPreviewDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetUploadResultDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyOverlayScopeDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.service.VehicleBodyAssetAppService;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 车型 2D 车体图资源后台管理接口（MDM-DSN-CR-042 §6.1）
 * <p>
 * 权限点：mdm:product:vehicleBody:asset:add / edit / remove / query / list。
 * 列表使用数据库物理分页，固定 id 倒序，禁止全量查询。
 *
 * @author hwyz_leo
 */
@RestController
@RequestMapping("/api/mpt/vehicleBody/v1")
@RequiredArgsConstructor
public class MptVehicleBodyAssetController {

    private final VehicleBodyAssetAppService vehicleBodyAssetAppService;

    /**
     * 创建资源及 EDD-OSS 上传任务。
     *
     * @param request 请求
     * @return 资源与上传票据
     */
    @PostMapping("/assets/uploads")
    @RequiresPermissions("mdm:product:vehicleBody:asset:add")
    public ApiResponse<VehicleBodyAssetUploadResultDto> createUpload(
            @RequestBody VehicleBodyAssetUploadRequest request) {
        return ApiResponse.ok(vehicleBodyAssetAppService.createUpload(toCmd(request)));
    }

    /**
     * 完成初次上传确认。
     *
     * @param id 资源主键
     * @return 资源
     */
    @PostMapping("/assets/{id}/complete")
    @RequiresPermissions("mdm:product:vehicleBody:asset:add")
    public ApiResponse<VehicleBodyAssetDto> complete(@PathVariable Long id) {
        return ApiResponse.ok(vehicleBodyAssetAppService.completeUpload(id, null));
    }

    /**
     * 创建替换上传任务。
     *
     * @param id      资源主键
     * @param request 请求
     * @return 资源与上传票据
     */
    @PostMapping("/assets/{id}/replacements")
    @RequiresPermissions("mdm:product:vehicleBody:asset:edit")
    public ApiResponse<VehicleBodyAssetUploadResultDto> beginReplacement(
            @PathVariable Long id, @RequestBody VehicleBodyAssetReplaceRequest request) {
        return ApiResponse.ok(vehicleBodyAssetAppService.beginReplacement(id, VehicleBodyAssetReplaceCmd.builder()
                .originalFilename(request.getOriginalFilename())
                .contentType(request.getContentType())
                .sizeBytes(request.getSizeBytes())
                .build()));
    }

    /**
     * 完成替换并切换 current。
     *
     * @param id 资源主键
     * @return 资源
     */
    @PostMapping("/assets/{id}/replacements/complete")
    @RequiresPermissions("mdm:product:vehicleBody:asset:edit")
    public ApiResponse<VehicleBodyAssetDto> completeReplacement(@PathVariable Long id) {
        return ApiResponse.ok(vehicleBodyAssetAppService.completeReplacement(id, null));
    }

    /**
     * 修改维度或展示元数据（不写 OSS）。
     *
     * @param id      资源主键
     * @param request 请求
     * @return 资源
     */
    @PutMapping("/assets/{id}")
    @RequiresPermissions("mdm:product:vehicleBody:asset:edit")
    public ApiResponse<VehicleBodyAssetDto> update(@PathVariable Long id,
                                                   @RequestBody VehicleBodyAssetUpdateRequest request) {
        return ApiResponse.ok(vehicleBodyAssetAppService.updateMetadata(id, VehicleBodyAssetUpdateCmd.builder()
                .modelCode(request.getModelCode())
                .variantCode(request.getVariantCode())
                .bodyColorOptionCode(request.getBodyColorOptionCode())
                .viewCode(request.getViewCode())
                .stateCode(request.getStateCode())
                .assetRole(request.getAssetRole())
                .sortOrder(request.getSortOrder())
                .appliesToOptionCodes(request.getAppliesToOptionCodes())
                .width(request.getWidth())
                .height(request.getHeight())
                .description(request.getDescription())
                .build()));
    }

    /**
     * 叠加层适用选装条件的可选范围（服务端白名单驱动）。
     *
     * @return 上限与可选选项族
     */
    @GetMapping("/overlay/scope")
    @RequiresPermissions("mdm:product:vehicleBody:asset:list")
    public ApiResponse<VehicleBodyOverlayScopeDto> overlayScope() {
        return ApiResponse.ok(vehicleBodyAssetAppService.getOverlayScope());
    }

    /**
     * 删除草稿资源（仅 DRAFT，保留 DELETE 历史）。
     *
     * @param id 资源主键
     * @return 空响应
     */
    @DeleteMapping("/assets/{id}")
    @RequiresPermissions("mdm:product:vehicleBody:asset:remove")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        vehicleBodyAssetAppService.deleteAsset(id, null);
        return ApiResponse.ok();
    }

    /**
     * 激活已上传资源。
     *
     * @param id 资源主键
     * @return 资源
     */
    @PostMapping("/assets/{id}/activate")
    @RequiresPermissions("mdm:product:vehicleBody:asset:edit")
    public ApiResponse<VehicleBodyAssetDto> activate(@PathVariable Long id) {
        return ApiResponse.ok(vehicleBodyAssetAppService.activate(id, null));
    }

    /**
     * 停用资源。
     *
     * @param id 资源主键
     * @return 资源
     */
    @PostMapping("/assets/{id}/deactivate")
    @RequiresPermissions("mdm:product:vehicleBody:asset:edit")
    public ApiResponse<VehicleBodyAssetDto> deactivate(@PathVariable Long id) {
        return ApiResponse.ok(vehicleBodyAssetAppService.deactivate(id, null));
    }

    /**
     * 资源详情。
     *
     * @param id 资源主键
     * @return 资源
     */
    @GetMapping("/assets/{id}")
    @RequiresPermissions("mdm:product:vehicleBody:asset:query")
    public ApiResponse<VehicleBodyAssetDto> getById(@PathVariable Long id) {
        return ApiResponse.ok(vehicleBodyAssetAppService.getAsset(id));
    }

    /**
     * 组合过滤分页查询。
     *
     * @param page               页码
     * @param size               每页条数
     * @param modelCode          车型 code
     * @param variantCode        版本 code
     * @param bodyColorOptionCode 车身颜色
     * @param stateCode          车体状态
     * @param assetRole          资源形态
     * @param status             生命周期状态
     * @param optionCode         适用选装 Option Code 筛选（MDM-DSN-CR-043）
     * @return 分页结果
     */
    @GetMapping("/assets/list")
    @RequiresPermissions("mdm:product:vehicleBody:asset:list")
    public ApiResponse<Map<String, Object>> list(@RequestParam(defaultValue = "1") Integer page,
                                                 @RequestParam(defaultValue = "10") Integer size,
                                                 @RequestParam(required = false) String modelCode,
                                                 @RequestParam(required = false) String variantCode,
                                                 @RequestParam(required = false) String bodyColorOptionCode,
                                                 @RequestParam(required = false) String stateCode,
                                                 @RequestParam(required = false) String assetRole,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(required = false) String optionCode) {
        VehicleBodyAssetQuery query = VehicleBodyAssetQuery.builder()
                .page(page).size(size).modelCode(modelCode).variantCode(variantCode)
                .bodyColorOptionCode(bodyColorOptionCode).stateCode(stateCode)
                .assetRole(assetRole).status(status).optionCode(optionCode)
                .build();
        List<VehicleBodyAssetDto> rows = vehicleBodyAssetAppService.listAssets(query);
        long total = vehicleBodyAssetAppService.countAssets(query);
        Map<String, Object> pageResult = new LinkedHashMap<>();
        pageResult.put("total", total);
        pageResult.put("rows", rows);
        return ApiResponse.ok(pageResult);
    }

    /**
     * 版本降序历史快照。
     *
     * @param id 资源主键
     * @return 历史快照
     */
    @GetMapping("/assets/{id}/history")
    @RequiresPermissions("mdm:product:vehicleBody:asset:query")
    public ApiResponse<List<VehicleBodyAssetHistoryDto>> history(@PathVariable Long id) {
        return ApiResponse.ok(vehicleBodyAssetAppService.findHistory(id));
    }

    /**
     * 当前对象预览信息。
     *
     * @param id 资源主键
     * @return 预览信息
     */
    @GetMapping("/assets/{id}/preview")
    @RequiresPermissions("mdm:product:vehicleBody:asset:query")
    public ApiResponse<VehicleBodyAssetPreviewDto> preview(@PathVariable Long id) {
        return ApiResponse.ok(vehicleBodyAssetAppService.preview(id));
    }

    private VehicleBodyAssetUploadCmd toCmd(VehicleBodyAssetUploadRequest request) {
        return VehicleBodyAssetUploadCmd.builder()
                .modelCode(request.getModelCode())
                .variantCode(request.getVariantCode())
                .bodyColorOptionCode(request.getBodyColorOptionCode())
                .viewCode(request.getViewCode())
                .stateCode(request.getStateCode())
                .assetRole(request.getAssetRole())
                .sortOrder(request.getSortOrder())
                .appliesToOptionCodes(request.getAppliesToOptionCodes())
                .originalFilename(request.getOriginalFilename())
                .contentType(request.getContentType())
                .sizeBytes(request.getSizeBytes())
                .width(request.getWidth())
                .height(request.getHeight())
                .description(request.getDescription())
                .build();
    }

}
