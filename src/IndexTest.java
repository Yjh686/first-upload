import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import cn.edu.zucc.booklib.util.DBUtil;

public class IndexTest {

	public static void main(String[] args) {
		Connection conn = null;
		PreparedStatement pst = null;
		ResultSet rs = null;
		// 选择初始化数据中的任意一个读者进行测试
		String testReaderId = "r500";

		try {
			conn = DBUtil.getConnection();
			// 记录查询开始时间
			long begin = System.currentTimeMillis();

			// 编写参数化查询SQL，统计指定读者的借阅总量
			String sql = "SELECT COUNT(*) FROM beanlend WHERE userId = ?";
			pst = conn.prepareStatement(sql);
			pst.setString(1, testReaderId);
			rs = pst.executeQuery();

			// 处理查询结果
			int lendCount = 0;
			if (rs.next()) {
				lendCount = rs.getInt(1);
			}

			// 计算并输出耗时和结果
			long cost = System.currentTimeMillis() - begin;
			System.out.println("读者【" + testReaderId + "】的借阅图书总量：" + lendCount + " 本");
			System.out.println("查询耗时：" + cost + " 毫秒");

		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			// 按顺序关闭所有资源：ResultSet → PreparedStatement → Connection
			try {
				if (rs != null) rs.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
			try {
				if (pst != null) pst.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
			try {
				if (conn != null) conn.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}
}