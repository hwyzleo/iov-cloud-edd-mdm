package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;

/**
 * 主数据管理服务错误码
 * <p>
 * 段位规划：Product=8121XX, EEAD=8123XX, Org=8125XX, Party=8127XX, Material=8129XX
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum MdmErrorCode implements ErrorCode {

    // ==================== Product 子域 (8121XX) ====================
    CODE_ALREADY_EXIST("812101", "业务主键（code）已存在"),
    RECORD_NOT_EXIST("812102", "记录不存在"),
    STATUS_NOT_ALLOW_DELETE("812103", "状态不允许删除（非 DRAFT）"),
    EFFECTIVE_PERIOD_INVALID("812104", "生效期无效（effectiveFrom > effectiveTo）"),
    BRAND_NOT_EXIST_OR_INVALID("812105", "引用的 Brand 不存在或状态无效"),
    STATUS_NOT_ALLOW_DEACTIVATE("812106", "状态不允许失效（非 ACTIVE）"),
    PARENT_ENTITY_NOT_EXIST_OR_INVALID("812107", "引用的上层实体不存在或状态无效"),
    HAS_CHILDREN_REFERENCE("812108", "存在下层实体引用，不允许删除"),
    OPTION_FAMILY_EXCLUSIVE_VIOLATION("812109", "同一选项族互斥约束违反"),
    UPSTREAM_SCHEMA_INVALID("812110", "上游消息 schema 非法或必填字段缺失"),
    UPSTREAM_AUTH_FAILED("812111", "上游来源鉴权失败"),
    UPSTREAM_VERSION_CONFLICT("812112", "同版本冲突"),
    UPSTREAM_NON_AUTHORITY("812113", "非权威源写入被拒绝"),
    CONFIGURATION_SEQ_OVERFLOW("812114", "Configuration 序号溢出"),
    VARIANT_CODE_TOO_LONG("812115", "Variant code 长度超限"),
    BRAND_HAS_ACTIVE_CHILDREN("812116", "品牌下存在活跃车系，失效被拒绝"),
    CARLINE_HAS_ACTIVE_CHILDREN("812117", "车系下存在活跃车型，失效被拒绝"),
    PLATFORM_HAS_ACTIVE_CHILDREN("812118", "平台下存在活跃车型，失效被拒绝"),
    MODEL_HAS_ACTIVE_CHILDREN("812119", "车型下存在活跃版本，失效被拒绝"),
    VARIANT_HAS_ACTIVE_CHILDREN("812121", "版本下存在活跃配置，失效被拒绝"),
    OPTION_FAMILY_HAS_ACTIVE_CHILDREN("812122", "选项族下存在活跃选项码，失效被拒绝"),
    OPTION_FAMILY_CATEGORY_INVALID("812123", "选项族商品分类（category）为空或取值不在枚举范围"),
    OPTION_FAMILY_CODE_FORMAT_INVALID("812124", "选项族 code 不符合标准/扩展格式"),
    OPTION_FAMILY_CATEGORY_PREFIX_MISMATCH("812125", "选项族 code 分类前缀与 category 不一致"),
    OPTION_FAMILY_NAME_DUPLICATE("812126", "选项族中英文名称标准化后与现存族重复"),
    OPTION_CODE_FORMAT_INVALID("812127", "选项码 code 不符合 OC_ 统一编码格式、VALUE 为空或长度超过64"),
    OPTION_CODE_FAMILY_PREFIX_MISMATCH("812128", "选项码 code 派生主干与所属选项族不一致"),
    CONFIGURATION_NAME_TOO_LONG("812129", "配置名称/本地化名称超过512字符上限"),

    // Product子域 - 车型 2D 车体图资源与离线资源包 (812143-812156，CR-042)
    // 说明：CR-042 设计初稿拟用 812129~812142，但 812129 已被 CR-033 占用，故整体顺延至 812143~812156
    VEHICLE_BODY_ASSET_NOT_EXIST("812143", "车型车体图资源不存在"),
    VEHICLE_BODY_ASSET_DIMENSION_CONFLICT("812144", "车型车体图资源维度重复或冲突"),
    VEHICLE_BODY_MODEL_VARIANT_INVALID("812145", "引用的 Model/Variant 不存在、非 ACTIVE 或归属不符"),
    VEHICLE_BODY_COLOR_OPTION_INVALID("812146", "车身颜色 Option Code 无效、非 ACTIVE 或不属于 OF_EXT_BODY_COLOR"),
    VEHICLE_BODY_ASSET_STATE_INVALID("812147", "当前上传或生命周期状态不允许该操作"),
    VEHICLE_BODY_STATE_OR_ROLE_INVALID("812148", "车体状态、视角、资源形态或排序非法"),
    VEHICLE_BODY_PACKAGE_INCOMPLETE("812149", "缺少 Model+Color+MAIN+NORMAL+FULL_IMAGE 的 ACTIVE 资源"),
    VEHICLE_BODY_PACKAGE_PUBLISH_CONFLICT("812150", "资源包发布幂等或并发冲突"),
    VEHICLE_BODY_COLOR_UNRESOLVED("812151", "无法从 Configuration 或显式参数确定有效唯一车身颜色"),
    VEHICLE_BODY_ASSET_FILE_INVALID("812152", "文件声明、格式或大小非法"),
    VEHICLE_BODY_ASSET_HISTORY_NOT_EXIST("812153", "车体图历史快照不存在"),
    VEHICLE_BODY_OSS_UNAVAILABLE("812154", "EDD-OSS 图片或私有资源包服务不可用"),
    VEHICLE_BODY_PACKAGE_NOT_READY("812155", "资源包不存在或当前无 READY 包"),
    VEHICLE_BODY_REFERENCE_EXISTS("812156", "Model/Variant/OptionCode 被车体图资源引用，禁止停用或删除"),

    // Product子域 - 车型 2D 车体图 OVERLAY 外饰选装适用条件 (812157-812158，CR-043)
    VEHICLE_BODY_OVERLAY_CONDITION_INVALID("812157",
            "叠加层适用选装条件非法：含空白/重复 Option Code、数量超过上限、引用的 Option Code 不存在、非 ACTIVE 或不属于允许的选项族白名单"),
    VEHICLE_BODY_OVERLAY_CONDITION_CONFLICT("812158",
            "叠加层适用选装条件冲突：FULL_IMAGE 不得携带条件，或同族互斥图层排序相同无法判定"),

    // ==================== EEAD 子域 (8123XX) ====================
    VEHICLE_NODE_NOT_EXIST("812301", "车载节点不存在"),
    VEHICLE_NODE_CODE_EXIST("812302", "车载节点 nodeCode 已存在"),
    VEHICLE_NODE_HAS_DOWNSTREAM_REF("812303", "车载节点存在下游引用，删除被拒绝"),
    DEVICE_CATEGORY_NOT_EXIST("812304", "设备类别不存在"),
    DEVICE_CATEGORY_CODE_EXIST("812305", "设备类别 code 已存在"),
    DEVICE_CATEGORY_HAS_REFERENCE("812306", "设备类别被车载节点引用，删除被拒绝"),
    DEVICE_CATEGORY_NOT_ACTIVE("812307", "设备类别非 ACTIVE 状态，不允许被引用"),

    // EEAD子域 - SWIN编码方案相关 (812308-812312)
    SWIN_SCHEME_NOT_EXIST("812308", "SWIN编码方案不存在"),
    SWIN_SCHEME_CODE_EXIST("812309", "SWIN编码方案 code 已存在"),
    SWIN_SCHEME_HAS_REFERENCE("812310", "SWIN编码方案被SWIN定义引用，删除被拒绝"),
    SWIN_SCHEME_NOT_ACTIVE("812311", "SWIN编码方案非 ACTIVE 状态，不允许被引用"),
    SWIN_SCHEME_ROUTE_INVALID("812312", "SWIN路由类型无效"),

    // EEAD子域 - SWIN定义相关 (812313-812318)
    SWIN_DEFINITION_NOT_EXIST("812313", "SWIN定义不存在"),
    SWIN_DEFINITION_SWIN_CODE_EXIST("812314", "SWIN定义 swinCode 已存在"),
    SWIN_DEFINITION_SCHEME_NOT_ACTIVE("812315", "关联的编码方案非 ACTIVE 状态"),
    SWIN_DEFINITION_TYPE_REF_NOT_ACTIVE("812316", "引用的Variant或Model非 ACTIVE 状态"),
    SWIN_DEFINITION_SINGLE_SWIN_CONFLICT("812317", "单SWIN路由下已存在同类型的 ACTIVE SWIN定义"),
    SWIN_DEFINITION_HAS_REFERENCE("812318", "SWIN定义被其他实体引用，删除被拒绝"),

    // EEAD子域 - SWIN管理软件系统相关 (812319-812320)
    SWIN_MANAGED_SYSTEM_DUPLICATE("812319", "同一SWIN定义下已存在相同的车载节点"),
    SWIN_MANAGED_SYSTEM_VEHICLE_NODE_NOT_ACTIVE("812320", "关联的车载节点非 ACTIVE 状态"),
    VEHICLE_NODE_HAS_SWIN_REF("812321", "车载节点被SWIN管理软件系统引用，删除被拒绝"),
    VARIANT_HAS_SWIN_REF("812322", "版本被SWIN定义引用，删除被拒绝"),
    MODEL_HAS_SWIN_REF("812323", "车型被SWIN定义引用，删除被拒绝"),

    // EEAD子域 - RXSWIN登记相关 (812324-812328)
    RXSWIN_MANIFEST_CONFLICT("812324", "同manifestCode的swinCode、manifestDigest或softwareBaselineCode冲突"),
    RXSWIN_REGISTRY_NOT_EXIST("812325", "RXSWIN登记记录不存在"),
    RXSWIN_BASELINE_NOT_EXIST("812326", "softwareBaselineCode对应的软件基线不存在"),
    RXSWIN_SEQ_OVERFLOW("812327", "RXSWIN 16位十进制序列溢出"),
    RXSWIN_SWIN_NOT_ACTIVE("812328", "登记引用的swinCode对应TypeSwinDefinition存在但非ACTIVE"),

    // EEAD子域 - 型式批准基线相关 (812329-812340)
    TA_BASELINE_NOT_EXIST("812329", "TA基线不存在"),
    TA_BASELINE_NO_SOURCE("812330", "锚点范围内无RELEASED SoftwareBaseline"),
    TA_BASELINE_PROJECTION_CONFLICT("812331", "型批相关投影不唯一（同一型式判定失败）"),
    TA_BASELINE_NODE_PART_MAPPING("812332", "node↔part映射缺失或歧义"),
    TA_BASELINE_ANCHOR_MISMATCH("812333", "锚点层级与SWIN型式引用不一致"),
    TA_BASELINE_FROZEN("812334", "FROZEN后不可修改"),
    TA_BASELINE_HAS_REFERENCE("812335", "被RXSWIN Registry / SwinManagedSystem引用，禁止删除"),
    TA_BASELINE_DUPLICATE("812336", "同锚点+同projection_digest重复"),
    TA_BASELINE_SWIN_NOT_ACTIVE("812337", "引用的SWIN不存在或非ACTIVE"),
    TA_BASELINE_SOURCE_NOT_RELEASED("812338", "参与卷积的SoftwareBaseline非RELEASED"),
    TA_BASELINE_STATUS_INVALID("812339", "TA基线状态流转非法"),
    TA_BASELINE_SEQ_OVERFLOW("812340", "TA基线序列号溢出"),

    // ==================== Org 子域 (8125XX) ====================
    PLANT_NOT_EXIST("812501", "工厂不存在"),
    PLANT_CODE_EXIST("812502", "工厂 code 已存在"),
    PLANT_HAS_DOWNSTREAM_REF("812503", "工厂存在下游引用，删除被拒绝"),
    PLANT_EFFECTIVE_PERIOD_INVALID("812504", "工厂生效期非法"),
    PLANT_UPSTREAM_SCHEMA_INVALID("812510", "上游消息 schema 非法"),
    PLANT_UPSTREAM_AUTH_FAILED("812511", "上游来源鉴权失败"),
    PLANT_UPSTREAM_VERSION_CONFLICT("812512", "同版本冲突"),
    PLANT_UPSTREAM_NON_AUTHORITY("812513", "非权威源写入被拒绝"),

    // ==================== Party 子域 (8127XX) ====================
    SUPPLIER_CODE_EXIST("812701", "供应商 code 已存在"),
    SUPPLIER_CODE_GENERATION_FAILED("812702", "供应商 code 系统发号碰撞重试后仍失败"),
    SUPPLIER_CODE_EXHAUSTED("812703", "供应商 code 全局流水序号耗尽"),
    SUPPLIER_HAS_DOWNSTREAM_REF("812704", "供应商存在下游引用，删除被拒绝"),

    // ==================== Material 子域 (8129XX) ====================
    MATERIAL_CATEGORY_NOT_EXIST("812901", "物料品类不存在"),
    MATERIAL_CATEGORY_CODE_EXIST("812902", "物料品类 code 已存在"),
    MATERIAL_CATEGORY_HAS_CHILDREN("812903", "物料品类存在子项或被 Part 引用，删除被拒绝"),
    MATERIAL_CATEGORY_EFFECTIVE_PERIOD_INVALID("812904", "生效期非法"),
    MATERIAL_CATEGORY_PARENT_NOT_EXIST("812905", "父品类不存在"),
    MATERIAL_CATEGORY_LOOP_DETECTED("812906", "物料品类层级形成环路"),
    PART_CODE_EXIST("812910", "零件 code 已存在"),
    PART_CATEGORY_INVALID("812911", "零件 categoryCode 指向不存在或非 ACTIVE 的 MaterialCategory"),
    PART_VEHICLE_NODE_INVALID("812912", "零件 vehicleNodeCode 指向不存在的 VehicleNode"),
    PART_SUPPLIER_INVALID("812913", "零件 supplierCode 指向不存在的 Supplier"),
    PART_SUBSTITUTE_INVALID("812914", "零件 substitutePartCode 指向不存在或指向自身"),
    PART_LIFECYCLE_INVALID_TRANSITION("812915", "零件 lifecycleStage 状态机逆向跳转或 OBSOLETE 终态变更"),
    PART_HAS_DOWNSTREAM_REF("812916", "零件存在下游引用，删除被拒绝"),
    PART_CODE_GEN_CONFLICT("812917", "系统发号code撞UK，重试仍冲突"),
    PART_GENERATION_OVERFLOW("812918", "代次溢出（超过ZZ）"),
    PART_SEQ_OVERFLOW("812919", "零件号流水序号溢出"),
    PART_MANUAL_CODE_FORBIDDEN("812920", "无权限手动指定code"),
    PART_NUMBERING_SOURCE_INVALID("812922", "发号来源为空或取值不在枚举范围"),

    // Material子域 - MaterialCategory 三级标准目录治理 (812923-812926)
    MATERIAL_CATEGORY_NOT_LEAF("812923", "Part.categoryCode 指向 L1/L2 或其他非叶子物料分类"),
    MATERIAL_CATEGORY_CODE_FORMAT_INVALID("812924", "物料分类 code 格式非法或未使用受控缩写、父子前缀不匹配"),
    MATERIAL_CATEGORY_NAME_DUPLICATE("812925", "物料分类中英文名称标准化后与现存分类重复"),
    MATERIAL_CATEGORY_DEPTH_EXCEEDED("812926", "物料分类层级超过最大深度（禁止创建第四层）"),

    // Material子域 - 软件基线相关 (812930-812940)
    SW_BASELINE_NOT_EXIST("812930", "软件基线不存在"),
    SW_BASELINE_DUPLICATE("812931", "软件基线 code 或 (锚点+版本) 已存在"),
    SW_BASELINE_ANCHOR_INVALID("812932", "锚点 Configuration/Variant 引用无效或非 ACTIVE"),
    SW_BASELINE_ITEM_PART_INVALID("812933", "基线项零件引用无效（不存在或非 ACTIVE）"),
    SW_BASELINE_ITEM_DUPLICATE("812934", "同一基线下零件号重复"),
    SW_BASELINE_STATUS_INVALID("812935", "基线状态流转非法"),
    SW_BASELINE_EFFECTIVE_PERIOD_INVALID("812936", "生效期非法"),
    SW_BASELINE_ITEM_NODE_MISMATCH("812937", "基线项冗余节点与零件承载节点不一致"),
    SW_BASELINE_HAS_DOWNSTREAM_REF("812938", "软件基线被下游引用，删除被拒绝"),
    SW_BASELINE_ITEM_NOT_SOFTWARE("812939", "基线项零件非软件件（is_software=false）"),
    SW_BASELINE_FROZEN("812940", "基线已发布冻结，不可修改"),
    SW_BASELINE_REPUBLISH_BATCH_LIMIT_EXCEEDED("812941", "单次批量补发命中数量超过配置上限"),

    // EEAD子域 - SWIN管理软件系统补充 (812341)
    SWIN_MANAGED_SYSTEM_NOT_EXIST("812341", "SWIN定义下的受管系统不存在"),

    // EEAD子域 - 补发相关 (812342-812343)
    TA_BASELINE_REPUBLISH_BATCH_LIMIT_EXCEEDED("812342", "TA基线单次批量补发命中数量超过配置上限"),
    SWIN_DEFINITION_REPUBLISH_BATCH_LIMIT_EXCEEDED("812343", "SWIN定义单次批量补发命中数量超过配置上限"),

    // EEAD子域 - DeviceCategory 标准目录治理 (812344-812345)
    DEVICE_CATEGORY_CODE_FORMAT_INVALID("812344", "设备类别 code 不符合设备族统一格式或包含节点规格语义"),
    DEVICE_CATEGORY_NAME_DUPLICATE("812345", "设备类别中英文名称标准化后与现存类别重复");

    private final String code;
    private final String message;

}
