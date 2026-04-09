package com.mtroom.system.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mtroom.system.user.entity.SysRole;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

	@Select("""
			SELECT p.permission_code
			FROM role_permission rp
			JOIN sys_permission p ON rp.permission_id = p.id
			WHERE rp.role_id = #{roleId}
			""")
	List<String> findPermissionCodesByRoleId(Long roleId);
}
