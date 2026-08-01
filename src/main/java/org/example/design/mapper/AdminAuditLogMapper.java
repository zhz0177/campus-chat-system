package org.example.design.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.example.design.entity.AdminAuditLog;
import java.util.List;

/**
 * 管理员审计日志 Mapper
 */
@Mapper
public interface AdminAuditLogMapper {

    void insertLog(AdminAuditLog log);

    List<AdminAuditLog> findLogs(@Param("offset") int offset, @Param("limit") int limit);

    List<AdminAuditLog> findByAdmin(@Param("adminUsername") String adminUsername);

    int countLogs();
}
