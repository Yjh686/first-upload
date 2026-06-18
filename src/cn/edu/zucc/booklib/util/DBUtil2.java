package cn.edu.zucc.booklib.util;

import com.mchange.v2.c3p0.ComboPooledDataSource;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DBUtil2 {
    private static ComboPooledDataSource dataSource = new ComboPooledDataSource();

    // 强制设置超时和重试参数
    static {
        dataSource.setMaxPoolSize(20);
        dataSource.setMinPoolSize(5);
        dataSource.setAcquireIncrement(5);
        dataSource.setCheckoutTimeout(3000); // 3秒超时
        dataSource.setAcquireRetryAttempts(3); // 重试3次
        dataSource.setAcquireRetryDelay(1000); // 每次重试间隔1秒
    }

    public static Connection getConnection() throws DbException {
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new DbException("批量借书操作失败", e);
        }
    }

    public static void close(Connection conn, Statement st, ResultSet rs) {
        try {
            if (rs != null) rs.close();
            if (st != null) st.close();
            if (conn != null) conn.close(); // 这里只是归还连接，不会真正关闭
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void close(Connection conn, Statement st) {
        close(conn, st, null);
    }
}