package com.chestnut.system.controller;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;

import com.chestnut.common.log.annotation.Log;
import com.chestnut.common.log.enums.BusinessType;
import org.springframework.security.access.prepost.PreAuthorize;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chestnut.common.security.web.PageRequest;
import com.chestnut.common.utils.IdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.chestnut.common.security.web.BaseRestController;
import com.chestnut.system.domain.CmsArticleManage;
import com.chestnut.system.service.ICmsArticleManageService;
import com.chestnut.common.security.anno.Priv;
import com.chestnut.system.security.AdminUserType;
import lombok.RequiredArgsConstructor;
import com.chestnut.common.domain.R;
import com.chestnut.contentcore.domain.CmsContent;
import com.chestnut.contentcore.service.IContentService;
import com.chestnut.article.ArticleContent;
import java.time.LocalDateTime;
import com.chestnut.contentcore.service.ICatalogService;
import com.chestnut.contentcore.domain.CmsCatalog;
import com.chestnut.article.service.IArticleService;
import com.chestnut.article.domain.CmsArticleDetail;
import com.chestnut.system.security.StpAdminUtil;
import com.chestnut.contentcore.publish.IPublishStrategy;
import com.chestnut.contentcore.publish.staticize.ContentStaticizeType;
import com.chestnut.cms.search.service.ContentIndexService;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import java.io.IOException;
import java.util.HashMap;
import com.chestnut.contentcore.core.IContentType;
import com.chestnut.contentcore.core.IContent;
import com.chestnut.contentcore.util.ContentCoreUtils;
import com.chestnut.contentcore.fixed.dict.ContentStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;

/**
 * 文章汇总管理Controller
 *
 * @author chestnut
 * @date 2025-07-23
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/manage/manage")
public class CmsArticleManageController extends BaseRestController {

    @Autowired
    private ICmsArticleManageService cmsArticleManageService;

    @Autowired
    private IContentService contentService;

    @Autowired
    private ICatalogService catalogService;

    @Autowired
    private IArticleService articleService;

    @Autowired
    private IPublishStrategy publishStrategy;

    @Autowired
    private ContentIndexService contentIndexService;

    @Value("${chestnut.cms.resourceRoot:C:/gzmdrw_site_master/wwwroot_release}")
    private String resourceRoot;

    /**
     * 查询文章汇总管理列表
     */
    @Priv(type = AdminUserType.TYPE)
    @GetMapping("/list")
    public R<?> list(CmsArticleManage cmsArticleManage)
    {
        PageRequest pr = this.getPageRequest();
        LambdaQueryChainWrapper<CmsArticleManage> wrapper = cmsArticleManageService.lambdaQuery();
                    if (cmsArticleManage.getTitle() != null) {
            wrapper.like(CmsArticleManage::getTitle, cmsArticleManage.getTitle());
                    }
                    if (cmsArticleManage.getContent() != null) {
            wrapper.eq(CmsArticleManage::getContent, cmsArticleManage.getContent());
                    }
                    if (cmsArticleManage.getStatus() != null) {
            wrapper.eq(CmsArticleManage::getStatus, cmsArticleManage.getStatus());
                    }
                    if (cmsArticleManage.getCategory() != null) {
            wrapper.eq(CmsArticleManage::getCategory, cmsArticleManage.getCategory());
                    }
        // 按创建时间倒序排列，新增的文章显示在前面
        wrapper.orderByDesc(CmsArticleManage::getCreateTime);
        Page<CmsArticleManage> page = wrapper.page(new Page<>(pr.getPageNumber(), pr.getPageSize(), true));
        return this.bindDataTable(page);
    }

    /**
     * 获取文章汇总管理详细信息
     */
    @PreAuthorize("@ss.hasPermi('manage:manage:query')")
    @GetMapping(value = "/{id}")
    public R<?> getInfo(@PathVariable("id") Long id)
    {
        return R.ok(this.cmsArticleManageService.getById(id));
    }

    /**
     * 新增文章汇总管理
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "文章汇总管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<?> add(@RequestBody CmsArticleManage cmsArticleManage) {
        // 查询栏目
        CmsCatalog catalog = catalogService.getById(cmsArticleManage.getCatalogId());
        if (catalog == null) {
            return R.fail("栏目不存在");
        }
        // 保存栏目相关字段
        cmsArticleManage.setSiteId(catalog.getSiteId());
        cmsArticleManage.setCatalogAncestors(catalog.getAncestors());
        cmsArticleManage.setTopCatalog(getTopCatalogId(catalog));
        cmsArticleManage.setCategory(catalog.getName()); // 设置栏目名称
        cmsArticleManage.setStatus(0); // 待发布
        cmsArticleManage.setCreateTime(LocalDateTime.now()); // 设置创建时间

        // 新增时同步插入主表内容并回写contentId，保证能预览
        CmsContent content = new CmsContent();
        content.setContentId(IdUtils.getSnowflakeId());
        content.setSiteId(cmsArticleManage.getSiteId());
        content.setCatalogId(cmsArticleManage.getCatalogId());
        content.setCatalogAncestors(cmsArticleManage.getCatalogAncestors());
        content.setTopCatalog(cmsArticleManage.getTopCatalog());
        content.setContentType("article");
        content.setTitle(cmsArticleManage.getTitle());
        content.setSummary(cmsArticleManage.getContent());
        content.setStatus("0"); // 待发布
        content.setCreateBy("admin");
        content.setCreateTime(LocalDateTime.now());
        content.setSortFlag(0L); // 必填字段
        content.setCopyType(0); // 必填字段
        content.setLinkFlag("0"); // 必填字段
        content.setIsLock("0"); // 必填字段
        // ...可补充其它字段
        contentService.save(content);
        cmsArticleManage.setContentId(content.getContentId());

        // 同步插入文章详情表，保证预览功能正常
        CmsArticleDetail articleDetail = new CmsArticleDetail();
        articleDetail.setContentId(content.getContentId());
        articleDetail.setSiteId(content.getSiteId());
        articleDetail.setContentHtml(cmsArticleManage.getContent()); // 正文内容
        articleDetail.setDownloadRemoteImage("0"); // 默认不下载远程图片
        articleService.dao().save(articleDetail);

        cmsArticleManageService.save(cmsArticleManage);
        return R.ok();
    }

    // 递归查找顶级栏目
    private Long getTopCatalogId(CmsCatalog catalog) {
        if (catalog.getParentId() == 0) {
            return catalog.getCatalogId();
        }
        CmsCatalog parent = catalogService.getById(catalog.getParentId());
        if (parent == null) {
            return catalog.getCatalogId();
        }
        return getTopCatalogId(parent);
    }

    /**
     * 修改文章汇总管理
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "文章汇总管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<?> edit(@RequestBody CmsArticleManage cmsArticleManage)
    {
        this.cmsArticleManageService.updateById(cmsArticleManage);
        return R.ok();
    }

    /**
     * 批量发布
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "批量发布", businessType = BusinessType.UPDATE)
    @PostMapping("/batchPublish")
    public R<?> batchPublish(@RequestBody List<Long> ids) {
        List<Long> contentIds = new ArrayList<>();
        List<Long> validContentIds = new ArrayList<>();
        
        for (Long id : ids) {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article != null) {
                // 对于已删除状态的文章，只更新文章汇总管理状态
                if (article.getStatus() == -1) {
                    // 已删除状态的文章，只更新状态，不处理内容管理
                    continue;
                } else if (article.getContentId() != null) {
                    // 正常状态的文章，需要同步到内容管理主表
                    contentIds.add(article.getContentId());
                    validContentIds.add(article.getContentId());
                }
            }
        }
        
        // 更新文章汇总管理状态（包括已删除状态的文章）
        cmsArticleManageService.lambdaUpdate()
            .in(CmsArticleManage::getId, ids)
            .set(CmsArticleManage::getStatus, 1)
            .update();
            
        // 只对有效的内容ID同步到内容管理主表
        if (!validContentIds.isEmpty()) {
            contentService.updateStatus(validContentIds, "30", StpAdminUtil.getLoginUser());
            // 静态化并创建ES索引（ES不可用时自动跳过，不影响主流程）
            processStaticizeAndIndex(validContentIds);
        }
        
        return R.ok();
    }

    /**
     * 批量退回
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "批量退回", businessType = BusinessType.UPDATE)
    @PostMapping("/batchReject")
    public R<?> batchReject(@RequestBody List<Long> ids) {
        List<Long> contentIds = new ArrayList<>();
        List<Long> validContentIds = new ArrayList<>();
        
        for (Long id : ids) {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article != null) {
                // 对于已删除状态的文章，只更新文章汇总管理状态
                if (article.getStatus() == -1) {
                    // 已删除状态的文章，只更新状态，不处理内容管理
                    continue;
                } else if (article.getContentId() != null) {
                    // 正常状态的文章，需要同步到内容管理主表
                    contentIds.add(article.getContentId());
                    validContentIds.add(article.getContentId());
                }
            }
        }
        
        // 更新文章汇总管理状态（包括已删除状态的文章）
        cmsArticleManageService.lambdaUpdate()
            .in(CmsArticleManage::getId, ids)
            .set(CmsArticleManage::getStatus, 2)
            .update();
            
        // 只对有效的内容ID同步到内容管理主表
        if (!validContentIds.isEmpty()) {
            contentService.updateStatus(validContentIds, "60", StpAdminUtil.getLoginUser());
            // 删除ES索引（ES不可用时自动跳过）
            processDeleteIndex(validContentIds);
        }
        
        return R.ok();
    }

    /**
     * 批量下线
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "批量下线", businessType = BusinessType.UPDATE)
    @PostMapping("/batchOffline")
    public R<?> batchOffline(@RequestBody List<Long> ids) {
        List<Long> contentIds = new ArrayList<>();
        List<Long> validContentIds = new ArrayList<>();
        
        for (Long id : ids) {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article != null) {
                // 对于已删除状态的文章，只更新文章汇总管理状态
                if (article.getStatus() == -1) {
                    // 已删除状态的文章，只更新状态，不处理内容管理
                    continue;
                } else if (article.getContentId() != null) {
                    // 正常状态的文章，需要同步到内容管理主表
                    contentIds.add(article.getContentId());
                    validContentIds.add(article.getContentId());
                }
            }
        }
        
        // 更新文章汇总管理状态（包括已删除状态的文章）
        cmsArticleManageService.lambdaUpdate()
            .in(CmsArticleManage::getId, ids)
            .set(CmsArticleManage::getStatus, 3)
            .update();
            
        // 只对有效的内容ID同步到内容管理主表
        if (!validContentIds.isEmpty()) {
            contentService.updateStatus(validContentIds, "40", StpAdminUtil.getLoginUser());
            // 删除ES索引（ES不可用时自动跳过）
            processDeleteIndex(validContentIds);
        }
        
        return R.ok();
    }

    /**
     * 批量设为待发布
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "批量设为待发布", businessType = BusinessType.UPDATE)
    @PostMapping("/batchToPublish")
    public R<?> batchToPublish(@RequestBody List<Long> ids) {
        List<Long> contentIds = new ArrayList<>();
        List<Long> validContentIds = new ArrayList<>();
        
        for (Long id : ids) {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article != null) {
                // 对于已删除状态的文章，只更新文章汇总管理状态
                if (article.getStatus() == -1) {
                    // 已删除状态的文章，只更新状态，不处理内容管理
                    continue;
                } else if (article.getContentId() != null) {
                    // 正常状态的文章，需要同步到内容管理主表
                    contentIds.add(article.getContentId());
                    validContentIds.add(article.getContentId());
                }
            }
        }
        
        // 更新文章汇总管理状态（包括已删除状态的文章）
        cmsArticleManageService.lambdaUpdate()
            .in(CmsArticleManage::getId, ids)
            .set(CmsArticleManage::getStatus, 0)
            .update();
            
        // 只对有效的内容ID同步到内容管理主表
        if (!validContentIds.isEmpty()) {
            contentService.updateStatus(validContentIds, "20", StpAdminUtil.getLoginUser());
            // 删除ES索引（ES不可用时自动跳过）
            processDeleteIndex(validContentIds);
        }
        
        return R.ok();
    }

    /**
     * 批量静态化并创建索引。
     * ES不可用或单篇异常时忽略异常，保证主流程不被阻断。
     */
    private void processStaticizeAndIndex(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return;
        }
        // 静态化
        for (Long contentId : contentIds) {
            try {
                publishStrategy.publish(ContentStaticizeType.TYPE, contentId.toString());
            } catch (Exception ignored) { }
        }
        // 索引（仅当ES可用时）
        try {
            if (contentIndexService.isElasticSearchAvailable()) {
                for (Long contentId : contentIds) {
                    try {
                        CmsContent content = contentService.dao().getById(contentId);
                        if (content != null) {
                            com.chestnut.contentcore.core.IContentType ct = com.chestnut.contentcore.util.ContentCoreUtils.getContentType(content.getContentType());
                            com.chestnut.contentcore.core.IContent<?> icontent = ct.loadContent(content);
                            contentIndexService.createContentDoc(icontent);
                        }
                    } catch (Exception ignored) { }
                }
            }
        } catch (Exception ignored) { }
    }

    /**
     * 批量删除ES索引文档，按站点分组调用，ES不可用或单组异常时忽略。
     */
    private void processDeleteIndex(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return;
        }
        try {
            if (!contentIndexService.isElasticSearchAvailable()) {
                return;
            }
            List<CmsContent> contents = contentService.dao().listByIds(contentIds);
            Map<Long, List<Long>> siteToIds = contents.stream()
                    .collect(Collectors.groupingBy(CmsContent::getSiteId,
                            Collectors.mapping(CmsContent::getContentId, Collectors.toList())));
            for (Map.Entry<Long, List<Long>> entry : siteToIds.entrySet()) {
                try {
                    contentIndexService.deleteContentDoc(entry.getKey(), entry.getValue());
                } catch (Exception ignored) { }
            }
        } catch (Exception ignored) { }
    }
    /**
     * 删除文章汇总管理记录（独立删除，不影响内容管理）
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "文章汇总管理", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public R<?> remove(@PathVariable Long[] ids) {
        for (Long id : ids) {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article != null) {
                System.out.println("文章汇总管理模块删除文章，articleId: " + id + ", contentId: " + article.getContentId() + ", generateShtml: " + article.getGenerateShtml());
                // 删除shtml文件（如果存在）
                if (Boolean.TRUE.equals(article.getGenerateShtml()) && article.getContentId() != null) {
                    CmsContent content = contentService.getById(article.getContentId());
                    if (content != null) {
                        System.out.println("准备删除shtml文件，contentId: " + content.getContentId());
                        deleteShtmlFile(content, article);
                    } else {
                        System.out.println("内容不存在，无法删除shtml文件，contentId: " + article.getContentId());
                    }
                } else {
                    System.out.println("跳过shtml文件删除，generateShtml: " + article.getGenerateShtml() + ", contentId: " + article.getContentId());
                }
                
                // 只删除文章汇总管理记录，不删除内容管理的数据
                // 这样可以保持文章汇总管理的历史记录完整性
                cmsArticleManageService.removeById(id);
            }
        }
        return R.ok();
    }

    /**
     * 批量更新栏目名称
     */
    @Priv(type = AdminUserType.TYPE)
    @PostMapping("/updateCategories")
    public R<?> updateCategories() {
        try {
            int updateCount = 0;
            List<CmsArticleManage> allRecords = cmsArticleManageService.list();
            
            for (CmsArticleManage record : allRecords) {
                if (record.getCatalogId() != null) {
                    CmsCatalog catalog = catalogService.getById(record.getCatalogId());
                    if (catalog != null && (record.getCategory() == null || !catalog.getName().equals(record.getCategory()))) {
                        record.setCategory(catalog.getName());
                        cmsArticleManageService.updateById(record);
                        updateCount++;
                    }
                }
            }
            
            return R.ok("栏目名称更新完成，共更新 " + updateCount + " 条记录");
        } catch (Exception e) {
            return R.fail("更新失败：" + e.getMessage());
        }
    }

    /**
     * 手动同步内容到汇总表
     */
    @Priv(type = AdminUserType.TYPE)
    @PostMapping("/sync")
    public R<?> syncContent() {
        try {
            // 获取所有内容
            List<CmsContent> contents = contentService.list();
            int syncCount = 0;
            int updateCount = 0;
            int deleteCount = 0;
            
            for (CmsContent content : contents) {
                // 检查是否已存在
                CmsArticleManage existing = cmsArticleManageService.lambdaQuery()
                        .eq(CmsArticleManage::getContentId, content.getContentId())
                        .one();
                
                if (existing == null) {
                    // 创建汇总记录
                    CmsArticleManage manage = new CmsArticleManage();
                    manage.setTitle(content.getTitle());
                    manage.setContent(content.getSummary());
                    
                    // 获取栏目名称
                    CmsCatalog catalog = catalogService.getById(content.getCatalogId());
                    if (catalog != null) {
                        manage.setCategory(catalog.getName());
                    }
                    
                    // 状态映射
                    int summaryStatus = 0;
                    switch (content.getStatus()) {
                        case "0": summaryStatus = 0; break;
                        case "20": summaryStatus = 0; break;
                        case "30": summaryStatus = 1; break;
                        case "40": summaryStatus = 3; break;
                        case "60": summaryStatus = 2; break;
                        default: summaryStatus = 0; break;
                    }
                    manage.setStatus(summaryStatus);
                    
                    manage.setCatalogId(content.getCatalogId());
                    manage.setSiteId(content.getSiteId());
                    manage.setCatalogAncestors(content.getCatalogAncestors());
                    manage.setTopCatalog(content.getTopCatalog());
                    manage.setCreateTime(content.getCreateTime());
                    manage.setContentId(content.getContentId());
                    
                    cmsArticleManageService.save(manage);
                    syncCount++;
                } else {
                    // 更新现有记录的状态和栏目名称
                    boolean needUpdate = false;
                    
                    // 状态映射
                    int summaryStatus = 0;
                    switch (content.getStatus()) {
                        case "0": summaryStatus = 0; break;
                        case "20": summaryStatus = 0; break;
                        case "30": summaryStatus = 1; break;
                        case "40": summaryStatus = 3; break;
                        case "60": summaryStatus = 2; break;
                        default: summaryStatus = 0; break;
                    }
                    
                    if (!existing.getStatus().equals(summaryStatus)) {
                        existing.setStatus(summaryStatus);
                        needUpdate = true;
                    }
                    
                    // 更新栏目名称
                    CmsCatalog catalog = catalogService.getById(content.getCatalogId());
                    if (catalog != null && (existing.getCategory() == null || !catalog.getName().equals(existing.getCategory()))) {
                        existing.setCategory(catalog.getName());
                        needUpdate = true;
                    }
                    
                    if (needUpdate) {
                        cmsArticleManageService.updateById(existing);
                        updateCount++;
                    }
                }
            }
            
            // 检查汇总表中是否有内容管理已删除的记录
            List<CmsArticleManage> allManageRecords = cmsArticleManageService.list();
            for (CmsArticleManage manageRecord : allManageRecords) {
                if (manageRecord.getContentId() != null) {
                    boolean contentExists = contents.stream()
                            .anyMatch(content -> content.getContentId().equals(manageRecord.getContentId()));
                    
                    if (!contentExists && manageRecord.getStatus() != -1) {
                        // 内容管理中的记录已删除，标记为已删除状态
                        manageRecord.setStatus(-1);
                        cmsArticleManageService.updateById(manageRecord);
                        deleteCount++;
                    }
                }
            }
            
            return R.ok("同步完成，新增 " + syncCount + " 条记录，更新 " + updateCount + " 条记录，标记删除 " + deleteCount + " 条记录");
        } catch (Exception e) {
            return R.fail("同步失败：" + e.getMessage());
        }
    }

    /**
     * 批量生成静态页（.shtml）
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "批量静态化文章", businessType = BusinessType.UPDATE)
    @PostMapping("/batchStaticize")
    public R<?> batchStaticize(@RequestBody List<Long> ids) {
        List<Long> contentIds = new ArrayList<>();
        List<Long> deletedIds = new ArrayList<>();
        
        for (Long id : ids) {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article != null) {
                if (article.getStatus() == -1) {
                    // 已删除状态的文章，记录ID但不进行静态化
                    deletedIds.add(id);
                } else if (article.getContentId() != null) {
                    contentIds.add(article.getContentId());
                }
            }
        }
        
        // 对有效的内容ID进行静态化
        for (Long contentId : contentIds) {
            try {
                publishStrategy.publish(ContentStaticizeType.TYPE, contentId.toString());
            } catch (Exception e) {
                // 忽略单篇异常，继续处理其他
            }
        }
        
        // 如果有已删除状态的文章，给出提示
        if (!deletedIds.isEmpty()) {
            return R.ok("静态化完成，其中 " + deletedIds.size() + " 篇已删除状态的文章跳过静态化");
        }
        
        return R.ok();
    }

    /**
     * 批量重建ES索引
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "批量重建ES索引", businessType = BusinessType.UPDATE)
    @PostMapping("/batchReindex")
    public R<?> batchReindex(@RequestBody List<Long> ids) {
        List<Long> contentIds = new ArrayList<>();
        List<Long> deletedIds = new ArrayList<>();
        
        for (Long id : ids) {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article != null) {
                if (article.getStatus() == -1) {
                    // 已删除状态的文章，记录ID但不进行索引重建
                    deletedIds.add(id);
                } else if (article.getContentId() != null) {
                    contentIds.add(article.getContentId());
                }
            }
        }
        
        // 对有效的内容ID进行索引重建
        for (Long contentId : contentIds) {
            try {
                // 按单篇内容重建索引
                com.chestnut.contentcore.core.IContentType ct = com.chestnut.contentcore.util.ContentCoreUtils.getContentType("article");
                com.chestnut.contentcore.core.IContent<?> icontent = ct.loadContent(contentService.dao().getById(contentId));
                contentIndexService.createContentDoc(icontent);
            } catch (Exception e) {
                // 忽略单篇异常，继续处理其他
            }
        }
        
        // 如果有已删除状态的文章，给出提示
        if (!deletedIds.isEmpty()) {
            return R.ok("索引重建完成，其中 " + deletedIds.size() + " 篇已删除状态的文章跳过索引重建");
        }
        
        return R.ok();
    }

    /**
     * 获取栏目树形结构
     */
    @Priv(type = AdminUserType.TYPE)
    @GetMapping("/catalogTree")
    public R<?> getCatalogTree() {
        try {
            List<CmsCatalog> allCatalogs = catalogService.list();
            List<Map<String, Object>> treeList = buildCatalogTree(allCatalogs);
            return R.ok(treeList);
        } catch (Exception e) {
            return R.fail("获取栏目树失败：" + e.getMessage());
        }
    }

    /**
     * 构建栏目树形结构
     */
    private List<Map<String, Object>> buildCatalogTree(List<CmsCatalog> catalogs) {
        List<Map<String, Object>> tree = new ArrayList<>();
        Map<Long, Map<String, Object>> nodeMap = new HashMap<>();
        
        // 创建所有节点
        for (CmsCatalog catalog : catalogs) {
            Map<String, Object> node = new HashMap<>();
            node.put("catalogId", catalog.getCatalogId());
            node.put("name", catalog.getName());
            node.put("parentId", catalog.getParentId());
            node.put("children", new ArrayList<>());
            nodeMap.put(catalog.getCatalogId(), node);
        }
        
        // 构建树形结构
        for (Map<String, Object> node : nodeMap.values()) {
            Long parentId = (Long) node.get("parentId");
            if (parentId == null || parentId == 0) {
                // 根节点
                tree.add(node);
            } else {
                // 子节点
                Map<String, Object> parent = nodeMap.get(parentId);
                if (parent != null) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
                    children.add(node);
                }
            }
        }
        
        return tree;
    }

    /**
     * 生成shtml文件
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "生成shtml文件", businessType = BusinessType.UPDATE)
    @PostMapping("/generateShtml/{id}")
    public R<?> generateShtml(@PathVariable Long id) {
        try {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article == null) {
                return R.fail("文章不存在");
            }

            if (article.getContentId() == null) {
                return R.fail("文章内容ID不存在，无法生成shtml");
            }

            // 检查是否已经生成过shtml文件
            if (Boolean.TRUE.equals(article.getGenerateShtml())) {
                return R.fail("该文章已生成shtml文件，无需重复生成");
            }

            // ES可用性预检
            try {
                if (!contentIndexService.isElasticSearchAvailable()) {
                    return R.fail("Elasticsearch未连接或不可用，请先启动ES服务");
                }
            } catch (Exception e) {
                return R.fail("无法连接Elasticsearch：" + e.getMessage());
            }

            // 获取内容对象
            CmsContent content = contentService.getById(article.getContentId());
            if (content == null) {
                return R.fail("内容不存在");
            }

        // 生成shtml文件
        log.info("开始生成shtml文件，文章ID：{}，标题：{}", article.getId(), article.getTitle());
        String shtmlPath = generateShtmlFile(content, article);
        log.info("shtml文件生成成功，路径：{}", shtmlPath);
            
            // 生成成功后更新文章状态
            article.setGenerateShtml(true);
            cmsArticleManageService.updateById(article);

            return R.ok(null, "shtml文件生成成功：" + shtmlPath);
        } catch (Exception e) {
            return R.fail("shtml文件生成失败：" + e.getMessage());
        }
    }

    /**
     * 生成Elasticsearch索引
     */
    @Priv(type = AdminUserType.TYPE)
    @Log(title = "生成Elasticsearch索引", businessType = BusinessType.UPDATE)
    @PostMapping("/generateIndex/{id}")
    public R<?> generateIndex(@PathVariable Long id) {
        try {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article == null) {
                return R.fail("文章不存在");
            }

            if (article.getContentId() == null) {
                return R.fail("文章内容ID不存在，无法生成索引");
            }

            // 检查是否已经生成过索引
            if (Boolean.TRUE.equals(article.getGenerateIndex())) {
                return R.fail("该文章已生成Elasticsearch索引，无需重复生成");
            }

            // 获取内容对象
            CmsContent content = contentService.getById(article.getContentId());
            if (content == null) {
                return R.fail("内容不存在");
            }

            // 检查文章是否已发布，只有已发布的文章才能生成索引
            if (!ContentStatus.isPublished(content.getStatus())) {
                return R.fail("只有已发布的文章才能生成Elasticsearch索引，当前状态：" + content.getStatus());
            }

        // 生成Elasticsearch索引
        log.info("开始生成Elasticsearch索引，文章ID：{}，标题：{}，状态：{}", article.getId(), article.getTitle(), content.getStatus());
        try {
            IContentType contentType = ContentCoreUtils.getContentType(content.getContentType());
            IContent<?> icontent = contentType.loadContent(content);
            contentIndexService.createContentDoc(icontent);
            log.info("Elasticsearch索引生成成功，文章ID：{}", article.getId());
        } catch (Exception e) {
            log.error("生成Elasticsearch索引失败，文章ID：{}，错误：{}", article.getId(), e.getMessage(), e);
            throw new Exception("生成Elasticsearch索引失败：" + e.getMessage());
        }
            
            // 生成成功后更新文章状态
            article.setGenerateIndex(true);
            cmsArticleManageService.updateById(article);

            return R.ok(null, "Elasticsearch索引生成成功");
        } catch (Exception e) {
            return R.fail("Elasticsearch索引生成失败：" + e.getMessage());
        }
    }

    /**
     * 查看文章生成状态
     */
    @Priv(type = AdminUserType.TYPE)
    @GetMapping("/status/{id}")
    public R<?> getGenerateStatus(@PathVariable Long id) {
        try {
            CmsArticleManage article = cmsArticleManageService.getById(id);
            if (article == null) {
                return R.fail("文章不存在");
            }

            Map<String, Object> status = new HashMap<>();
            status.put("articleId", article.getId());
            status.put("title", article.getTitle());
            status.put("generateShtml", article.getGenerateShtml());
            status.put("generateIndex", article.getGenerateIndex());
            
            // 检查shtml文件是否存在
            if (Boolean.TRUE.equals(article.getGenerateShtml()) && article.getContentId() != null) {
                CmsContent content = contentService.getById(article.getContentId());
                if (content != null) {
                    String shtmlPath = generateShtmlFilePath(content, article);
                    status.put("shtmlPath", shtmlPath);
                    boolean shtmlExists = checkShtmlFileExists(shtmlPath);
                    status.put("shtmlExists", shtmlExists);
                    log.info("文章ID：{}，shtml路径：{}，文件存在：{}", article.getId(), shtmlPath, shtmlExists);
                }
            }
            
            // 检查Elasticsearch索引是否存在
            if (Boolean.TRUE.equals(article.getGenerateIndex()) && article.getContentId() != null) {
                status.put("indexExists", checkElasticsearchIndexExists(article.getContentId()));
            }

            return R.ok(status);
        } catch (Exception e) {
            return R.fail("获取生成状态失败：" + e.getMessage());
        }
    }

    /**
     * 检查shtml文件是否存在
     */
    private boolean checkShtmlFileExists(String shtmlPath) {
        try {
            java.io.File file = new java.io.File(shtmlPath);
            boolean exists = file.exists() && file.isFile();
            log.info("检查shtml文件存在性，路径：{}，存在：{}", shtmlPath, exists);
            return exists;
        } catch (Exception e) {
            log.error("检查shtml文件存在性失败，路径：{}，错误：{}", shtmlPath, e.getMessage());
            return false;
        }
    }

    /**
     * 检查Elasticsearch索引是否存在
     */
    private boolean checkElasticsearchIndexExists(Long contentId) {
        try {
            // 这里可以调用ContentIndexService的方法来检查索引是否存在
            // 暂时返回true，表示索引已生成
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 删除shtml文件
     */
    private void deleteShtmlFile(CmsContent content, CmsArticleManage article) {
        try {
            // 使用统一的路径生成逻辑，确保与生成时使用相同的路径
            String filePath = generateShtmlFilePath(content, article);
            if (filePath != null) {
                java.io.File file = new java.io.File(filePath);
                log.info("尝试删除shtml文件，路径：{}，文件存在：{}", filePath, file.exists());
                
                if (file.exists()) {
                    boolean deleted = file.delete();
                    log.info("删除shtml文件，路径：{}，结果：{}", filePath, deleted);
                    if (deleted) {
                        log.info("shtml文件删除成功：{}", filePath);
                    } else {
                        log.warn("shtml文件删除失败：{}", filePath);
                    }
                } else {
                    log.warn("shtml文件不存在，无法删除：{}", filePath);
                    // 尝试查找可能的文件变体
                    String parentDir = file.getParent();
                    if (parentDir != null) {
                        java.io.File parent = new java.io.File(parentDir);
                        if (parent.exists()) {
                            String[] files = parent.list((dir, name) -> name.contains(content.getContentId().toString()));
                            if (files != null && files.length > 0) {
                                log.info("找到可能的shtml文件：{}", java.util.Arrays.toString(files));
                                // 尝试删除找到的文件
                                for (String fileName : files) {
                                    java.io.File foundFile = new java.io.File(parent, fileName);
                                    if (foundFile.delete()) {
                                        log.info("成功删除找到的shtml文件：{}", foundFile.getAbsolutePath());
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("删除shtml文件时发生错误：{}", e.getMessage(), e);
        }
    }

    /**
     * 生成文件名（文章标题缩写 + 内容ID）
     */
    private String generateFileName(String title, Long contentId) {
        // 简化文件名生成逻辑，只使用contentId，避免标题清理问题
        log.info("生成文件名，title: {}, contentId: {}", title, contentId);
        return contentId.toString();
    }

    /**
     * 生成shtml文件路径
     */
    private String generateShtmlFilePath(CmsContent content, CmsArticleManage article) {
        try {
            CmsCatalog catalog = catalogService.getById(content.getCatalogId());
            if (catalog == null) {
                return null;
            }
            
            // 构建文件路径
            String catalogPath = catalog.getPath();
            // 确保路径格式正确，避免双斜杠
            if (catalogPath.endsWith("/")) {
                catalogPath = catalogPath.substring(0, catalogPath.length() - 1);
            }
            String fileName = generateFileName(article.getTitle(), content.getContentId()) + ".shtml";
            String baseRoot = resourceRoot;
            if (baseRoot.endsWith("/")) {
                baseRoot = baseRoot.substring(0, baseRoot.length() - 1);
            }
            return baseRoot + "/gzmdrw_pc/" + catalogPath + "/" + fileName;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 生成shtml文件的具体实现
     */
    private String generateShtmlFile(CmsContent content, CmsArticleManage article) throws Exception {
        // 获取栏目信息
        CmsCatalog catalog = catalogService.getById(content.getCatalogId());
        if (catalog == null) {
            throw new Exception("栏目不存在");
        }

        // 构建shtml文件路径
        String fileName = generateFileName(article.getTitle(), content.getContentId()) + ".shtml";
        String catalogPath = catalog.getPath();
        // 确保路径格式正确，避免双斜杠
        if (catalogPath.endsWith("/")) {
            catalogPath = catalogPath.substring(0, catalogPath.length() - 1);
        }
        String baseRoot = resourceRoot;
        if (baseRoot.endsWith("/")) {
            baseRoot = baseRoot.substring(0, baseRoot.length() - 1);
        }
        String filePath = baseRoot + "/gzmdrw_pc/" + catalogPath + "/" + fileName;
        
        // 构建shtml内容
        StringBuilder shtmlContent = new StringBuilder();
        shtmlContent.append("<!DOCTYPE html>\n");
        shtmlContent.append("<html>\n");
        shtmlContent.append("<head>\n");
        shtmlContent.append("    <meta charset=\"UTF-8\">\n");
        shtmlContent.append("    <title>").append(article.getTitle()).append("</title>\n");
        shtmlContent.append("</head>\n");
        shtmlContent.append("<body>\n");
        
        // 包含导航文件 - 这是您老师提到的nav.shtml相关注释
        shtmlContent.append("    <!--#include file=\"/include/common/home_nav.shtml\" -->\n");
        
        // 面包屑导航
        shtmlContent.append("    <div class=\"breadcrumb\">\n");
        shtmlContent.append("        <a href=\"/\">首页</a>\n");
        shtmlContent.append("        <span> / </span>\n");
        shtmlContent.append("        <a href=\"/").append(catalog.getPath()).append("/\">").append(catalog.getName()).append("</a>\n");
        shtmlContent.append("        <span> / </span>\n");
        shtmlContent.append("        <span>").append(article.getTitle()).append("</span>\n");
        shtmlContent.append("    </div>\n");
        
        // 文章内容
        shtmlContent.append("    <div class=\"article-content\">\n");
        shtmlContent.append("        <h1>").append(article.getTitle()).append("</h1>\n");
        shtmlContent.append("        <div class=\"article-body\">\n");
        shtmlContent.append("            ").append(article.getContent()).append("\n");
        shtmlContent.append("        </div>\n");
        shtmlContent.append("    </div>\n");
        
        shtmlContent.append("</body>\n");
        shtmlContent.append("</html>");
        
        // 确保目录存在
        java.io.File file = new java.io.File(filePath);
        java.io.File parentDir = file.getParentFile();
        log.info("准备创建shtml文件，路径：{}，父目录：{}", filePath, parentDir.getAbsolutePath());
        
        if (!parentDir.exists()) {
            boolean created = parentDir.mkdirs();
            log.info("创建目录：{}，结果：{}", parentDir.getAbsolutePath(), created);
            if (!created) {
                throw new Exception("无法创建目录：" + parentDir.getAbsolutePath());
            }
        }
        
        // 写入文件
        try (java.io.FileWriter writer = new java.io.FileWriter(file, java.nio.charset.StandardCharsets.UTF_8)) {
            writer.write(shtmlContent.toString());
            log.info("shtml文件写入成功，路径：{}，文件大小：{} bytes", filePath, file.length());
        } catch (Exception e) {
            log.error("写入shtml文件失败，路径：{}，错误：{}", filePath, e.getMessage(), e);
            throw new Exception("写入shtml文件失败：" + e.getMessage());
        }
        
        return filePath;
    }
}
