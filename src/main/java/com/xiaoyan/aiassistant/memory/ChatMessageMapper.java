package com.xiaoyan.aiassistant.memory;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
@SuppressWarnings("SqlResolve")
public interface ChatMessageMapper {
    @Insert("""
            insert into chat_message(user_id, session_id, role, content, created_at)
            values(#{userId}, #{sessionId}, #{role}, #{content}, #{createdAt})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(ChatMessage message);

    @Select("""
            select id, user_id, session_id, role, content, created_at
            from chat_message
            where user_id = #{userId}
            order by session_id, created_at, id
            """)
    List<ChatMessage> findAllByUserId(@Param("userId") String userId);

    @Select("""
            select id, user_id, session_id, role, content, created_at
            from chat_message
            where user_id = #{userId} and session_id = #{sessionId}
            order by created_at, id
            """)
    List<ChatMessage> findByUserAndSession(@Param("userId") String userId, @Param("sessionId") String sessionId);

    @Delete("""
            delete from chat_message
            where user_id = #{userId} and session_id = #{sessionId}
            """)
    int deleteByUserAndSession(@Param("userId") String userId, @Param("sessionId") String sessionId);
}
