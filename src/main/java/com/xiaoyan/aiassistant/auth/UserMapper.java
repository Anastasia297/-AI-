package com.xiaoyan.aiassistant.auth;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
@SuppressWarnings("SqlResolve")
public interface UserMapper {
    @Select("""
            select id, username, password_hash, created_at
            from app_user
            where username = #{username}
            """)
    AppUser findByUsername(@Param("username") String username);

    @Insert("""
            insert into app_user(username, password_hash, created_at)
            values(#{username}, #{passwordHash}, #{createdAt})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(AppUser user);
}
