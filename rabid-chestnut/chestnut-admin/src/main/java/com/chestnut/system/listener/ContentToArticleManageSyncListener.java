package com.chestnut.system.listener;

import com.chestnut.article.domain.CmsArticleDetail;
import com.chestnut.article.service.IArticleService;
import com.chestnut.contentcore.domain.CmsCatalog;
import com.chestnut.contentcore.listener.event.AfterContentSaveEvent;
import com.chestnut.contentcore.service.ICatalogService;
import com.chestnut.system.domain.CmsArticleManage;
import com.chestnut.system.service.ICmsArticleManageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;

/**
 * 内容管理到文章汇总管理的同步监听器
 * 当在内容管理模块新增文章时，同步创建文章汇总管理记录
 */
@Slf4j
@Component
public class ContentToArticleManageSyncListener {

    private final ICmsArticleManageService cmsArticleManageService;
    private final ICatalogService catalogService;
    private final IArticleService articleService;

    // 构造函数，用于确认监听器被正确加载
    public ContentToArticleManageSyncListener(ICmsArticleManageService cmsArticleManageService, 
                                            ICatalogService catalogService, 
                                            IArticleService articleService) {
        this.cmsArticleManageService = cmsArticleManageService;
        this.catalogService = catalogService;
        this.articleService = articleService;
        log.info("ContentToArticleManageSyncListener 监听器已初始化");
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterContentSave(AfterContentSaveEvent event) {
        try {
            System.out.println("=== 监听器收到事件 ===");
            System.out.println("事件类型: " + event.getClass().getName());
            System.out.println("事件内容: " + event.getContent());
            System.out.println("事件isAdd: " + event.isAdd());
            if (event.getContent() != null && event.getContent().getContentEntity() != null) {
                System.out.println("内容类型: " + event.getContent().getContentEntity().getContentType());
                System.out.println("内容ID: " + event.getContent().getContentEntity().getContentId());
                System.out.println("内容标题: " + event.getContent().getContentEntity().getTitle());
            }
            log.info("收到内容保存事件，isAdd: {}, contentType: {}", 
                event.isAdd(), event.getContent().getContentEntity().getContentType());
            System.out.println("事件详情 - isAdd: " + event.isAdd() + ", contentType: " + event.getContent().getContentEntity().getContentType());
            
            // 只处理新增的文章类型内容
            if (!event.isAdd() || !"article".equals(event.getContent().getContentEntity().getContentType())) {
                log.info("跳过处理：isAdd={}, contentType={}", 
                    event.isAdd(), event.getContent().getContentEntity().getContentType());
                System.out.println("跳过处理，不符合条件");
                return;
            }

            var contentEntity = event.getContent().getContentEntity();
            System.out.println("开始处理文章同步，contentId: " + contentEntity.getContentId() + ", title: " + contentEntity.getTitle());
            log.info("开始同步内容到文章汇总管理表，contentId: {}, title: {}", 
                contentEntity.getContentId(), contentEntity.getTitle());
            
            // 检查是否已经存在相同的contentId记录，避免重复插入
            CmsArticleManage existingRecord = cmsArticleManageService.lambdaQuery()
                .eq(CmsArticleManage::getContentId, contentEntity.getContentId())
                .one();
            
            if (existingRecord != null) {
                log.info("文章汇总管理记录已存在，跳过同步，contentId: {}", contentEntity.getContentId());
                return;
            }

            // 创建新的文章汇总管理记录
            CmsArticleManage articleManage = new CmsArticleManage();
            articleManage.setContentId(contentEntity.getContentId());
            articleManage.setSiteId(contentEntity.getSiteId());
            articleManage.setCatalogId(contentEntity.getCatalogId());
            articleManage.setCatalogAncestors(contentEntity.getCatalogAncestors());
            articleManage.setTopCatalog(contentEntity.getTopCatalog());
            articleManage.setTitle(contentEntity.getTitle());
            articleManage.setStatus(0); // 待发布
            articleManage.setCreateTime(LocalDateTime.now());
            articleManage.setGenerateShtml(false); // 默认不生成shtml
            articleManage.setGenerateIndex(false); // 默认不生成索引
            
            // 获取栏目信息
            CmsCatalog catalog = catalogService.getCatalog(contentEntity.getCatalogId());
            if (catalog != null) {
                articleManage.setCategory(catalog.getName());
            }
            
            // 获取文章详情内容
            try {
                CmsArticleDetail articleDetail = articleService.dao().getById(contentEntity.getContentId());
                if (articleDetail != null) {
                    articleManage.setContent(articleDetail.getContentHtml());
                } else {
                    articleManage.setContent(contentEntity.getSummary());
                }
            } catch (Exception e) {
                log.warn("获取文章详情失败，使用摘要内容，contentId: {}", contentEntity.getContentId());
                articleManage.setContent(contentEntity.getSummary());
            }
            
            boolean saved = cmsArticleManageService.save(articleManage);
            log.info("同步文章到汇总管理表完成，contentId: {}, 保存结果: {}", contentEntity.getContentId(), saved);
            
        } catch (Exception e) {
            log.error("同步文章到汇总管理表失败，contentId: {}", 
                event.getContent().getContentEntity().getContentId(), e);
        }
    }
}
