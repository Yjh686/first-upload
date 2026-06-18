package cn.edu.zucc.booklib.control;
import java.util.HashMap;
import java.util.Map;
import cn.edu.zucc.booklib.model.*;
import cn.edu.zucc.booklib.util.BaseException;
import cn.edu.zucc.booklib.util.BusinessException;
import cn.edu.zucc.booklib.util.DBUtil;
import cn.edu.zucc.booklib.util.DbException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Collection;
public class BookLendManager {

    public List<BeanBook> loadReaderLentBooks(String readerId) throws DbException {
        List<BeanBook> result = new ArrayList<BeanBook>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select b.barcode,b.bookname,b.pubid,b.price,b.state,p.publishername " +
                    " from beanbook b left outer join beanpublisher p on (b.pubid=p.pubid)" +
                    " where  b.barcode in (select barcode from beanlend where returnDate is null and userId=?) ";
            sql += " order by b.barcode";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, readerId);
            java.sql.ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                BeanBook b = new BeanBook();
                b.setBarcode(rs.getString(1));
                b.setBookname(rs.getString(2));
                b.setPubid(rs.getString(3));
                b.setPrice(rs.getDouble(4));
                b.setState(rs.getString(5));
                b.setPubName(rs.getString(6));
                result.add(b);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }
        return result;
    }

    public void lend(String barcode, String reader) throws BaseException {
        BeanReader r = (new ReaderManager()).loadReader(reader);
        if (r == null) throw new BusinessException("读者不存在");
        if (r.getRemoveDate() != null) throw new BusinessException("读者已注销");
        if (r.getStopDate() != null) throw new BusinessException("读者已挂失");
        BeanBook book = (new BookManager()).loadBook(barcode);
        if (book == null) throw new BusinessException("图书不存在");
        if (!"在库".equals(book.getState())) throw new BusinessException("图书" + book.getState());
        List<BeanBook> netbooks = this.loadReaderLentBooks(reader);
        if (r.getLendBookLimitted() <= netbooks.size()) {
            throw new BusinessException("超出限额");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            String sql = "insert into beanlend(userId,barcode,lendDate,operatorId,penalSum) values(?,?,?,?,0)";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, reader);
            pst.setString(2, barcode);
            pst.setTimestamp(3, new java.sql.Timestamp(System.currentTimeMillis()));
            pst.setString(4, SystemUserManager.currentUser.getUserid());
            pst.execute();
            pst.close();
            sql = "update BeanBook set state='已借出' where barcode=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, barcode);
            pst.execute();
            conn.commit();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.rollback();
                    conn.close();
                } catch (SQLException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }


    }

    public void returnBook(String barcode) throws BaseException {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            //提取借阅记录
            String sql = "select lendId,lendDate from beanlend where barcode=? and returnDate is null";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, barcode);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) {
                throw new BusinessException("该图书没有借阅记录");
            }
            int id = rs.getInt(1);
            Date lendDate = rs.getDate(2);
            rs.close();
            pst.close();
            long x = (System.currentTimeMillis() - lendDate.getTime()) / (1000 * 60 * 60 * 24);
            double penalSum = 0;
            if (x > 60) {//超过60天需要处罚
                penalSum = (x - 60) * 0.1;
            }
            sql = "update beanlend set returnDate=?,returnOperatorId=?,penalSum=" + penalSum + " where lendId=?";
            pst = conn.prepareStatement(sql);
            pst.setTimestamp(1, new java.sql.Timestamp(System.currentTimeMillis()));
            pst.setString(2, SystemUserManager.currentUser.getUserid());
            pst.setInt(3, id);
            pst.execute();
            pst.close();
            sql = "update BeanBook set state='在库' where barcode=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, barcode);
            pst.execute();
            conn.commit();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.rollback();
                    conn.close();
                } catch (SQLException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }


    }

    public BeanBookLendRecord loadUnReturnRecord(String barcode) throws DbException {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select lendId,userId,barcode,lendDate,operatorId from beanlend where barcode=? and returnDate is null";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, barcode);
            java.sql.ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                BeanBookLendRecord r = new BeanBookLendRecord();
                r.setId(rs.getInt(1));
                r.setReaderid(rs.getString(2));
                r.setBookBarcode(rs.getString(3));
                r.setLendDate(rs.getDate(4));
                r.setLendOperUserid(rs.getString(5));
                return r;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }
        return null;
    }

    public List<BeanBookLendRecord> loadBookAllRecode(String barcode) throws DbException {
        List<BeanBookLendRecord> result = new ArrayList<BeanBookLendRecord>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select lendId,userId,lendDate,returnDate,penalSum from beanlend where barcode=? order by lendDate desc";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, barcode);
            java.sql.ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                BeanBookLendRecord r = new BeanBookLendRecord();
                r.setId(rs.getInt(1));
                r.setReaderid(rs.getString(2));
                r.setBookBarcode(barcode);
                r.setLendDate(rs.getTimestamp(3));
                r.setReturnDate(rs.getTimestamp(4));
                r.setPenalSum(rs.getDouble(5));
                result.add(r);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }
        return result;
    }

    public List<BeanBookLendRecord> loadReaderAllRecode(String reader) throws DbException {
        List<BeanBookLendRecord> result = new ArrayList<BeanBookLendRecord>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select lendId,barcode,lendDate,returnDate,penalSum from beanlend where userId=? order by lendDate desc";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, reader);
            java.sql.ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                BeanBookLendRecord r = new BeanBookLendRecord();
                r.setId(rs.getInt(1));
                r.setReaderid(reader);
                r.setBookBarcode(rs.getString(2));
                r.setLendDate(rs.getTimestamp(3));
                r.setReturnDate(rs.getTimestamp(4));
                r.setPenalSum(rs.getDouble(5));
                result.add(r);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }
        return result;
    }

    public List<StaticBeanReaderLend> staticReaderLend() throws DbException {
        List<StaticBeanReaderLend> result = new ArrayList<StaticBeanReaderLend>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select r.readerid,r.readerName,count(*),sum(penalSum) from BeanReader r,beanlend rc " +
                    " where r.readerid=rc.userId group by  r.readerid,r.readerName order by count(*) desc";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            java.sql.ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                StaticBeanReaderLend r = new StaticBeanReaderLend();
                r.setReaderId(rs.getString(1));
                r.setReaderName(rs.getString(2));
                r.setCount(rs.getInt(3));
                r.setPenalSum(rs.getDouble(4));
                result.add(r);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }
        return result;
    }

    public List<StaticBeanBookLend> staticBookLend() throws DbException {
        List<StaticBeanBookLend> result = new ArrayList<StaticBeanBookLend>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select b.barcode,b.bookname,count(*) from BeanBook b,beanlend rc where b.barcode=rc.barcode " +
                    " group by  b.barcode,b.bookname order by count(*) desc";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            java.sql.ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                StaticBeanBookLend r = new StaticBeanBookLend();
                r.setBarcode(rs.getString(1));
                r.setBookname(rs.getString(2));
                r.setCount(rs.getInt(3));
                result.add(r);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }
        return result;
    }
    public String loadBookLendOperator2(String barcode) throws BaseException {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        String operatorName = null;

        try {
            conn = DBUtil.getConnection();
            // 嵌套查询：先找最大lendId，再查对应操作员
            String sql = "SELECT u.username " +
                    "FROM beanlend l " +
                    "LEFT JOIN beansystemuser u ON l.operatorId = u.userId " +
                    "WHERE l.barcode = '" + barcode + "' " +
                    "AND l.lendId = (SELECT MAX(lendId) FROM beanlend WHERE barcode = '" + barcode + "')";

            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);

            if (rs.next()) {
                operatorName = rs.getString("username");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return operatorName;
    }

    public void showAllLendRecord() {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            // 多表连接查询：借阅、图书、出版社、读者、借阅操作员、归还操作员
            String sql = "SELECT " +
                    "u1.username AS readerName, " +       // 读者姓名
                    "b.bookname, " +                     // 图书名称
                    "p.publisherName, " +                // 出版社名称
                    "u2.username AS lendOperator, " +    // 借阅操作员
                    "u3.username AS returnOperator, " +  // 归还操作员
                    "l.lendDate, " +                     // 借阅时间
                    "l.returnDate " +                    // 归还时间
                    "FROM beanlend l " +
                    "LEFT JOIN beanbook b ON l.barcode = b.barcode " +
                    "LEFT JOIN beanpublisher p ON b.pubid = p.pubid " +
                    "LEFT JOIN beansystemuser u1 ON l.userId = u1.userId " +
                    "LEFT JOIN beansystemuser u2 ON l.operatorId = u2.userId " +
                    "LEFT JOIN beansystemuser u3 ON l.returnOperatorId = u3.userId " +
                    "ORDER BY l.lendDate DESC";

            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);

            System.out.println("==================== 所有借阅记录明细 ====================");
            while (rs.next()) {
                String readerName = rs.getString("readerName");
                String bookname = rs.getString("bookname");
                String publisherName = rs.getString("publisherName");
                String lendOperator = rs.getString("lendOperator");
                String returnOperator = rs.getString("returnOperator");
                String lendDate = rs.getString("lendDate");
                String returnDate = rs.getString("returnDate");

                // 未归还图书显示【未归还】
                if (returnDate == null) {
                    returnDate = "【未归还】";
                    returnOperator = "【未归还】";
                }

                System.out.println("读者：" + readerName);
                System.out.println("图书：" + bookname + " | 出版社：" + publisherName);
                System.out.println("借阅操作员：" + lendOperator + " | 借阅时间：" + lendDate);
                System.out.println("归还操作员：" + returnOperator + " | 归还时间：" + returnDate);
                System.out.println("--------------------------------------------------------");
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // ===================== 按日期查询借阅记录（题目要求） =====================
    public void printDateLendRecord(String date) throws DbException {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            // 查询指定日期的所有借阅记录（只匹配日期部分，忽略时间）
            String sql = "SELECT userId, barcode, lendDate, returnDate " +
                    "FROM beanlend " +
                    "WHERE DATE(lendDate) = '" + date + "'";

            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);

            // 时间格式化
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            while (rs.next()) {
                String readerId = rs.getString("userId");
                String bookBarcode = rs.getString("barcode");
                java.sql.Timestamp lendTime = rs.getTimestamp("lendDate");
                java.sql.Timestamp returnTime = rs.getTimestamp("returnDate");

                // 格式化借阅时间
                String lendDateStr = sdf.format(lendTime);

                // 归还时间：空=未归还，否则格式化
                String returnDateStr = (returnTime == null) ? "未归还" : sdf.format(returnTime);

                // 按题目格式输出
                System.out.println("readerId=" + readerId +
                        ",bookBarcode=" + bookBarcode +
                        ",lendDate=" + lendDateStr +
                        ",returnDate=" + returnDateStr);
            }

        } catch (Exception e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // ===================== 已归还借阅记录备份功能（实验要求） =====================
    /**
     * 备份所有已归还的借阅记录到备份表，并删除原表中的对应数据
     * 带完整事务控制，备份和删除要么同时成功，要么同时失败
     */
    public void backupReturnedRecords() throws BaseException {
        Connection conn = null;
        java.sql.PreparedStatement backupPst = null;
        java.sql.PreparedStatement deletePst = null;

        try {
            conn = DBUtil.getConnection();

            // 1. 关闭自动提交，开启事务
            conn.setAutoCommit(false);

            // 2. 备份所有已归还的借阅记录（returnDate不为空）
            String backupSql = "INSERT INTO beanlend_backup SELECT * FROM beanlend WHERE returnDate IS NOT NULL";
            backupPst = conn.prepareStatement(backupSql);
            int backupCount = backupPst.executeUpdate();

            // 3. 从原表中删除已备份的已归还记录
            String deleteSql = "DELETE FROM beanlend WHERE returnDate IS NOT NULL";
            deletePst = conn.prepareStatement(deleteSql);
            int deleteCount = deletePst.executeUpdate();

            // 4. 提交事务
            conn.commit();

            System.out.println("✅ 备份完成！共备份 " + backupCount + " 条已归还记录，删除原表 " + deleteCount + " 条记录");

        } catch (SQLException e) {
            // 5. 发生异常时回滚事务，保证数据一致性
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
            // 修正：使用BusinessException抛出自定义消息，和你原有代码风格一致
            throw new BusinessException("备份失败，事务已回滚：" + e.getMessage());
        } finally {
            // 6. 恢复自动提交状态，关闭所有资源
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                }
                if (backupPst != null) backupPst.close();
                if (deletePst != null) deletePst.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // ===================== 实验新增：根据读者ID查询累计借阅数量 =====================
    /**
     * 从读者借阅统计视图view_reader_static中查询指定读者的累计借阅数量
     * @param readerid 读者ID
     * @return 该读者的累计借阅总次数（从未借阅返回0）
     * @throws DbException 数据库异常
     */
    public int loadReaderLendCount(String readerid) throws DbException {
        Connection conn = null;
        PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            // 直接从预统计的视图查询，性能更优
            String sql = "SELECT lendCount FROM view_reader_static WHERE readerid = ?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, readerid);
            rs = pst.executeQuery();

            // 视图会包含所有读者，即使从未借阅也会返回lendCount=0
            if (rs.next()) {
                return rs.getInt("lendCount");
            }
            // 极端情况：读者不存在，返回0
            return 0;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil.close(conn, pst, rs);
        }
    }


    // 在BookLendManager类中添加此方法
    public Map<String, Integer> staticReaderBookCount() throws DbException {
        Map<String, Integer> resultMap = new HashMap<>();
        Connection conn = null;
        PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            // 只统计有未归还图书的读者，key为读者ID，value为未归还数量
            String sql = "SELECT userId, COUNT(*) AS unreturnCount " +
                    "FROM beanlend " +
                    "WHERE returnDate IS NULL " +
                    "GROUP BY userId";

            pst = conn.prepareStatement(sql);
            rs = pst.executeQuery();

            while (rs.next()) {
                String readerId = rs.getString("userId");
                int count = rs.getInt("unreturnCount");
                resultMap.put(readerId, count);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException e) { e.printStackTrace(); }
            try { if (pst != null) pst.close(); } catch (SQLException e) { e.printStackTrace(); }
            try { if (conn != null) conn.close(); } catch (SQLException e) { e.printStackTrace(); }
        }

        return resultMap;
    }



    public void lendBooks(String readerId, Collection<String> barcodes) throws DbException {
        // 前置参数校验
        if (readerId == null || readerId.isBlank() || barcodes == null || barcodes.isEmpty()) {
            throw new IllegalArgumentException("读者ID、图书条码集合不能为空");
        }
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false); // 关闭自动提交，开启事务保证批量原子性
            // 借阅表插入SQL：自动填充当前借阅时间，默认未归还、初始罚金0
            String sql = "INSERT INTO beanlend(readerId, barcode, lendDate, returnDate, penalSum) VALUES (?, ?, NOW(), NULL, 0.0)";
            pstmt = conn.prepareStatement(sql);
            // 批量添加任务
            for (String barcode : barcodes) {
                pstmt.setString(1, readerId);
                pstmt.setString(2, barcode);
                pstmt.addBatch();
            }
            pstmt.executeBatch(); // 批量执行插入
            conn.commit(); // 全部成功后提交事务
        } catch (SQLException e) {
            // 出现异常回滚事务，避免部分借阅成功
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            throw new DbException("批量借书操作失败", e);
        } finally {
            // 规范关闭数据库资源
            try { if (pstmt != null) pstmt.close(); } catch (SQLException e) { e.printStackTrace(); }
            try { if (conn != null) conn.close(); } catch (SQLException e) { e.printStackTrace(); }
        }
    }



    public void setPenalSum(String readerId, Map<String,Double> penalSums) throws DbException {
        // 前置参数校验
        if (readerId == null || readerId.isBlank() || penalSums == null || penalSums.isEmpty()) {
            throw new IllegalArgumentException("读者ID、罚金映射集合不能为空");
        }
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false); // 开启事务
            // 关键条件：仅修改【未归还】的图书（returnDate IS NULL）
            String sql = "UPDATE beanlend SET penalSum = ? WHERE readerId = ? AND barcode = ? AND returnDate IS NULL";
            pstmt = conn.prepareStatement(sql);
            // 遍历Map组装批量更新参数
            for (Map.Entry<String, Double> entry : penalSums.entrySet()) {
                pstmt.setDouble(1, entry.getValue());
                pstmt.setString(2, readerId);
                pstmt.setString(3, entry.getKey());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
            conn.commit();
        } catch (SQLException e) {
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            throw new DbException("批量设置罚金失败", e);
        } finally {
            try { if (pstmt != null) pstmt.close(); } catch (SQLException e) { e.printStackTrace(); }
            try { if (conn != null) conn.close(); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    // ===================== main 测试方法（包含原有测试+新增功能测试） =====================
    public static void main(String[] args) {
        BookLendManager bm = new BookLendManager();
        try {
            // 原有测试：查询指定日期的借阅记录
            String testDate = "2026-01-01";
            System.out.println("=== 测试1：查询 " + testDate + " 的借阅记录 ===");
            bm.printDateLendRecord(testDate);

            // 新增测试：查询读者累计借阅数量
            String testReaderId = "R0001"; // 替换为你数据库中真实存在的读者ID
            System.out.println("\n=== 测试2：查询读者累计借阅数量 ===");
            int lendCount = bm.loadReaderLendCount(testReaderId);
            System.out.println("读者【" + testReaderId + "】累计借阅图书：" + lendCount + " 次");

        } catch (DbException e) {
            System.out.println("❌ 测试失败：" + e.getMessage());
            e.printStackTrace();
        }
    }

}