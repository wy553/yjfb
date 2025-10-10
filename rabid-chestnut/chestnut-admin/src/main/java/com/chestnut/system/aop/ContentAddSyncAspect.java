package com.chestnut.system.aop;

import com.chestnut.contentcore.domain.CmsContent;
import com.chestnut.contentcore.service.impl.ContentServiceImpl;
import com.chestnut.system.domain.CmsArticleManage;
import com.chestnut.system.service.ICmsArticleManageService;
import com.chestnut.article.service.IArticleService;
import com.chestnut.article.domain.CmsArticleDetail;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.List;

/**
 * 文章新增自动同步到文章汇总管理AOP切面
 */
@Aspect
@Component
public class ContentAddSyncAspect {

    @Autowired
    private ICmsArticleManageService cmsArticleManageService;

    @Autowired
    private IArticleService articleService;

    // 拦截内容新增
    @Pointcut("execution(* com.chestnut.contentcore.service.impl.ContentServiceImpl.addContent0(..))")
    public void addContentPointcut() {}

    // 拦截内容下线
    @Pointcut("execution(* com.chestnut.contentcore.service.impl.ContentServiceImpl.offline(..))")
    public void offlinePointcut() {}

    // 拦截内容发布
    @Pointcut("execution(* com.chestnut.contentcore.service.impl.ContentServiceImpl.toPublish(..))")
    public void toPublishPointcut() {}

    @AfterReturning(pointcut = "addContentPointcut()")
    public void afterAddContent(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args.length > 0 && args[0] instanceof com.chestnut.contentcore.core.IContent) {
            com.chestnut.contentcore.core.IContent<?> contentObj = (com.chestnut.contentcore.core.IContent<?>) args[0];
            CmsContent content = contentObj.getContentEntity();
            if (content == null) return;
            
            // 检查是否已存在相同记录
            boolean exists = cmsArticleManageService.lambdaQuery()
                    .eq(CmsArticleManage::getContentId, content.getContentId())
                    .exists();
            if (exists) return;
            
            CmsArticleManage manage = new CmsArticleManage();
            manage.setTitle(content.getTitle());
            
            // 保证内容同步一致 - 从文章详情表获取contentHtml
            String mainContent = content.getSummary(); // 默认用summary
            try {
                CmsArticleDetail articleDetail = articleService.dao().getById(content.getContentId());
                if (articleDetail != null && articleDetail.getContentHtml() != null) {
                    mainContent = articleDetail.getContentHtml(); // 优先用contentHtml
                }
            } catch (Exception e) {
                // 如果获取失败，继续用summary
            }
            manage.setContent(mainContent);
            
            // 状态映射：内容管理主表状态 -> 汇总表状态
            int summaryStatus = 0; // 默认待发布
            switch (content.getStatus()) {
                case "0": summaryStatus = 0; break; // 草稿 -> 待发布
                case "20": summaryStatus = 0; break; // 待发布 -> 待发布
                case "30": summaryStatus = 1; break; // 已发布 -> 已发布
                case "40": summaryStatus = 3; break; // 已下线 -> 已下线
                case "60": summaryStatus = 2; break; // 重新编辑 -> 已退回
                default: summaryStatus = 0; break; // 默认待发布
            }
            manage.setStatus(summaryStatus);
            
            manage.setCatalogId(content.getCatalogId());
            manage.setSiteId(content.getSiteId());
            manage.setCatalogAncestors(content.getCatalogAncestors());
            manage.setTopCatalog(content.getTopCatalog());
            manage.setCreateTime(content.getCreateTime());
            manage.setContentId(content.getContentId());
            
            cmsArticleManageService.save(manage);
        }
    }

    // 内容下线时同步汇总表状态为3（已下线）
    @AfterReturning(pointcut = "offlinePointcut()", returning = "result")
    public void afterOffline(JoinPoint joinPoint, Object result) {
        Object[] args = joinPoint.getArgs();
        if (args.length > 0 && args[0] instanceof List) {
            List<Long> contentIds = (List<Long>) args[0];
            if (contentIds != null && !contentIds.isEmpty()) {
                for (Long contentId : contentIds) {
                    cmsArticleManageService.lambdaUpdate()
                        .eq(CmsArticleManage::getContentId, contentId)
                        .set(CmsArticleManage::getStatus, 3) // 3-已下线
                        .update();
                }
            }
        }
    }

    // 内容发布时同步汇总表状态为1（已发布）
    @AfterReturning(pointcut = "toPublishPointcut()", returning = "result")
    public void afterToPublish(JoinPoint joinPoint, Object result) {
        Object[] args = joinPoint.getArgs();
        if (args.length > 0 && args[0] instanceof List) {
            List<Long> contentIds = (List<Long>) args[0];
            if (contentIds != null && !contentIds.isEmpty()) {
                for (Long contentId : contentIds) {
                    cmsArticleManageService.lambdaUpdate()
                        .eq(CmsArticleManage::getContentId, contentId)
                        .set(CmsArticleManage::getStatus, 1) // 1-已发布
                        .update();
                }
            }
        }
    }
} 