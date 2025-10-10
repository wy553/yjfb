package com.chestnut.contentcore.util;

import com.chestnut.contentcore.domain.CmsCatalog;
import com.chestnut.contentcore.domain.CmsContent;
import com.chestnut.contentcore.service.ICatalogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;

/**
 * shtml文件工具类
 * 
 * @author chestnut
 */
@Slf4j
@Component
public class ShtmlFileUtils {

    @Autowired
    private ICatalogService catalogService;

    /**
     * 生成shtml文件路径
     */
    public String generateShtmlFilePath(CmsContent content) {
        try {
            CmsCatalog catalog = catalogService.getById(content.getCatalogId());
            if (catalog == null) {
                log.warn("栏目不存在，contentId: {}, catalogId: {}", content.getContentId(), content.getCatalogId());
                return null;
            }
            
            // 构建文件路径
            String catalogPath = catalog.getPath();
            // 确保路径格式正确，避免双斜杠
            if (catalogPath.endsWith("/")) {
                catalogPath = catalogPath.substring(0, catalogPath.length() - 1);
            }
            String fileName = generateFileName(content.getTitle(), content.getContentId()) + ".shtml";
            String fullPath = "wwwroot_release/gzmdrw_pc/" + catalogPath + "/" + fileName;
            log.info("生成shtml文件路径：{}", fullPath);
            return fullPath;
        } catch (Exception e) {
            log.error("生成shtml文件路径失败：{}", e.getMessage(), e);
            return null;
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
     * 删除shtml文件
     */
    public void deleteShtmlFile(CmsContent content) {
        try {
            String filePath = generateShtmlFilePath(content);
            if (filePath != null) {
                File file = new File(filePath);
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
                        File parent = new File(parentDir);
                        if (parent.exists()) {
                            String[] files = parent.list((dir, name) -> name.contains(content.getContentId().toString()));
                            if (files != null && files.length > 0) {
                                log.info("找到可能的shtml文件：{}", java.util.Arrays.toString(files));
                                // 尝试删除找到的文件
                                for (String fileName : files) {
                                    File foundFile = new File(parent, fileName);
                                    if (foundFile.delete()) {
                                        log.info("成功删除找到的shtml文件：{}", foundFile.getAbsolutePath());
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                log.warn("无法生成shtml文件路径，contentId: {}", content.getContentId());
            }
        } catch (Exception e) {
            log.error("删除shtml文件时发生错误：{}", e.getMessage(), e);
        }
    }

    /**
     * 检查shtml文件是否存在
     */
    public boolean checkShtmlFileExists(CmsContent content) {
        try {
            String filePath = generateShtmlFilePath(content);
            if (filePath != null) {
                File file = new File(filePath);
                return file.exists() && file.isFile();
            }
            return false;
        } catch (Exception e) {
            log.error("检查shtml文件存在性失败：{}", e.getMessage(), e);
            return false;
        }
    }
}
