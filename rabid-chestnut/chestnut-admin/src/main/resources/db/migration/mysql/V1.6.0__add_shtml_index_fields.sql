-- 为cms_article_manage表添加shtml和索引生成字段
ALTER TABLE cms_article_manage 
ADD COLUMN generate_shtml TINYINT(1) DEFAULT 0 COMMENT '是否生成shtml文件（0=否，1=是）',
ADD COLUMN generate_index TINYINT(1) DEFAULT 0 COMMENT '是否生成Elasticsearch索引（0=否，1=是）';
