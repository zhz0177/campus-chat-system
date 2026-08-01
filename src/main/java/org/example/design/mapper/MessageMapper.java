package org.example.design.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.example.design.entity.Message;

import java.util.List;

/**
 * 消息数据访问接口
 */
@Mapper
public interface MessageMapper {

    /**
     * 插入消息记录
     */
    void insertMessage(Message message);

    /**
     * 根据发送者和接收者查询消息历史
     */
    List<Message> getMessageHistory(@Param("senderId") Long senderId,
                                     @Param("receiverId") Long receiverId);

    /**
     * 查询群聊消息历史
     */
    List<Message> getGroupMessages(@Param("limit") Integer limit);

    /**
     * 根据用户ID查询所有相关消息
     */
    List<Message> getMessagesByUserId(@Param("userId") Long userId);

    /**
     * 更新消息已读状态
     */
    void updateReadStatus(@Param("messageId") Long messageId);
}
