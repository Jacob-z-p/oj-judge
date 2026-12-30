package com.ojjudge.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ojjudge.api.entity.SubmissionEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 提交表 Mapper。{@code dispatch_at} 使用数据库 {@code NOW(3)} 写入，避免 API 与 Worker 时钟不一致。
 *
 * @author jacobzp
 */
public interface SubmissionMapper extends BaseMapper<SubmissionEntity> {

    /**
     * 将补偿投递时间设为数据库当前时间之后 {@code delaySeconds} 秒。
     *
     * @param id 提交 ID
     * @param delaySeconds 延迟秒数
     * @return 影响行数
     */
    @Update(
            """
        UPDATE submission SET dispatch_at = DATE_ADD(NOW(3), INTERVAL #{delaySeconds} SECOND)
        WHERE id = #{id}
        """)
    int scheduleDispatch(@Param("id") Long id, @Param("delaySeconds") int delaySeconds);
}
