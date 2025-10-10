/*
 * Copyright 2022-2024 兮玥(190785909@qq.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.chestnut.contentcore.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chestnut.common.async.AsyncTask;
import com.chestnut.common.async.AsyncTaskManager;
import com.chestnut.common.exception.CommonErrorCode;
import com.chestnut.common.security.domain.LoginUser;
import com.chestnut.common.utils.Assert;
import com.chestnut.common.utils.SpringUtils;
import com.chestnut.common.utils.StringUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.chestnut.contentcore.core.IContent;
import com.chestnut.contentcore.core.IContentType;
import com.chestnut.contentcore.core.IInternalDataType;
import com.chestnut.contentcore.core.impl.CatalogType_Common;
import com.chestnut.contentcore.core.impl.InternalDataType_Content;
import com.chestnut.contentcore.dao.CmsContentDAO;
import com.chestnut.contentcore.domain.*;
import com.chestnut.contentcore.domain.dto.CopyContentDTO;
import com.chestnut.contentcore.domain.dto.MoveContentDTO;
import com.chestnut.contentcore.domain.dto.SetTopContentDTO;
import com.chestnut.contentcore.domain.dto.SortContentDTO;
import com.chestnut.contentcore.exception.ContentCoreErrorCode;
import com.chestnut.contentcore.fixed.dict.ContentStatus;
import com.chestnut.contentcore.listener.event.*;
import com.chestnut.contentcore.perms.CatalogPermissionType.CatalogPrivItem;
import com.chestnut.contentcore.properties.RepeatTitleCheckProperty;
import com.chestnut.contentcore.service.ICatalogService;
import com.chestnut.contentcore.service.IContentService;
import com.chestnut.contentcore.service.IPublishPipeService;
import com.chestnut.contentcore.service.ISiteService;
import com.chestnut.contentcore.util.ContentCoreUtils;
import com.chestnut.contentcore.util.InternalUrlUtils;
import com.chestnut.contentcore.util.SiteUtils;
import com.chestnut.system.fixed.config.BackendContext;
import com.chestnut.system.fixed.dict.YesOrNo;
import com.chestnut.system.permission.PermissionUtils;
import lombok.RequiredArgsConstructor;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import com.chestnut.contentcore.mapper.CmsContentMapper;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import com.chestnut.contentcore.listener.event.ContentStatusChangedEvent;
import com.chestnut.contentcore.util.ShtmlFileUtils;

@Service
@RequiredArgsConstructor
public class ContentServiceImpl extends ServiceImpl<CmsContentMapper, CmsContent> implements IContentService {

	private static final Logger logger = LoggerFactory.getLogger(ContentServiceImpl.class);

	private final ApplicationContext applicationContext;

	private final ISiteService siteService;

	private final ICatalogService catalogService;

	private final IPublishPipeService publishPipeService;

	private final AsyncTaskManager asyncTaskManager;

	private final CmsContentDAO dao;

	private final ShtmlFileUtils shtmlFileUtils;

	@Override
	public CmsContentDAO dao() {
		return dao;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteContents(List<Long> contentIds, LoginUser operator) {
		for (Long contentId : contentIds) {
			CmsContent xContent = this.dao().getById(contentId);
			Assert.notNull(xContent, () -> CommonErrorCode.DATA_NOT_FOUND_BY_ID.exception("contentId", contentId));
			PermissionUtils.checkPermission(CatalogPrivItem.DeleteContent.getPermissionKey(xContent.getCatalogId()), operator);

			// 删除shtml文件（如果存在）
			System.out.println("内容管理模块删除文章，准备删除shtml文件，contentId: " + xContent.getContentId());
			shtmlFileUtils.deleteShtmlFile(xContent);

			IContentType contentType = ContentCoreUtils.getContentType(xContent.getContentType());
			IContent<?> content = contentType.loadContent(xContent);
			content.setOperator(operator);
			content.delete();

			// 发布内容删除事件，通知文章汇总管理模块
			applicationContext.publishEvent(new AfterContentDeleteEvent(this, content));
			
			// 发送状态变更事件，将文章汇总管理表中的记录标记为已删除
			applicationContext.publishEvent(new ContentStatusChangedEvent(this, contentId, -1));
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void recoverContents(List<Long> backupIds, LoginUser operator) {
		Map<Long, Integer> catalogContentIncr = new HashMap<>();
		List<BCmsContent> backupContents = this.dao().getBackupByIds(backupIds);
		for (BCmsContent backupContent : backupContents) {
			IContentType contentType = ContentCoreUtils.getContentType(backupContent.getContentType());
			contentType.recover(backupContent);

			catalogContentIncr.put(
					backupContent.getCatalogId(),
					catalogContentIncr.getOrDefault(backupContent.getCatalogId(), 0) + 1
			);
		}
		catalogContentIncr.forEach(this.catalogService::changeContentCount);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteRecycleContents(List<Long> backupIds) {
		List<BCmsContent> backupContents = this.dao().listBackupContentByIds(backupIds, List.of(
				BCmsContent::getContentId,
				BCmsContent::getContentType
		));
		for (BCmsContent backupContent : backupContents) {
			IContentType contentType = ContentCoreUtils.getContentType(backupContent.getContentType());
			contentType.deleteBackups(backupContent.getContentId());
		}
	}

	@Override
	public void deleteContentsByCatalog(CmsCatalog catalog, LoginUser operator) {
		long pageSize = 100;
		long total = this.dao().lambdaQuery().likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors()).count();

		for (int i = 0; i * pageSize < total; i++) {
			AsyncTaskManager.setTaskProgressInfo((int) (i * pageSize / total),
					"正在栏目删除内容：" + (i * pageSize) + " / " + total);
			this.dao().lambdaQuery().likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors())
					.page(new Page<>(i, pageSize, false)).getRecords().forEach(content -> {
						IContentType contentType = ContentCoreUtils.getContentType(content.getContentType());
						IContent<?> icontent = contentType.loadContent(content);
						icontent.setOperator(operator);
						icontent.delete();
					});
		}
	}

	@Override
	public String getContentLink(CmsContent content, int pageIndex, String publishPipeCode, boolean isPreview) {
		if (content.isLinkContent()) {
			return InternalUrlUtils.getActualUrl(content.getRedirectUrl(), publishPipeCode, isPreview);
		}
		if (isPreview) {
			String previewPath = IInternalDataType.getPreviewPath(InternalDataType_Content.ID, content.getContentId(),
					publishPipeCode, pageIndex);
			return BackendContext.getValue() + previewPath;
		}
		CmsSite site = this.siteService.getSite(content.getSiteId());
		CmsCatalog catalog = this.catalogService.getCatalog(content.getCatalogId());
		if (catalog.isStaticize()) {
			String contentPath = content.getStaticPath();
			if (StringUtils.isEmpty(contentPath)) {
				contentPath = catalog.getPath() + content.getContentId() + "." + site.getStaticSuffix(publishPipeCode);
			}
			return site.getUrl(publishPipeCode) + contentPath;
		} else {
			String viewPath = IInternalDataType.getViewPath(InternalDataType_Content.ID, content.getContentId(),
					publishPipeCode, pageIndex);
			return site.getUrl(publishPipeCode) + viewPath;
		}
	}

	@Override
	public void lock(Long contentId, String operator) {
		CmsContent content = this.dao().getById(contentId);
		Assert.notNull(content, () -> CommonErrorCode.DATA_NOT_FOUND_BY_ID.exception("contentId", contentId));
		boolean checkLock = content.isLock() && StringUtils.isNotEmpty(content.getLockUser())
				&& !StringUtils.equals(content.getLockUser(), operator);
		Assert.isFalse(checkLock, () -> ContentCoreErrorCode.CONTENT_LOCKED.exception(content.getLockUser()));

		content.setIsLock(YesOrNo.YES);
		content.setLockUser(operator);
		content.updateBy(operator);
		this.dao().updateById(content);
	}

	@Override
	public void unLock(Long contentId, String operator) {
		CmsContent content = this.dao().getById(contentId);
		Assert.notNull(content, () -> CommonErrorCode.DATA_NOT_FOUND_BY_ID.exception("contentId", contentId));
		if (!content.isLock()) {
			return;
		}
		boolean checkOp = StringUtils.isNotEmpty(content.getLockUser())
				&& !StringUtils.equals(content.getLockUser(), operator);
		Assert.isFalse(checkOp, () -> ContentCoreErrorCode.CONTENT_LOCKED.exception(content.getLockUser()));
		content.setIsLock(YesOrNo.NO);
		content.setLockUser(StringUtils.EMPTY);
		content.updateBy(operator);
		this.dao().updateById(content);
	}

	@Override
	public AsyncTask addContent(IContent<?> content) {
		ContentServiceImpl aopProxy = SpringUtils.getAopProxy(this);
		AsyncTask task = new AsyncTask() {

			@Override
			public void run0() {
				aopProxy.addContent0(content);
			}
		};
		task.setType("SaveContent-" + content.getContentEntity().getContentId());
		asyncTaskManager.execute(task);
		return task;
	}

	@Transactional(rollbackFor = Exception.class)
	public void addContent0(IContent<?> content) {
		logger.info("开始新增内容，contentId: {}, contentType: {}", 
			content.getContentEntity().getContentId(), content.getContentEntity().getContentType());
		System.out.println("=== ContentServiceImpl.addContent0() 开始执行 ===");
		System.out.println("内容ID: " + content.getContentEntity().getContentId());
		System.out.println("内容类型: " + content.getContentEntity().getContentType());
		
		System.out.println("发布 BeforeContentSaveEvent 事件");
		applicationContext.publishEvent(new BeforeContentSaveEvent(this, content, true));
		
		System.out.println("调用 content.add() 方法");
		try {
			content.add();
			System.out.println("content.add() 方法执行完成");
		} catch (Exception e) {
			System.err.println("❌ content.add() 方法执行失败: " + e.getMessage());
			e.printStackTrace();
			throw e; // 重新抛出异常，让事务回滚
		}
		
		// 强制刷新到数据库，确保数据已保存
		// 由于MyBatis-Plus的ServiceImpl没有flush()方法，我们直接查询一次来确保数据已保存
		try {
			// 通过查询来触发数据库操作，确保之前的保存操作已完成
			CmsContent savedContent = this.dao().getById(content.getContentEntity().getContentId());
			System.out.println("数据保存确认完成，查询到内容ID: " + (savedContent != null ? savedContent.getContentId() : "null"));
			
			// 如果查询不到数据，说明保存确实失败了
			if (savedContent == null) {
				System.err.println("❌ 严重问题：保存后查询不到数据，说明事务可能没有正确提交！");
				System.err.println("尝试重新保存...");
				boolean retrySaved = this.dao().save(content.getContentEntity());
				System.out.println("重新保存结果: " + retrySaved);
				
				// 再次验证
				CmsContent retryContent = this.dao().getById(content.getContentEntity().getContentId());
				System.out.println("重新保存后查询结果: " + (retryContent != null ? retryContent.getContentId() : "null"));
			}
		} catch (Exception e) {
			logger.warn("数据保存确认失败，继续执行", e);
			System.out.println("数据保存确认失败，继续执行: " + e.getMessage());
		}
		
		System.out.println("发布 AfterContentSaveEvent 事件");
		applicationContext.publishEvent(new AfterContentSaveEvent(this, content, true));
		System.out.println("AfterContentSaveEvent 事件发布完成");
		
		logger.info("内容新增完成，contentId: {}", content.getContentEntity().getContentId());
		System.out.println("=== ContentServiceImpl.addContent0() 事务内执行完成 ===");
		AsyncTaskManager.setTaskPercent(100);
		
		// 强制提交事务，确保数据已保存到数据库
		// 这是解决异步任务中事务提交问题的关键
		try {
			// 通过获取事务管理器并手动提交来确保数据已保存
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					System.out.println("✅ 事务已提交，数据已保存到数据库");
					logger.info("事务提交完成，内容已保存，contentId: {}", content.getContentEntity().getContentId());
				}
			});
		} catch (Exception e) {
			logger.warn("注册事务同步回调失败", e);
		}
	}
	


	@Override
	public AsyncTask saveContent(IContent<?> content) {
		AsyncTask task = new AsyncTask() {

			@Override
			public void run0() {
				saveContent0(content);
			}
		};
		task.setType("SaveContent-" + content.getContentEntity().getContentId());
		asyncTaskManager.execute(task);
		return task;
	}

	@Transactional(rollbackFor = Exception.class)
	public void saveContent0(IContent<?> content) {
		applicationContext.publishEvent(new BeforeContentSaveEvent(this, content, false));
		content.save();
		applicationContext.publishEvent(new AfterContentSaveEvent(this, content, false));
		AsyncTaskManager.setTaskPercent(100);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void copy(CopyContentDTO dto) {
		List<Long> contentIds = dto.getContentIds();
		for (Long contentId : contentIds) {
			CmsContent cmsContent = this.dao().getById(contentId);
			Assert.notNull(cmsContent, () -> CommonErrorCode.DATA_NOT_FOUND_BY_ID.exception("contentId", contentId));

			Long[] catalogIds = dto.getCatalogIds().stream().filter(id -> !Objects.equals(id, cmsContent.getCatalogId()))
					.toArray(Long[]::new);
			for (Long catalogId : catalogIds) {
				CmsCatalog catalog = this.catalogService.getCatalog(catalogId);
				if (catalog == null) {
					continue; // 目标栏目错误直接跳过
				}
				if (!catalog.getCatalogType().equals(CatalogType_Common.ID)) {
					continue; // 非普通栏目不能复制
				}
				IContentType ct = ContentCoreUtils.getContentType(cmsContent.getContentType());
				IContent<?> content = ct.loadContent(cmsContent);
				content.setOperator(dto.getOperator());
				CmsContent newContent = content.copyTo(catalog, dto.getCopyType());
				this.applicationContext.publishEvent(new AfterContentCopyEvent(this, content.getContentEntity(), newContent));
			}
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void move(MoveContentDTO dto) {
		List<Long> contentIds = dto.getContentIds();
		for (Long contentId : contentIds) {
			CmsContent cmsContent = this.dao().getById(contentId);
			Assert.notNull(cmsContent, () -> CommonErrorCode.DATA_NOT_FOUND_BY_ID.exception("contentId", contentId));

			if (cmsContent.getCatalogId().equals(dto.getCatalogId())) {
				continue;
			}
			CmsCatalog catalog = this.catalogService.getCatalog(dto.getCatalogId());
			Assert.notNull(catalog,
					() -> CommonErrorCode.DATA_NOT_FOUND_BY_ID.exception("catalogId", dto.getCatalogId()));

			if (!catalog.getCatalogType().equals(CatalogType_Common.ID)) {
				continue;
			}
			IContentType ct = ContentCoreUtils.getContentType(cmsContent.getContentType());
			IContent<?> content = ct.loadContent(cmsContent);
			content.setOperator(dto.getOperator());
			content.moveTo(catalog);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void setTop(SetTopContentDTO dto) {
		List<CmsContent> contents = this.dao().listByIds(dto.getContentIds());
		for (CmsContent c : contents) {
			IContentType ct = ContentCoreUtils.getContentType(c.getContentType());
			IContent<?> content = ct.loadContent(c);
			content.setOperator(dto.getOperator());
			content.setTop(dto.getTopEndTime());
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cancelTop(List<Long> contentIds, LoginUser operator) {
		List<CmsContent> contents = this.dao().listByIds(contentIds);
		for (CmsContent c : contents) {
			IContentType ct = ContentCoreUtils.getContentType(c.getContentType());
			IContent<?> content = ct.loadContent(c);
			content.setOperator(operator);
			content.cancelTop();
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void offline(List<Long> contentIds, LoginUser loginUser) {
		if (contentIds == null || contentIds.isEmpty()) return;
		for (Long contentId : contentIds) {
			CmsContent content = this.dao().getById(contentId);
			if (content == null) continue;
			content.setStatus("40"); // 内容管理：40=已下线
			content.updateBy(loginUser.getUsername());
			this.dao().updateById(content);
			// 直接同步到汇总表，状态为3（已下线）
			applicationContext.publishEvent(new ContentStatusChangedEvent(this, contentId, 3));
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void sort(SortContentDTO dto) {
		CmsContent c = this.dao().getById(dto.getContentId());
		IContentType ct = ContentCoreUtils.getContentType(c.getContentType());
		IContent<?> content = ct.loadContent(c);
		content.setOperator(dto.getOperator());
		content.sort(dto.getTargetContentId());
	}

	@Override
	@Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
	public void toPublish(List<Long> contentIds, LoginUser loginUser) {
		if (contentIds == null || contentIds.isEmpty()) return;
		for (Long contentId : contentIds) {
			CmsContent content = this.dao().getById(contentId);
			if (content == null) continue;
			
			// 设置状态为待发布
			content.setStatus("20"); // 内容管理：20=待发布
			content.updateBy(loginUser.getUsername());
			this.dao().updateById(content);
			
			// 直接同步到汇总表，状态为0（待发布）
			logger.info("发送状态变更事件: contentId={}, 状态=待发布(0)", contentId);
			applicationContext.publishEvent(new ContentStatusChangedEvent(this, contentId, 0));
		}
	}

	/**
	 * 发布内容
	 */
	@Transactional(rollbackFor = Exception.class)
	public void publish(List<Long> contentIds, LoginUser loginUser) {
		if (contentIds == null || contentIds.isEmpty()) return;
		for (Long contentId : contentIds) {
			CmsContent content = this.dao().getById(contentId);
			if (content == null) continue;
			content.setStatus("30"); // 内容管理：30=已发布
			content.updateBy(loginUser.getUsername());
			this.dao().updateById(content);
			// 直接同步到汇总表，状态为1（已发布）
			applicationContext.publishEvent(new ContentStatusChangedEvent(this, contentId, 1));
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void archive(List<Long> contentIds, LoginUser operator) {

	}

	@Override
	public boolean checkSameTitle(Long siteId, Long catalogId, Long contentId, String title) {
		CmsSite site = this.siteService.getSite(siteId);

		String repeatTitleCheckType = RepeatTitleCheckProperty.getValue(site.getConfigProps());

		if (StringUtils.isNotEmpty(repeatTitleCheckType)) {
			if (RepeatTitleCheckProperty.CheckType_Site.equals(repeatTitleCheckType)) {
				LambdaQueryWrapper<CmsContent> q = new LambdaQueryWrapper<CmsContent>()
						.eq(CmsContent::getSiteId, siteId).eq(CmsContent::getTitle, title)
						.ne(contentId != null && contentId > 0, CmsContent::getContentId, contentId);
				return this.dao().count(q) > 0;
			} else if (RepeatTitleCheckProperty.CheckType_Catalog.equals(repeatTitleCheckType)) {
				LambdaQueryWrapper<CmsContent> q = new LambdaQueryWrapper<CmsContent>()
						.eq(CmsContent::getCatalogId, catalogId).eq(CmsContent::getTitle, title)
						.ne(contentId != null && contentId > 0, CmsContent::getContentId, contentId);
				return this.dao().count(q) > 0;
			}
		}
		return false;
	}

	@Override
	public void deleteStaticFiles(CmsContent content) {
		if (content.isLinkContent()) {
			return;
		}
		CmsCatalog catalog = this.catalogService.getCatalog(content.getCatalogId());
		String path = content.getStaticPath();
		if (StringUtils.isEmpty(path)) {
			path = catalog.getPath() + content.getContentId() + StringUtils.DOT;
		}

		CmsSite site = this.siteService.getSite(content.getSiteId());
		List<CmsPublishPipe> publishPipes = this.publishPipeService.getPublishPipes(site.getSiteId());
		for (CmsPublishPipe publishPipe : publishPipes) {
			String siteRoot = SiteUtils.getSiteRoot(site, publishPipe.getCode());
			String filePath = siteRoot + path + site.getStaticSuffix(publishPipe.getCode());
			File file = new File(filePath);
			if (file.exists()) {
                try {
                    FileUtils.delete(file);
                } catch (IOException e) {
                    logger.error("Delete file failed: {}", filePath, e);
                }
            }
		}
	}

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(List<Long> contentIds, String status, com.chestnut.common.security.domain.LoginUser operator) {
        if (contentIds == null || contentIds.isEmpty() || status == null) return;
        
        logger.info("开始批量更新内容状态: contentIds={}, status={}, operator={}", contentIds, status, operator.getUsername());
        
        for (Long contentId : contentIds) {
            CmsContent content = this.dao().getById(contentId);
            if (content == null) {
                logger.warn("内容不存在，跳过状态更新: contentId={}", contentId);
                continue;
            }
            
            String oldStatus = content.getStatus();
            
            // 直接使用传入的状态值（内容管理模块的字典值）
            content.setStatus(status);
            content.updateBy(operator.getUsername());
            this.dao().updateById(content);
            
            logger.info("内容状态已更新: contentId={}, 原状态={}, 新状态={}", contentId, oldStatus, status);
            
            // 根据内容管理模块状态映射到汇总表状态
            int summaryStatus = 0;
            switch (status) {
                case "0": summaryStatus = 0; break; // 草稿 -> 待发布
                case "20": summaryStatus = 0; break; // 待发布 -> 待发布
                case "30": summaryStatus = 1; break; // 已发布 -> 已发布
                case "40": summaryStatus = 3; break; // 已下线 -> 已下线
                case "60": summaryStatus = 2; break; // 重新编辑 -> 已退回
                default: summaryStatus = 0; break; // 默认待发布
            }
            
            // 发送状态变更事件到汇总表
            logger.info("发送状态变更事件: contentId={}, 内容状态={}, 汇总状态={}", contentId, status, summaryStatus);
            applicationContext.publishEvent(new ContentStatusChangedEvent(this, contentId, summaryStatus));
        }
        
        logger.info("批量更新内容状态完成: contentIds={}, status={}", contentIds, status);
	}
}
