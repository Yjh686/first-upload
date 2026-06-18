import cn.edu.zucc.booklib.util.DBUtil2;
import java.sql.Connection;

public class TestC3P0 {
    public static void main(String[] args) {
        try {
            Connection conn = DBUtil2.getConnection();
            System.out.println("✅ C3P0连接成功！连接对象：" + conn);
            conn.close();
        } catch (Exception e) {
            System.err.println("❌ C3P0连接失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
}