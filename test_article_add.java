import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TestArticleAdd {
    public static void main(String[] args) {
        // 数据库连接信息
        String url = "jdbc:mysql://localhost:3306/chestnut?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8";
        String username = "root";
        String password = "123456";
        
        try (Connection conn = DriverManager.getConnection(url, username, password)) {
            System.out.println("=== 测试新增文章功能 ===");
            
            // 1. 检查cms_content表当前记录数
            System.out.println("\n1. 检查cms_content表当前记录数:");
            String countSql = "SELECT COUNT(*) as count FROM cms_content";
            try (PreparedStatement stmt = conn.prepareStatement(countSql);
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    System.out.println("cms_content表当前记录数: " + rs.getInt("count"));
                }
            }
            
            // 2. 检查cms_article_manage表当前记录数
            System.out.println("\n2. 检查cms_article_manage表当前记录数:");
            String countArticleSql = "SELECT COUNT(*) as count FROM cms_article_manage";
            try (PreparedStatement stmt = conn.prepareStatement(countArticleSql);
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    System.out.println("cms_article_manage表当前记录数: " + rs.getInt("count"));
                }
            }
            
            // 3. 查看最新的几条cms_content记录
            System.out.println("\n3. 查看最新的cms_content记录:");
            String latestSql = "SELECT content_id, title, status, create_time FROM cms_content ORDER BY create_time DESC LIMIT 5";
            try (PreparedStatement stmt = conn.prepareStatement(latestSql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    System.out.println("ID: " + rs.getLong("content_id") + 
                                     ", 标题: " + rs.getString("title") + 
                                     ", 状态: " + rs.getString("status") + 
                                     ", 创建时间: " + rs.getTimestamp("create_time"));
                }
            }
            
            // 4. 查看最新的几条cms_article_manage记录
            System.out.println("\n4. 查看最新的cms_article_manage记录:");
            String latestArticleSql = "SELECT content_id, title, status, create_time FROM cms_article_manage ORDER BY create_time DESC LIMIT 5";
            try (PreparedStatement stmt = conn.prepareStatement(latestArticleSql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    System.out.println("ID: " + rs.getLong("content_id") + 
                                     ", 标题: " + rs.getString("title") + 
                                     ", 状态: " + rs.getString("status") + 
                                     ", 创建时间: " + rs.getTimestamp("create_time"));
                }
            }
            
            System.out.println("\n=== 测试完成 ===");
            System.out.println("请在浏览器中访问 http://localhost:8080 并尝试新增一篇文章");
            System.out.println("然后再次运行此脚本来查看数据变化");
            
        } catch (SQLException e) {
            System.err.println("数据库连接失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
