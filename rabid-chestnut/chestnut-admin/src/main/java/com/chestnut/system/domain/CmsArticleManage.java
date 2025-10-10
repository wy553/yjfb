package com.chestnut.system.domain;

import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 文章汇总管理对象 cms_article_manage
 * 
 * @author chestnut
 * @date 2025-07-23
 */
@Getter
@Setter
@TableName(value = CmsArticleManage.TABLE_NAME)
public class CmsArticleManage implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String TABLE_NAME = "cms_article_manage";

    /** 主键ID */
    private Long id;

    /** 文章标题 */
    private String title;

    /** 文章内容 */
    private String content;

    /** 状态（0-待发布 1-已发布 2-已退回） */
    private Integer status;

    /** 栏目/分类 */
    private String category;

    /**
     * 内容主表ID
     */
    private Long contentId;

    /** 栏目ID */
    private Long catalogId;
    /** 站点ID */
    private Long siteId;
    /** 栏目祖级IDs */
    private String catalogAncestors;
    /** 顶级栏目ID */
    private Long topCatalog;

    /** 是否生成shtml文件 */
    private Boolean generateShtml;

    /** 是否生成Elasticsearch索引 */
    private Boolean generateIndex;

    /** 创建时间 */
    private java.time.LocalDateTime createTime;

    public Long getContentId() {
        return contentId;
    }

    public void setContentId(Long contentId) {
        this.contentId = contentId;
    }

    public Long getCatalogId() { return catalogId; }
    public void setCatalogId(Long catalogId) { this.catalogId = catalogId; }
    public Long getSiteId() { return siteId; }
    public void setSiteId(Long siteId) { this.siteId = siteId; }
    public String getCatalogAncestors() { return catalogAncestors; }
    public void setCatalogAncestors(String catalogAncestors) { this.catalogAncestors = catalogAncestors; }
    public Long getTopCatalog() { return topCatalog; }
    public void setTopCatalog(Long topCatalog) { this.topCatalog = topCatalog; }

    public Boolean getGenerateShtml() { return generateShtml; }
    public void setGenerateShtml(Boolean generateShtml) { this.generateShtml = generateShtml; }

    public Boolean getGenerateIndex() { return generateIndex; }
    public void setGenerateIndex(Boolean generateIndex) { this.generateIndex = generateIndex; }

    public java.time.LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(java.time.LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
