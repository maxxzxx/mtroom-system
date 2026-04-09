package com.mtroom.system.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mtroom.system.user.entity.UserRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {

    @Insert("""
	    INSERT IGNORE INTO user_role (user_id, role_id)
	    SELECT user_id, #{toRoleId}
	    FROM user_role
	    WHERE role_id = #{fromRoleId}
	    """)
    int migrateUsersToRole(Long fromRoleId, Long toRoleId);

    @Delete("""
	    DELETE FROM user_role
	    WHERE role_id = #{roleId}
	    """)
    int deleteByRoleId(Long roleId);
}
