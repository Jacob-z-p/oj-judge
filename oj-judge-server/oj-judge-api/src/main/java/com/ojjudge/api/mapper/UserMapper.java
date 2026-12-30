package com.ojjudge.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ojjudge.api.entity.UserEntity;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户表 Mapper。提交查询中的用户名、昵称和按用户名反查 ID 不过滤逻辑删除。
 *
 * @author jacobzp
 */
public interface UserMapper extends BaseMapper<UserEntity> {

    /**
     * 按 ID 批量读取用户名与昵称。不过滤 {@code deleted}。
     *
     * @param ids 用户 ID，调用方保证非空
     * @return 仅填充 {@code id}、{@code username} 与 {@code nickname} 的用户行
     */
    @Select(
            "<script>"
                    + "SELECT id, username, nickname FROM `user` WHERE id IN "
                    + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>"
                    + "#{id}"
                    + "</foreach>"
                    + "</script>")
    List<UserEntity> selectBriefsIncludingDeleted(@Param("ids") Collection<Long> ids);

    /**
     * 按用户名精确查找用户 ID。不过滤 {@code deleted}。
     *
     * @param username 用户名
     * @return 用户 ID，不存在时为 {@code null}
     */
    @Select("SELECT id FROM `user` WHERE username = #{username} LIMIT 1")
    Long selectIdByUsernameIncludingDeleted(@Param("username") String username);
}
