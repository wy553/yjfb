import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;

public class TestShtmlFix {
    public static void main(String[] args) {
        System.out.println("=== 测试shtml文件修复效果 ===");
        
        // 模拟生成文件名
        String title = "fwaf";
        Long contentId = 721820175122501L;
        
        // 使用修复后的逻辑
        String fileName = generateFileName(title, contentId);
        System.out.println("生成的文件名: " + fileName);
        
        // 生成完整路径
        String catalogPath = "xinwenzhongxin/news";
        String fullPath = "wwwroot_release/gzmdrw_pc/" + catalogPath + "/" + fileName + ".shtml";
        System.out.println("完整的文件路径: " + fullPath);
        
        // 检查文件是否存在
        File file = new File(fullPath);
        System.out.println("文件是否存在: " + file.exists());
        
        if (file.exists()) {
            System.out.println("文件大小: " + file.length() + " bytes");
            System.out.println("文件最后修改时间: " + new java.util.Date(file.lastModified()));
        }
        
        // 尝试删除文件
        if (file.exists()) {
            boolean deleted = file.delete();
            System.out.println("删除文件结果: " + deleted);
            if (deleted) {
                System.out.println("✅ 文件删除成功！");
            } else {
                System.out.println("❌ 文件删除失败！");
            }
        } else {
            System.out.println("⚠️ 文件不存在，无法删除");
        }
    }
    
    private static String generateFileName(String title, Long contentId) {
        // 使用修复后的简化逻辑
        System.out.println("生成文件名，title: " + title + ", contentId: " + contentId);
        return contentId.toString();
    }
}
