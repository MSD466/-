package com.graduation.resume.mapper;

import com.graduation.resume.entity.DirectMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DirectMessageMapper {
    void createTableIfNotExists();

    int insert(DirectMessage message);

    DirectMessage findById(@Param("id") Long id);

    List<DirectMessage> findAllByUserId(@Param("userId") Long userId);

    List<DirectMessage> findConversationMessages(@Param("userId") Long userId,
                                                 @Param("peerUserId") Long peerUserId,
                                                 @Param("jobId") Long jobId);

    int markAsRead(@Param("receiverId") Long receiverId,
                   @Param("senderId") Long senderId,
                   @Param("jobId") Long jobId);

    int countTotalUnread(@Param("userId") Long userId);

    int recallMessage(@Param("id") Long id, @Param("senderId") Long senderId);
}
