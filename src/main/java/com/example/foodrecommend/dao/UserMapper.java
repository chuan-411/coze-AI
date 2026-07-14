package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    @Select("SELECT * FROM `user` WHERE username = #{username} AND is_deleted = 1")
    User findDeletedByUsername(String username);

    @Update("UPDATE `user` SET password = #{password}, email = #{email}, role = #{role}, audit_status = #{auditStatus}, is_deleted = 0, update_time = #{updateTime} WHERE id = #{id}")
    int restoreUser(Long id, String password, String email, String role, String auditStatus, java.time.LocalDateTime updateTime);
}