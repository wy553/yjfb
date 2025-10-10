import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TestFixVerification {
    public static void main(String[] args) {
        // 数据库连接信息
        String url = "jdbc:mysql://127.0.0.1:3306/chestnut_cms?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=GMT%2B8&autoReconnect=true&rewriteBatchedStatements=true";
        String username = "root";
        String password = "wy148671";
        
        try (Connection conn = DriverManager.getConnection(url, username, password)) {
            System.out.println("✅ 数据库连接成功！");
            
            // 检查修复前的数据状态
            System.out.println("\n=== 修复前数据状态检查 ===");
            
            // 检查cms_content表记录数
            String countSql = "SELECT COUNT(*) as count FROM cms_content";
            try (PreparedStatement stmt = conn.prepareStatement(countSql);
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    System.out.println("cms_content表记录数: " + rs.getInt("count"));
                }
            }
            
            // 检查cms_article_manage表记录数
            String countArticleSql = "SELECT COUNT(*) as count FROM cms_article_manage";
            try (PreparedStatement stmt = conn.prepareStatement(countArticleSql);
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    System.out.println("cms_article_manage表记录数: " + rs.getInt("count"));
                }
            }
            
            // 查看最新的cms_content记录
            System.out.println("\n=== 最新的cms_content记录 ===");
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
            
            // 查看最新的cms_article_manage记录
            System.out.println("\n=== 最新的cms_article_manage记录 ===");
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
            
            System.out.println("\n=== 修复说明 ===");
            System.out.println("1. 修复了AbstractContent.add()方法，现在会保存内容到cms_content表");
            System.out.println("2. 修改了ArticleContent.add()方法，避免重复保存");
            System.out.println("3. 现在新增文章时，cms_content表和cms_article_manage表都会有数据");
            System.out.println("4. 请重新启动应用程序并测试新增文章功能");
            
        } catch (SQLException e) {
            System.err.println("❌ 数据库连接失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
