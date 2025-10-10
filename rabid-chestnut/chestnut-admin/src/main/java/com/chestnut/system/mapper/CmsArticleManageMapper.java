package com.chestnut.system.mapper;

import com.chestnut.system.domain.CmsArticleManage;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 文章汇总管理Mapper接口
 * 
 * @author chestnut
 * @date 2025-07-23
 */
public interface CmsArticleManageMapper extends BaseMapper<CmsArticleManage> {
    /**
     * 批量更新文章状态
     * @param ids 文章ID列表
     * @param status 新状态
     * @return 影响行数
     */
    int updateBatchStatus(@org.apache.ibatis.annotations.Param("ids") java.util.List<Long> ids, @org.apache.ibatis.annotations.Param("status") Integer status);
}
