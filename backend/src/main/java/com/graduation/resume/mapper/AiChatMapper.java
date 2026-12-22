package com.graduation.resume.mapper;

import com.graduation.resume.entity.AiChatMessage;
import com.graduation.resume.entity.AiChatSession;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface AiChatMapper {
    @Insert("INSERT INTO ai_chat_session(user_id, title) VALUES(#{userId}, #{title})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertSession(AiChatSession session);

    @Select("SELECT * FROM ai_chat_session WHERE user_id = #{userId} ORDER BY updated_at DESC")
    List<AiChatSession> findSessionsByUser(Long userId);

    @Insert("INSERT INTO ai_chat_message(session_id, role, content) VALUES(#{sessionId}, #{role}, #{content})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertMessage(AiChatMessage message);

    @Select("SELECT * FROM ai_chat_message WHERE session_id = #{sessionId} ORDER BY id ASC")
    List<AiChatMessage> findMessagesBySession(Long sessionId);
}
