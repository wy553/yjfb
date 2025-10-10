package com.chestnut.system.listener;

import com.chestnut.contentcore.listener.event.AfterContentDeleteEvent;
import com.chestnut.system.domain.CmsArticleManage;
import com.chestnut.system.service.ICmsArticleManageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 内容删除同步监听器
 * 当内容管理模块删除文章时，将文章汇总管理表中的记录标记为已删除
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContentDeleteSyncListener {

    private final ICmsArticleManageService cmsArticleManageService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterContentDelete(AfterContentDeleteEvent event) {
        try {
            Long contentId = event.getContent().getContentEntity().getContentId();
            log.info("收到内容删除事件，contentId: {}", contentId);
            
            // 查找对应的文章汇总管理记录
            CmsArticleManage articleManage = cmsArticleManageService.lambdaQuery()
                .eq(CmsArticleManage::getContentId, contentId)
                .one();
            
            if (articleManage != null) {
                // 标记为已删除状态，而不是物理删除
                articleManage.setStatus(-1);
                cmsArticleManageService.updateById(articleManage);
                log.info("文章汇总管理记录已标记为已删除，contentId: {}", contentId);
            }
        } catch (Exception e) {
            log.error("处理内容删除事件失败，contentId: {}", 
                event.getContent().getContentEntity().getContentId(), e);
        }
    }
}
