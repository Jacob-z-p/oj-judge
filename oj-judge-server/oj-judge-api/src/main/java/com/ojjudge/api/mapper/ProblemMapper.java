package com.ojjudge.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ojjudge.api.entity.ProblemEntity;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 题目表 Mapper。提交列表标题查询不过滤逻辑删除，以保留已删除题目的历史标题。
 *
 * @author jacobzp
 */
public interface ProblemMapper extends BaseMapper<ProblemEntity> {

    /**
     * 按 ID 批量读取标题。不过滤 {@code deleted}，查不到的 ID 不会出现在结果中。
     *
     * @param ids 题目 ID，调用方保证非空
     * @return 仅填充 {@code id} 与 {@code title} 的题目行
     */
    @Select(
            "<script>"
                    + "SELECT id, title FROM problem WHERE id IN "
                    + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>"
                    + "#{id}"
                    + "</foreach>"
                    + "</script>")
    List<ProblemEntity> selectTitlesIncludingDeleted(@Param("ids") Collection<Long> ids);
}
