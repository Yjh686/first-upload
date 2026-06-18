package cn.edu.zucc.booklib.util;

import java.sql.*;

public class DBUtil {
    private static final String jdbcUrl =
            "jdbc:mysql://localhost:3306/booklib?useSSL=false&serverTimezone=UTC&characterEncoding=utf8";
    private static final String dbUser = "root";
    private static final String dbPwd = "123456";

    static {
        try {
            // 改成 8.x 新版驱动类
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, dbUser, dbPwd);
    }
    public static void testConnection() {
        try (Connection conn = DriverManager.getConnection(jdbcUrl, dbUser, dbPwd)) {
            System.out.println("数据库连接成功！");
        } catch (SQLException e) {
            e.printStackTrace();
            System.out.println("数据库连接失败：" + e.getMessage());
        }
    }
    public static void main(String[] args) {
        System.out.println("开始测试数据库连接...");
        testConnection(); // 在这里调用上面的方法
        System.out.println("测试结束。");
    }

    public static void close(Connection conn, PreparedStatement pst, ResultSet rs) {
    }

    public static void close(Connection conn, Statement stmt) {
    }
}