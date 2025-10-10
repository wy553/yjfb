-- 检查并修复 cms_article_manage 表结构
-- 确保表结构完整

-- 检查当前表结构
DESCRIBE cms_article_manage;

-- 如果缺少字段，添加它们
ALTER TABLE cms_article_manage 
ADD COLUMN IF NOT EXISTS content_id BIGINT(20) COMMENT '内容主表ID',
ADD COLUMN IF NOT EXISTS catalog_id BIGINT(20) COMMENT '栏目ID',
ADD COLUMN IF NOT EXISTS site_id BIGINT(20) COMMENT '站点ID',
ADD COLUMN IF NOT EXISTS catalog_ancestors VARCHAR(100) COMMENT '栏目祖级IDs',
ADD COLUMN IF NOT EXISTS top_catalog BIGINT(20) COMMENT '顶级栏目ID',
ADD COLUMN IF NOT EXISTS generate_shtml TINYINT(1) DEFAULT 0 COMMENT '是否生成shtml文件（0=否，1=是）',
ADD COLUMN IF NOT EXISTS generate_index TINYINT(1) DEFAULT 0 COMMENT '是否生成Elasticsearch索引（0=否，1=是）';

-- 确保 create_time 和 update_time 字段正确设置
ALTER TABLE cms_article_manage 
MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- 添加重要索引
ALTER TABLE cms_article_manage 
ADD INDEX idx_content_id (content_id),
ADD INDEX idx_site_id (site_id),
ADD INDEX idx_catalog_id (catalog_id),
ADD INDEX idx_status (status),
ADD INDEX idx_create_time (create_time);

-- 检查表结构
DESCRIBE cms_article_manage;

-- 测试插入一条记录
INSERT INTO cms_article_manage (
    title, content, status, category, content_id, catalog_id, site_id, 
    catalog_ancestors, top_catalog, generate_shtml, generate_index
) VALUES (
    '测试文章', '测试内容', 0, '测试栏目', 123456789, 1, 1, 
    '1', 1, 0, 0
);

-- 检查插入结果
SELECT * FROM cms_article_manage WHERE title = '测试文章';

-- 删除测试记录
DELETE FROM cms_article_manage WHERE title = '测试文章';
