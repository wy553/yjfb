package com.chestnut.system.listener;

import com.chestnut.contentcore.listener.event.ContentStatusChangedEvent;
import com.chestnut.contentcore.listener.event.AfterContentDeleteEvent;
import com.chestnut.system.service.ICmsArticleManageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ContentStatusChangedListener {
    private static final Logger logger = LoggerFactory.getLogger(ContentStatusChangedListener.class);
    
    @Autowired
    private ICmsArticleManageService cmsArticleManageService;

    @EventListener
    public void onContentStatusChanged(ContentStatusChangedEvent event) {
        logger.info("接收到状态变更事件: contentId={}, 状态={}", event.getContentId(), event.getStatus());
        
        // 事件中的状态已经是正确的汇总表状态值（0,1,2,3）
        // 直接使用，不需要再次映射
        boolean updateSuccess = cmsArticleManageService.lambdaUpdate()
            .eq(com.chestnut.system.domain.CmsArticleManage::getContentId, event.getContentId())
            .set(com.chestnut.system.domain.CmsArticleManage::getStatus, event.getStatus())
            .update();
            
        logger.info("状态同步完成: contentId={}, 状态={}, 更新成功={}", 
                   event.getContentId(), event.getStatus(), updateSuccess);
    }
    
    @EventListener
    public void onContentDeleted(AfterContentDeleteEvent event) {
        logger.info("接收到内容删除事件: contentId={}", event.getContent().getContentEntity().getContentId());
        
        // 不删除文章汇总管理中的记录，只标记为已删除状态
        // 这里我们可以设置一个特殊的状态值，比如 -1 表示已删除
        boolean updateSuccess = cmsArticleManageService.lambdaUpdate()
            .eq(com.chestnut.system.domain.CmsArticleManage::getContentId, event.getContent().getContentEntity().getContentId())
            .set(com.chestnut.system.domain.CmsArticleManage::getStatus, -1) // -1 表示已删除
            .update();
            
        logger.info("内容删除处理完成: contentId={}, 更新成功={}", 
                   event.getContent().getContentEntity().getContentId(), updateSuccess);
    }
} 