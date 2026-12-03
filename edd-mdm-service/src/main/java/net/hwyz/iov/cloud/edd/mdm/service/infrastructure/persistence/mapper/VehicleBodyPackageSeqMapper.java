package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyPackageSeqPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 车型车体图资源包版本序列 MyBatis Mapper
 *
 * @author hwyz_leo
 */
@Mapper
public interface VehicleBodyPackageSeqMapper extends BaseMapper<VehicleBodyPackageSeqPo> {

    /**
     * 行锁读取序列（SELECT ... FOR UPDATE），用于同作用域并发发版串行化。
     *
     * @param scopeHash 作用域摘要
     * @return 序列行
     */
    @Select("SELECT scope_hash, next_version, create_by, create_time, modify_by, modify_time, row_version, row_valid "
            + "FROM mdm_vehicle_body_package_seq WHERE scope_hash = #{scopeHash} FOR UPDATE")
    VehicleBodyPackageSeqPo selectForUpdate(@Param("scopeHash") String scopeHash);

    /**
     * 原子递增序列值。
     *
     * @param scopeHash   作用域摘要
     * @param operator    操作人
     * @return 影响行数
     */
    @Update("UPDATE mdm_vehicle_body_package_seq SET next_version = next_version + 1, modify_by = #{operator}, "
            + "modify_time = NOW(), row_version = row_version + 1 WHERE scope_hash = #{scopeHash}")
    int incrementNextVersion(@Param("scopeHash") String scopeHash, @Param("operator") String operator);
}
