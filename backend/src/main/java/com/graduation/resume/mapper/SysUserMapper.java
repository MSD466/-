package com.graduation.resume.mapper;

import com.graduation.resume.entity.SysUser;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface SysUserMapper {
    @Select("SELECT * FROM sys_user WHERE username = #{username} LIMIT 1")
    SysUser findByUsername(String username);

    @Select("SELECT * FROM sys_user WHERE phone = #{phone} LIMIT 1")
    SysUser findByPhone(String phone);

    @Select("SELECT * FROM sys_user WHERE id = #{id}")
    SysUser findById(Long id);

    @Select("SELECT id, username, real_name, email, phone, role, status, created_at FROM sys_user ORDER BY id DESC")
    List<SysUser> findAll();

    @Insert("INSERT INTO sys_user(username, password_hash, real_name, email, phone, role, status) " +
            "VALUES(#{username}, #{passwordHash}, #{realName}, #{email}, #{phone}, #{role}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SysUser user);
}
