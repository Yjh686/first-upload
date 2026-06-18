import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Random;

import cn.edu.zucc.booklib.util.DBUtil;

public class IndexTest_initData {
	public static void main(String[] args) {
		Connection conn = null;
		PreparedStatement pstCleanLend = null;
		PreparedStatement pstCleanBook = null;
		PreparedStatement pstCleanReader = null;
		PreparedStatement pstReaderType = null;
		PreparedStatement pstPub = null;
		PreparedStatement pstReader = null;
		PreparedStatement pstBook = null;
		PreparedStatement pstLend = null;
		ResultSet rs = null;
		Random random = new Random();
		final int BATCH_SIZE = 200;

		try {
			conn = DBUtil.getConnection();
			conn.setAutoCommit(false); // 开启事务

			// ====================== 新增：自动清空上次的测试数据 ======================
			System.out.println("正在清空上次的测试数据...");
			// 1. 先删借阅记录（外键依赖）
			pstCleanLend = conn.prepareStatement("DELETE FROM beanlend WHERE userId LIKE 'r%' AND barcode LIKE 'b%'");
			int lendDeleted = pstCleanLend.executeUpdate();
			// 2. 再删测试图书
			pstCleanBook = conn.prepareStatement("DELETE FROM beanbook WHERE barcode LIKE 'b%'");
			int bookDeleted = pstCleanBook.executeUpdate();
			// 3. 最后删测试读者
			pstCleanReader = conn.prepareStatement("DELETE FROM beanreader WHERE readerid LIKE 'r%'");
			int readerDeleted = pstCleanReader.executeUpdate();
			System.out.printf("已清空：%d条借阅记录、%d本图书、%d个读者\n", lendDeleted, bookDeleted, readerDeleted);

			// 步骤1：获取已有读者类型和出版社
			String getTypeSql = "SELECT readerTypeId FROM beanreadertype LIMIT 1";
			pstReaderType = conn.prepareStatement(getTypeSql);
			rs = pstReaderType.executeQuery();
			rs.next();
			int readerTypeId = rs.getInt(1);
			rs.close();

			String getPubSql = "SELECT pubid FROM beanpublisher LIMIT 1";
			pstPub = conn.prepareStatement(getPubSql);
			rs = pstPub.executeQuery();
			rs.next();
			String pubId = rs.getString(1);
			rs.close();

			// 步骤2：批量插入1000个读者
			System.out.println("正在插入读者数据...");
			String insertReaderSql = "INSERT INTO beanreader(readerid, readername, readerTypeId) VALUES (?,?,?)";
			pstReader = conn.prepareStatement(insertReaderSql);
			for (int i = 1; i <= 1000; i++) {
				pstReader.setString(1, "r" + i);
				pstReader.setString(2, "读者" + i);
				pstReader.setInt(3, readerTypeId);
				pstReader.addBatch();
				if (i % BATCH_SIZE == 0) pstReader.executeBatch();
			}
			pstReader.executeBatch();

			// 步骤3：批量插入1000本图书
			System.out.println("正在插入图书数据...");
			String insertBookSql = "INSERT INTO beanbook(barcode, bookname, pubid, price, state) VALUES (?,?,?,?,?)";
			pstBook = conn.prepareStatement(insertBookSql);
			for (int i = 1; i <= 1000; i++) {
				pstBook.setString(1, "b" + i);
				pstBook.setString(2, "图书" + i);
				pstBook.setString(3, pubId);
				pstBook.setDouble(4, 20 + random.nextDouble() * 30);
				pstBook.setString(5, "在库");
				pstBook.addBatch();
				if (i % BATCH_SIZE == 0) pstBook.executeBatch();
			}
			pstBook.executeBatch();

			// 步骤4：批量插入100万条借阅记录
			System.out.println("正在插入借阅数据（预计1-2分钟）...");
			String insertLendSql = "INSERT INTO beanlend(userId, barcode, lendDate, returnDate, penalSum) VALUES (?,?,NOW(),NOW(),0)";
			pstLend = conn.prepareStatement(insertLendSql);
			int total = 0;
			for (int r = 1; r <= 1000; r++) {
				String readerId = "r" + r;
				for (int b = 1; b <= 1000; b++) {
					pstLend.setString(1, readerId);
					pstLend.setString(2, "b" + b);
					pstLend.addBatch();
					total++;
					if (total % BATCH_SIZE == 0) pstLend.executeBatch();
				}
			}
			pstLend.executeBatch();

			conn.commit();
			System.out.println("✅ 数据初始化完成！共插入1000读者、1000图书、100万条借阅记录");
		} catch (SQLException e) {
			try { if(conn != null) conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
			e.printStackTrace();
		} finally {
			// 统一关闭所有资源
			try { if(rs != null) rs.close(); } catch (SQLException e) {}
			try { if(pstCleanLend != null) pstCleanLend.close(); } catch (SQLException e) {}
			try { if(pstCleanBook != null) pstCleanBook.close(); } catch (SQLException e) {}
			try { if(pstCleanReader != null) pstCleanReader.close(); } catch (SQLException e) {}
			try { if(pstReaderType != null) pstReaderType.close(); } catch (SQLException e) {}
			try { if(pstPub != null) pstPub.close(); } catch (SQLException e) {}
			try { if(pstReader != null) pstReader.close(); } catch (SQLException e) {}
			try { if(pstBook != null) pstBook.close(); } catch (SQLException e) {}
			try { if(pstLend != null) pstLend.close(); } catch (SQLException e) {}
			try { if(conn != null) conn.close(); } catch (SQLException e) {}
		}
	}
}