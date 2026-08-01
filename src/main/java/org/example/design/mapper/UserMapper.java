package org.example.design.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.example.design.entity.User;

import java.util.List;

/**
 * 用户数据访问接口
 */
@Mapper
public interface UserMapper {

    /**
     * 根据用户名查询用户
     */
    User findByUsername(@Param("username") String username);

    /**
     * 根据用户ID查询用户
     */
    User findById(@Param("id") Long id);

    /**
     * 插入新用户
     */
    void insertUser(User user);

    /**
     * 更新用户在线状态
     */
    void updateStatus(@Param("username") String username, @Param("status") Integer status);

    /**
     * 更新用户启用/禁用状态
     */
    void updateEnabled(@Param("id") Long id, @Param("enabled") Integer enabled);

    /**
     * 查询所有在线用户
     */
    List<User> findOnlineUsers();

    /**
     * 查询所有用户
     */
    List<User> findAllUsers();

    /**
     * 更新最后登录时间
     */
    void updateLastLoginTime(@Param("username") String username);

    /**
     * 更新封禁状态
     */
    void updateBanned(@Param("id") Long id, @Param("isBanned") Integer isBanned);

    /**
     * 分页查询用户
     */
    List<User> findAllUsersPaged(@Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计用户总数
     */
    int countUsers();
}
