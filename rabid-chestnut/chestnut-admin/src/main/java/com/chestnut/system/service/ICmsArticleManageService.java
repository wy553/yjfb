package com.chestnut.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.chestnut.system.domain.CmsArticleManage;

/**
 * 文章汇总管理Service接口
 * 
 * @author chestnut
 * @date 2025-07-23
 */
public interface ICmsArticleManageService extends IService<CmsArticleManage> {

    /**
     * 批量更新文章状态
     * @param ids 文章ID列表
     * @param status 新状态
     * @return 影响行数
     */
    int updateBatchStatus(java.util.List<Long> ids, Integer status);
}
