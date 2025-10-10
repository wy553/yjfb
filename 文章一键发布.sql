CREATE TABLE `cms_article_manage` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `title` VARCHAR(255) NOT NULL COMMENT '文章标题',
  `content` TEXT COMMENT '文章内容',
  `status` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '状态（0-待发布 1-已发布 2-已退回）',
  `category` VARCHAR(100) DEFAULT NULL COMMENT '栏目/分类',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章汇总管理表';


   UPDATE cms_article_manage SET content_id = 1234567890 WHERE id = 1;
ALTER TABLE `cms_article_manage` ADD COLUMN `content_id` BIGINT(20) COMMENT '内容主表ID';
ALTER TABLE sys_menu MODIFY COLUMN menu_id bigint(20) NOT NULL AUTO_INCREMENT;
-- 菜单 SQL
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('文章汇总管理', '0', '1', 'manage', 'manage/manage/index', 'N', 'Y', 'C', 'Y', '0', 'manage:manage:list', '#', 'admin', sysdate(), '', null, '文章汇总管理菜单');

-- 按钮父菜单ID
SELECT @parentId := LAST_INSERT_ID();

-- 按钮 SQL
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('文章汇总管理查询', @parentId, '1',  '#', '', 1, 0, 'F', '0', '0', 'manage:manage:query',        '#', 'admin', sysdate(), '', null, '');

insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('文章汇总管理新增', @parentId, '2',  '#', '', 1, 0, 'F', '0', '0', 'manage:manage:add',          '#', 'admin', sysdate(), '', null, '');

insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('文章汇总管理修改', @parentId, '3',  '#', '', 1, 0, 'F', '0', '0', 'manage:manage:edit',         '#', 'admin', sysdate(), '', null, '');

insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('文章汇总管理删除', @parentId, '4',  '#', '', 1, 0, 'F', '0', '0', 'manage:manage:remove',       '#', 'admin', sysdate(), '', null, '');

insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('文章汇总管理导出', @parentId, '5',  '#', '', 1, 0, 'F', '0', '0', 'manage:manage:export',       '#', 'admin', sysdate(), '', null, '');


INSERT INTO cms_catalog (
  catalog_id, site_id, parent_id, name, logo, alias, description, ancestors, dept_code, catalog_type, path,
  redirect_url, static_flag, visible_flag, sort_flag, index_template, index_file_name, list_template, list_name_rule,
  detail_template, detail_name_rule, tree_level, child_count, content_count, status, hit_count, seo_keywords,
  seo_description, seo_title, publish_pipe_props, config_props, create_by, create_time, update_by, update_time, remark
) VALUES (
  1, 1, 0, '测试栏目', NULL, 'test', '测试栏目', '0', NULL, 'common', 'test/',
  NULL, '1', '1', 1, NULL, NULL, NULL, NULL,
  NULL, NULL, 1, 0, 0, '1', 0, NULL,
  NULL, NULL, '{}', '{}', 'admin', NOW(), NULL, NULL, NULL
);




INSERT INTO cms_site (
  site_id, parent_id, name, path, sort_flag, create_by, create_time
) VALUES (
  1, 0, '测试站点', 'test/', 1, 'admin', NOW()
);


ALTER TABLE cms_article_manage ADD COLUMN catalog_id BIGINT(20) COMMENT '栏目ID';
ALTER TABLE cms_article_manage ADD COLUMN site_id BIGINT(20) COMMENT '站点ID';
ALTER TABLE cms_article_manage ADD COLUMN catalog_ancestors VARCHAR(100) COMMENT '栏目祖级IDs';
ALTER TABLE cms_article_manage ADD COLUMN top_catalog BIGINT(20) COMMENT '顶级栏目ID';




-- 为cms_article_manage表添加shtml和索引生成字段
ALTER TABLE cms_article_manage 
ADD COLUMN generate_shtml TINYINT(1) DEFAULT 0 COMMENT '是否生成shtml文件（0=否，1=是）',
ADD COLUMN generate_index TINYINT(1) DEFAULT 0 COMMENT '是否生成Elasticsearch索引（0=否，1=是）';


-- 测试数据库连接和表结构
-- 检查内容管理表结构
DESCRIBE cms_content;

-- 检查文章汇总管理表结构  
DESCRIBE cms_article_manage;

-- 检查内容管理表记录数
SELECT COUNT(*) as content_count FROM cms_content;

-- 检查文章汇总管理表记录数
SELECT COUNT(*) as article_count FROM cms_article_manage;

-- 检查最近的内容管理记录
SELECT content_id, title, site_id, catalog_id, content_type, status, create_time 
FROM cms_content 
ORDER BY create_time DESC 
LIMIT 5;

-- 检查最近的文章汇总管理记录
SELECT id, title, content_id, site_id, catalog_id, status, create_time 
FROM cms_article_manage 
ORDER BY create_time DESC 
LIMIT 5;

-- 检查外键约束
SELECT 
    CONSTRAINT_NAME,
    TABLE_NAME,
    COLUMN_NAME,
    REFERENCED_TABLE_NAME,
    REFERENCED_COLUMN_NAME
FROM 
    INFORMATION_SCHEMA.KEY_COLUMN_USAGE 
WHERE 
    REFERENCED_TABLE_NAME IN ('cms_content', 'cms_article_manage')
    AND TABLE_SCHEMA = DATABASE();

-- 内容管理表（不限定栏目，直接按标题）
SELECT content_id,title,status,site_id,catalog_id,create_time
FROM cms_content
WHERE title = 'fsfafawfaw'
ORDER BY create_time DESC;

-- 文章汇总管理表（按标题或同 content_id 关联）
SELECT id,title,status,content_id,site_id,catalog_id,create_time
FROM cms_article_manage
WHERE title = 'fsfafawfaw'
   OR content_id IN (
        SELECT content_id FROM cms_content WHERE title = 'fsfafawfaw'
     )
ORDER BY create_time DESC;


ALTER TABLE cms_article_detail 
  MODIFY COLUMN content_html LONGTEXT NULL COMMENT '内容HTML';