package com.chestnut.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chestnut.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.chestnut.system.mapper.CmsArticleManageMapper;
import com.chestnut.system.domain.CmsArticleManage;
import com.chestnut.system.service.ICmsArticleManageService;

/**
 * 文章汇总管理Service业务层处理
 * 
 * @author chestnut
 * @date 2025-07-23
 */
@Service
public class CmsArticleManageServiceImpl extends ServiceImpl<CmsArticleManageMapper, CmsArticleManage> implements ICmsArticleManageService {

    @Autowired
    private CmsArticleManageMapper cmsArticleManageMapper;

    @Override
    public int updateBatchStatus(java.util.List<Long> ids, Integer status) {
        if (ids == null || ids.isEmpty() || status == null) return 0;
        return cmsArticleManageMapper.updateBatchStatus(ids, status);
    }
}
