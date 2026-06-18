package cn.edu.zucc.booklib.control;
import java.util.HashMap;
import java.util.Map;
import cn.edu.zucc.booklib.model.BeanBook;
import cn.edu.zucc.booklib.util.BaseException;
import cn.edu.zucc.booklib.util.BusinessException;
import cn.edu.zucc.booklib.util.DBUtil;
import cn.edu.zucc.booklib.util.DBUtil2;
import cn.edu.zucc.booklib.util.DbException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BookManager {
    // 修正：支持按关键词和状态双条件搜索，改用view_book视图
    public List<BeanBook> searchBooks(String keyword, String state) throws DbException {
        List<BeanBook> result = new ArrayList<BeanBook>();
        Connection conn = null;
        PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            // 基础SQL：直接查询视图，无需再写JOIN
            StringBuilder sql = new StringBuilder("SELECT * FROM view_book WHERE 1=1");

            // 动态拼接条件
            if (keyword != null && !"".equals(keyword)) {
                sql.append(" AND (barcode LIKE ? OR bookname LIKE ?)");
            }
            if (state != null && !"".equals(state)) {
                sql.append(" AND state = ?");
            }
            sql.append(" ORDER BY barcode");

            pst = conn.prepareStatement(sql.toString());
            int paramIndex = 1;

            // 设置参数
            if (keyword != null && !"".equals(keyword)) {
                pst.setString(paramIndex++, "%" + keyword + "%");
                pst.setString(paramIndex++, "%" + keyword + "%");
            }
            if (state != null && !"".equals(state)) {
                pst.setString(paramIndex++, state);
            }

            rs = pst.executeQuery();

            while (rs.next()) {
                BeanBook b = new BeanBook();
                b.setBarcode(rs.getString("barcode"));
                b.setBookname(rs.getString("bookname"));
                b.setPubid(rs.getString("pubid"));
                b.setPrice(rs.getDouble("price"));
                b.setState(rs.getString("state"));
                b.setInTime(rs.getTimestamp("in_time"));
                b.setPubName(rs.getString("publisherName")); // 直接从视图获取出版社名称
                result.add(b);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil2.close(conn, pst, rs);
        }
        return result;
    }

    // 新增图书：仍操作原基表beanbook
    public void createBook(BeanBook b) throws BaseException {
        if (b.getBarcode() == null || "".equals(b.getBarcode()) || b.getBarcode().length() > 20) {
            throw new BusinessException("条码必须是1-20个字");
        }
        if (b.getBookname() == null || "".equals(b.getBookname()) || b.getBookname().length() > 50) {
            throw new BusinessException("图书名称必须是1-50个字");
        }

        Connection conn = null;
        PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            String sql = "select * from beanbook where barcode=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, b.getBarcode());
            rs = pst.executeQuery();

            if (rs.next()) throw new BusinessException("条码已经被占用");

            rs.close();
            pst.close();

            sql = "insert into beanbook(barcode,bookname,pubid,price,state) values(?,?,?,?,'在库')";
            pst = conn.prepareStatement(sql);
            pst.setString(1, b.getBarcode());
            pst.setString(2, b.getBookname());
            pst.setString(3, b.getPubid());
            pst.setDouble(4, b.getPrice());
            pst.execute();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil2.close(conn, pst, rs);
        }
    }

    // 修改图书：仍操作原基表beanbook
    public void modifyBook(BeanBook b) throws BaseException {
        if (b.getBookname() == null || "".equals(b.getBookname()) || b.getBookname().length() > 50) {
            throw new BusinessException("图书名称必须是1-50个字");
        }

        Connection conn = null;
        PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            String sql = "select * from beanbook where barcode=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, b.getBarcode());
            rs = pst.executeQuery();

            if (!rs.next()) throw new BusinessException("图书不存在");
            rs.close();
            pst.close();

            sql = "update beanbook set bookname=?,pubid=?,price=?,state=? where barcode=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, b.getBookname());
            pst.setString(2, b.getPubid());
            pst.setDouble(3, b.getPrice());
            pst.setString(4, b.getState());
            pst.setString(5, b.getBarcode());
            pst.execute();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil2.close(conn, pst, rs);
        }
    }

    // 加载图书详情：改用view_book视图
    public BeanBook loadBook(String barcode) throws DbException {
        Connection conn = null;
        PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            // 直接查询视图，无需JOIN
            String sql = "SELECT * FROM view_book WHERE barcode=?";

            pst = conn.prepareStatement(sql);
            pst.setString(1, barcode);
            rs = pst.executeQuery();

            if (rs.next()) {
                BeanBook b = new BeanBook();
                b.setBarcode(rs.getString("barcode"));
                b.setBookname(rs.getString("bookname"));
                b.setPubid(rs.getString("pubid"));
                b.setPrice(rs.getDouble("price"));
                b.setState(rs.getString("state"));
                b.setInTime(rs.getTimestamp("in_time"));
                b.setPubName(rs.getString("publisherName")); // 从视图获取出版社名称
                return b;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil2.close(conn, pst, rs);
        }
        return null;
    }

    // ===================== 以下是实验要求新增的 4 个方法 =====================
    // 返回该出版社的图书数量：改用view_book视图
    public int getBookCount(String pubid) throws BaseException {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            String sql = "SELECT COUNT(*) FROM view_book WHERE pubid='"+pubid+"'";
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);

            if(rs.next()){
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil2.close(conn, stmt, rs);
        }
        return 0;
    }

    // 返回图书表中出现过的出版社数量：改用view_book视图
    public int getPublisherCount() throws BaseException {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            String sql = "SELECT COUNT(DISTINCT pubid) FROM view_book";
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);

            if(rs.next()){
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil2.close(conn, stmt, rs);
        }
        return 0;
    }

    // 返回没有图书的出版社数量：保持原逻辑（操作beanpublisher和beanbook）
    public int getNoneBookPublisherCount() throws BaseException {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            String sql = "SELECT COUNT(*) FROM beanpublisher WHERE pubid NOT IN (SELECT pubid FROM beanbook)";
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);

            if(rs.next()){
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil2.close(conn, stmt, rs);
        }
        return 0;
    }

    // 返回图书的平均价格：改用view_book视图
    public double getBookAvgPrice() throws BaseException {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            String sql = "SELECT AVG(price) FROM view_book";
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);

            if(rs.next()){
                return rs.getDouble(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil2.close(conn, stmt, rs);
        }
        return 0.0;
    }

    // 借阅TOP5图书：保持原逻辑（关联借阅表和图书表）
    public void showTop5Books() {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            //关联借阅、图书，分组统计次数，降序取前5
            String sql = "SELECT b.bookname,COUNT(l.barcode) AS borrowCount " +
                    "FROM beanlend l LEFT JOIN beanbook b ON l.barcode = b.barcode " +
                    "GROUP BY b.barcode,b.bookname ORDER BY borrowCount DESC LIMIT 5";
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);

            System.out.println("=========借阅TOP5图书=========");
            int num = 1;
            while(rs.next()){
                String bookName = rs.getString("bookname");
                int count = rs.getInt("borrowCount");
                System.out.println(num+"、图书："+bookName+"  借阅次数："+count);
                num++;
            }
        } catch(Exception e) {
            e.printStackTrace();
        } finally {
            DBUtil2.close(conn, stmt, rs);
        }
    }

    // 借阅TOP5出版社：改用view_book视图，简化三表连接为两表连接
    public void showTop5Publisher() {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil2.getConnection();
            // 简化：借阅表直接关联视图，视图已包含出版社信息
            String sql = "SELECT b.publisherName," +
                    "COUNT(l.barcode) AS totalBorrow," +       //总借阅次数
                    "COUNT(DISTINCT b.barcode) AS bookCount " +//被借阅不同图书数量
                    "FROM beanlend l " +
                    "LEFT JOIN view_book b ON l.barcode = b.barcode " +
                    "GROUP BY b.pubid,b.publisherName " +
                    "ORDER BY totalBorrow DESC LIMIT 5";
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);

            System.out.println("\n=========借阅TOP5出版社=========");
            int num =1;
            while(rs.next()){
                String pubName = rs.getString("publisherName");
                int totalBor = rs.getInt("totalBorrow");
                int bookCnt = rs.getInt("bookCount");
                System.out.println(num+"、出版社："+pubName+" | 总借阅："+totalBor+"次 | 被借图书种类："+bookCnt+"本");
                num++;
            }
        } catch(Exception e) {
            e.printStackTrace();
        } finally {
            DBUtil2.close(conn, stmt, rs);
        }
    }


    // 在BookManager类中添加此方法
    public Map<String, Double> staticPublisherBookAvgPrice() throws DbException {
        Map<String, Double> resultMap = new HashMap<>();
        Connection conn = null;
        PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            // 关联出版社表和图书表，统计每个出版社的图书平均价格（无图书的出版社平均价格为0.0）
            String sql = "SELECT p.publishername, IFNULL(AVG(b.price), 0.0) AS avgPrice " +
                    "FROM beanpublisher p " +
                    "LEFT JOIN beanbook b ON p.pubid = b.pubid " +
                    "GROUP BY p.pubid, p.publishername";

            pst = conn.prepareStatement(sql);
            rs = pst.executeQuery();

            while (rs.next()) {
                String publisherName = rs.getString("publishername");
                double avgPrice = rs.getDouble("avgPrice");
                resultMap.put(publisherName, avgPrice);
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

    // ====================== C3P0性能测试main方法（完全保留） ======================
    public static void main(String[] args) {
        BookManager bm = new BookManager();
        int bookCount = 1000;

        System.out.println("=== C3P0连接池性能对比测试 ===");

        // 先跑直连测试（避免C3P0占用连接影响它）
        System.out.println("测试1：使用原DBUtil（每次新建连接）");
        long startTime1 = System.currentTimeMillis();
        try {
            // 清空图书表
            Connection conn = null;
            Statement stmt = null;
            try {
                conn = DBUtil.getConnection();
                stmt = conn.createStatement();
                stmt.execute("DELETE FROM beanbook");
            } catch (SQLException e) {
                e.printStackTrace();
            } finally {
                DBUtil.close(conn, stmt);
            }

            // 循环添加图书
            for (int i = 1; i <= bookCount; i++) {
                BeanBook book = new BeanBook();
                book.setBarcode("T" + String.format("%04d", i));
                book.setBookname("测试图书" + i);
                book.setPubid("P001");
                book.setPrice(29.9);
                bm.createBookWithDBUtil(book);

                if (i % 100 == 0) System.out.println("  已添加 " + i + " 本");
            }
        } catch (BaseException e) {
            e.printStackTrace();
        }
        long endTime1 = System.currentTimeMillis();
        long time1 = endTime1 - startTime1;
        System.out.println("原DBUtil耗时：" + time1 + " 毫秒");

        // 再跑C3P0测试
        System.out.println("\n测试2：使用C3P0连接池DBUtil2");
        long startTime2 = System.currentTimeMillis();
        try {
            // 清空图书表
            Connection conn = null;
            Statement stmt = null;
            try {
                conn = DBUtil2.getConnection();
                stmt = conn.createStatement();
                stmt.execute("DELETE FROM beanbook");
            } catch (SQLException e) {
                e.printStackTrace();
            } finally {
                DBUtil2.close(conn, stmt);
            }

            // 循环添加图书
            for (int i = 1; i <= bookCount; i++) {
                BeanBook book = new BeanBook();
                book.setBarcode("T" + String.format("%04d", i));
                book.setBookname("测试图书" + i);
                book.setPubid("P001");
                book.setPrice(29.9);
                bm.createBook(book);

                if (i % 100 == 0) System.out.println("  已添加 " + i + " 本");
            }
        } catch (BaseException e) {
            e.printStackTrace();
        }
        long endTime2 = System.currentTimeMillis();
        long time2 = endTime2 - startTime2;
        System.out.println("C3P0耗时：" + time2 + " 毫秒");

        // 对比结果
        System.out.println("\n=== 最终性能对比 ===");
        System.out.println("原DBUtil耗时：" + time1 + " 毫秒");
        System.out.println("C3P0连接池耗时：" + time2 + " 毫秒");
        if (time2 < time1) {
            System.out.println("✅ C3P0连接池更快！性能提升约：" +
                    String.format("%.1f", ((double)(time1 - time2)/time1 * 100)) + "%");
        } else {
            System.out.println("❌ 连接池比普通连接慢，检查连接池配置和连接是否正确归还！");
        }
    }

    // 保留原DBUtil的createBook方法用于对比测试（完全保留）
    public void createBookWithDBUtil(BeanBook b) throws BaseException {
        if (b.getBarcode() == null || "".equals(b.getBarcode()) || b.getBarcode().length() > 20) {
            throw new BusinessException("条码必须是1-20个字");
        }
        if (b.getBookname() == null || "".equals(b.getBookname()) || b.getBookname().length() > 50) {
            throw new BusinessException("图书名称必须是1-50个字");
        }

        Connection conn = null;
        PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            String sql = "select * from beanbook where barcode=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, b.getBarcode());
            rs = pst.executeQuery();

            if (rs.next()) throw new BusinessException("条码已经被占用");
            rs.close();
            pst.close();

            sql = "insert into beanbook(barcode,bookname,pubid,price,state) values(?,?,?,?,'在库')";
            pst = conn.prepareStatement(sql);
            pst.setString(1, b.getBarcode());
            pst.setString(2, b.getBookname());
            pst.setString(3, b.getPubid());
            pst.setDouble(4, b.getPrice());
            pst.execute();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            DBUtil.close(conn, pst, rs);
        }
    }
}