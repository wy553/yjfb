package com.chestnut.system.listener;

import com.chestnut.contentcore.listener.event.ContentStatusChangedEvent;
import com.chestnut.system.domain.CmsArticleManage;
import com.chestnut.system.service.ICmsArticleManageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 内容状态变更同步监听器
 * 当内容管理模块状态变更时，同步更新文章汇总管理表的状态
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContentStatusSyncListener {

    private final ICmsArticleManageService cmsArticleManageService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterContentStatusChanged(ContentStatusChangedEvent event) {
        try {
            Long contentId = event.getContentId();
            int newStatus = event.getStatus();
            
            log.info("收到内容状态变更事件，contentId: {}, newStatus: {}", contentId, newStatus);
            
            // 查找对应的文章汇总管理记录
            CmsArticleManage articleManage = cmsArticleManageService.lambdaQuery()
                .eq(CmsArticleManage::getContentId, contentId)
                .one();
            
            if (articleManage != null) {
                articleManage.setStatus(newStatus);
                cmsArticleManageService.updateById(articleManage);
                log.info("文章汇总管理记录状态已更新，contentId: {}, newStatus: {}", contentId, newStatus);
            }
        } catch (Exception e) {
            log.error("处理内容状态变更事件失败，contentId: {}, newStatus: {}", 
                event.getContentId(), event.getStatus(), e);
        }
    }
}
