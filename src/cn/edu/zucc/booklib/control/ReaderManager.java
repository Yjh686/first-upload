package cn.edu.zucc.booklib.control;

import cn.edu.zucc.booklib.model.BeanBook;
import cn.edu.zucc.booklib.model.BeanReader;
import cn.edu.zucc.booklib.model.BeanReaderType;
import cn.edu.zucc.booklib.util.BaseException;
import cn.edu.zucc.booklib.util.BusinessException;
import cn.edu.zucc.booklib.util.DBUtil;
import cn.edu.zucc.booklib.util.DbException;
import cn.edu.zucc.booklib.util.PageData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
public class ReaderManager {
    // 读者类型相关方法不变，仍操作原表beanreadertype
    public List<BeanReaderType> loadAllReaderType() throws BaseException {
        List<BeanReaderType> result = new ArrayList<BeanReaderType>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select readerTypeId,readerTypeName,lendBookLimitted from beanreadertype order by readerTypeId";
            java.sql.Statement st = conn.createStatement();
            java.sql.ResultSet rs = st.executeQuery(sql);
            while (rs.next()) {
                int id = rs.getInt(1);
                String name = rs.getString(2);
                int n = rs.getInt(3);
                BeanReaderType rt = new BeanReaderType();
                rt.setReaderTypeId(id);
                rt.setReaderTypeName(name);
                rt.setLendBookLimitted(n);
                result.add(rt);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }
        return result;
    }

    public void createReaderType(BeanReaderType rt) throws BaseException {
        if (rt.getReaderTypeName() == null || "".equals(rt.getReaderTypeName()) || rt.getReaderTypeName().length() > 20) {
            throw new BusinessException("读者类别名称必须是1-20个字");
        }
        if (rt.getLendBookLimitted() < 0 || rt.getLendBookLimitted() > 100) {
            throw new BusinessException("借阅图书数量必须在0-100之间");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from beanreadertype where readerTypeName=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, rt.getReaderTypeName());
            java.sql.ResultSet rs = pst.executeQuery();
            if (rs.next()) throw new BusinessException("读者类别名称已经被占用");
            rs.close();
            pst.close();
            sql = "insert into beanreadertype(readerTypeName,lendBookLimitted) values(?,?)";
            pst = conn.prepareStatement(sql);
            pst.setString(1, rt.getReaderTypeName());
            pst.setInt(2, rt.getLendBookLimitted());
            pst.execute();
            pst.close();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }

    }

    public void modifyReaderType(BeanReaderType rt) throws BaseException {
        if (rt.getReaderTypeId() <= 0) {
            throw new BusinessException("读者类别ID必须是大于0的整数");
        }
        if (rt.getReaderTypeName() == null || "".equals(rt.getReaderTypeName()) || rt.getReaderTypeName().length() > 20) {
            throw new BusinessException("读者类别名称必须是1-20个字");
        }
        if (rt.getLendBookLimitted() < 0 || rt.getLendBookLimitted() > 100) {
            throw new BusinessException("借阅图书数量必须在0-100之间");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from beanreadertype where readerTypeId=" + rt.getReaderTypeId();
            java.sql.Statement st = conn.createStatement();
            java.sql.ResultSet rs = st.executeQuery(sql);
            if (!rs.next()) throw new BusinessException("读者类别不存在");
            rs.close();
            st.close();
            sql = "select * from beanreadertype where readerTypeName=? and readerTypeId<>" + rt.getReaderTypeId();
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, rt.getReaderTypeName());
            rs = pst.executeQuery();
            if (rs.next()) throw new BusinessException("读者类别名称已经被占用");
            rs.close();
            pst.close();
            sql = "update  beanreadertype set readerTypeName=?,lendBookLimitted=? where readerTypeId=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, rt.getReaderTypeName());
            pst.setInt(2, rt.getLendBookLimitted());
            pst.setInt(3, rt.getReaderTypeId());
            pst.execute();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }

    }

    public void deleteReaderType(int id) throws BaseException {
        if (id <= 0) {
            throw new BusinessException("读者类别ID必须是大于0的整数");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select readerTypeName from beanreadertype where readerTypeId=" + id;
            java.sql.Statement st = conn.createStatement();
            java.sql.ResultSet rs = st.executeQuery(sql);
            if (!rs.next()) throw new BusinessException("读者类别不存在");
            String readerTypeName = rs.getString(1);
            rs.close();
            sql = "select count(*) from beanreader where readerTypeId=" + id;
            rs = st.executeQuery(sql);
            rs.next();
            int n = rs.getInt(1);
            if (n > 0) throw new BusinessException("已经有" + n + "个读者是" + readerTypeName + "了，不能删除");
            st.execute("delete from beanreadertype where readerTypeId=" + id);
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }
    }

    // ====================== 以下是改造后的读者查询方法（全部改用view_reader视图） ======================

    // 搜索读者：改用view_reader视图，无需再写JOIN
    public List<BeanReader> searchReader(String keyword, int readerTypeId) throws BaseException {
        List<BeanReader> result = new ArrayList<BeanReader>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select readerid,readerName,readerTypeId,lendBookLimitted,createDate,creatorUserId,stopDate,stopUserId,readerTypeName" +
                    "  from view_reader where removeDate is null ";
            if (readerTypeId > 0) sql += " and readerTypeId=" + readerTypeId;
            if (keyword != null && !"".equals(keyword))
                sql += " and (readerid like ? or readerName like ?)";
            sql += " order by readerid";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            if (keyword != null && !"".equals(keyword)) {
                pst.setString(1, "%" + keyword + "%");
                pst.setString(2, "%" + keyword + "%");

            }

            java.sql.ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                BeanReader r = new BeanReader();
                r.setReaderid(rs.getString(1));
                r.setReaderName(rs.getString(2));
                r.setReaderTypeId(rs.getInt(3));
                r.setLendBookLimitted(rs.getInt(4));
                r.setCreateDate(rs.getDate(5));
                r.setCreatorUserId(rs.getString(6));
                r.setStopDate(rs.getDate(7));
                r.setStopUserId(rs.getString(8));
                r.setReaderTypeName(rs.getString(9));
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
                    e.printStackTrace();
                }
        }
        return result;

    }

    // 加载读者详情：改用view_reader视图
    public BeanReader loadReader(String readerid) throws DbException {
        Connection conn = null;
        java.sql.PreparedStatement pst = null;
        java.sql.PreparedStatement bookPst = null;
        java.sql.ResultSet rs = null;
        java.sql.ResultSet bookRs = null;

        try {
            conn = DBUtil.getConnection();

            // 改用view_reader视图，直接查询所有字段
            String sql = "select readerid,readerName,readerTypeId,lendBookLimitted,createDate,creatorUserId,stopDate,stopUserId,readerTypeName,removeDate" +
                    "  from view_reader where readerid=?";
            sql += " order by readerid";

            pst = conn.prepareStatement(sql);
            pst.setString(1, readerid);
            rs = pst.executeQuery();

            if (rs.next()) {
                BeanReader r = new BeanReader();
                r.setReaderid(rs.getString(1));
                r.setReaderName(rs.getString(2));
                r.setReaderTypeId(rs.getInt(3));
                r.setLendBookLimitted(rs.getInt(4));
                r.setCreateDate(rs.getDate(5));
                r.setCreatorUserId(rs.getString(6));
                r.setStopDate(rs.getDate(7));
                r.setStopUserId(rs.getString(8));
                r.setReaderTypeName(rs.getString(9));
                r.setRemoveDate(rs.getDate(10));

                // 未归还图书查询不变
                String bookSql = "SELECT b.barcode, b.bookname, b.pubid, b.price, b.state, b.in_time, p.publishername " +
                        " FROM beanbook b " +
                        " LEFT JOIN beanpublisher p ON b.pubid = p.pubid " +
                        " INNER JOIN beanlend lr ON b.barcode = lr.barcode " +
                        " WHERE lr.userId=? AND lr.returnDate IS NULL";

                bookPst = conn.prepareStatement(bookSql);
                bookPst.setString(1, readerid);
                bookRs = bookPst.executeQuery();

                List<BeanBook> unreturnedBooks = new ArrayList<BeanBook>();
                while (bookRs.next()) {
                    BeanBook book = new BeanBook();
                    book.setBarcode(bookRs.getString(1));
                    book.setBookname(bookRs.getString(2));
                    book.setPubid(bookRs.getString(3));
                    book.setPrice(bookRs.getDouble(4));
                    book.setState(bookRs.getString(5));
                    book.setInTime(bookRs.getTimestamp(6));
                    book.setPubName(bookRs.getString(7));
                    unreturnedBooks.add(book);
                }

                r.setUnreturnedBooks(unreturnedBooks);

                return r;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            try {
                if (bookRs != null) bookRs.close();
                if (rs != null) rs.close();
                if (bookPst != null) bookPst.close();
                if (pst != null) pst.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    // 查询读者总记录数：改用view_reader视图
    public int getReaderCount(String keyword, int readerTypeId) throws DbException {
        Connection conn = null;
        java.sql.PreparedStatement pst = null;
        java.sql.ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM view_reader ");
            sql.append(" WHERE removeDate IS NULL");

            if (readerTypeId > 0) {
                sql.append(" AND readerTypeId = ").append(readerTypeId);
            }
            if (keyword != null && !keyword.trim().isEmpty()) {
                sql.append(" AND (readerid LIKE ? OR readerName LIKE ?)");
            }

            pst = conn.prepareStatement(sql.toString());
            int paramIndex = 1;

            if (keyword != null && !keyword.trim().isEmpty()) {
                pst.setString(paramIndex++, "%" + keyword + "%");
                pst.setString(paramIndex++, "%" + keyword + "%");
            }

            rs = pst.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (pst != null) pst.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // 分页查询读者：改用view_reader视图
    public PageData<BeanReader> searchReader(String keyword, int readerTypeId, int currentPage, int pageSize) throws DbException {
        Connection conn = null;
        java.sql.PreparedStatement pst = null;
        java.sql.ResultSet rs = null;

        try {
            int totalCount = getReaderCount(keyword, readerTypeId);

            conn = DBUtil.getConnection();
            StringBuilder sql = new StringBuilder("SELECT readerid, readerName, readerTypeId, lendBookLimitted, ");
            sql.append(" createDate, creatorUserId, stopDate, stopUserId, readerTypeName, removeDate ");
            sql.append(" FROM view_reader ");
            sql.append(" WHERE removeDate IS NULL");

            if (readerTypeId > 0) {
                sql.append(" AND readerTypeId = ").append(readerTypeId);
            }
            if (keyword != null && !keyword.trim().isEmpty()) {
                sql.append(" AND (readerid LIKE ? OR readerName LIKE ?)");
            }

            sql.append(" ORDER BY readerid LIMIT ? OFFSET ?");

            pst = conn.prepareStatement(sql.toString());
            int paramIndex = 1;

            if (keyword != null && !keyword.trim().isEmpty()) {
                pst.setString(paramIndex++, "%" + keyword + "%");
                pst.setString(paramIndex++, "%" + keyword + "%");
            }

            pst.setInt(paramIndex++, pageSize);
            pst.setInt(paramIndex++, (currentPage - 1) * pageSize);

            rs = pst.executeQuery();

            List<BeanReader> readerList = new ArrayList<>();
            while (rs.next()) {
                BeanReader r = new BeanReader();
                r.setReaderid(rs.getString(1));
                r.setReaderName(rs.getString(2));
                r.setReaderTypeId(rs.getInt(3));
                r.setLendBookLimitted(rs.getInt(4));
                r.setCreateDate(rs.getDate(5));
                r.setCreatorUserId(rs.getString(6));
                r.setStopDate(rs.getDate(7));
                r.setStopUserId(rs.getString(8));
                r.setReaderTypeName(rs.getString(9));
                r.setRemoveDate(rs.getDate(10));
                readerList.add(r);
            }

            return new PageData<>(currentPage, pageSize, totalCount, readerList);

        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (pst != null) pst.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public PageData<BeanReader> listReadersByPage(int currentPage, int pageSize) throws DbException {
        return searchReader(null, 0, currentPage, pageSize);
    }

    // ====================== 以下是读者更新方法（仍操作原表beanreader，不变） ======================

    public void createReader(BeanReader r) throws BaseException {
        if (r.getReaderTypeId() <= 0) {
            throw new BusinessException("必须指定读者类别");
        }
        if (r.getReaderid() == null || "".equals(r.getReaderid()) || r.getReaderid().length() > 20) {
            throw new BusinessException("读者证号必须是1-20个字");
        }
        if (r.getReaderName() == null || "".equals(r.getReaderName()) || r.getReaderName().length() > 20) {
            throw new BusinessException("读者姓名必须是1-20个字");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select lendBookLimitted from beanreadertype where readerTypeId=" + r.getReaderTypeId();
            java.sql.Statement st = conn.createStatement();
            java.sql.ResultSet rs = st.executeQuery(sql);
            if (!rs.next()) throw new BusinessException("读者类别不存在");
            int lendBookLimitted = rs.getInt(1);
            rs.close();
            st.close();
            sql = "select * from beanreader where readerid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, r.getReaderid());
            rs = pst.executeQuery();
            if (rs.next()) throw new BusinessException("读者编号已经被占用");
            rs.close();
            pst.close();
            sql = "insert into beanreader(readerid,readerName,readerTypeId,lendBookLimitted,createDate,creatorUserId) values(?,?,?,?,?,?)";
            pst = conn.prepareStatement(sql);
            pst.setString(1, r.getReaderid());
            pst.setString(2, r.getReaderName());
            pst.setInt(3, r.getReaderTypeId());
            pst.setInt(4, lendBookLimitted);
            pst.setTimestamp(5, new java.sql.Timestamp(System.currentTimeMillis()));
            r.setCreatorUserId(SystemUserManager.currentUser.getUserid());
            pst.setString(6, r.getCreatorUserId());
            pst.execute();
            pst.close();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }

    }

    public void renameReader(String id, String name) throws BaseException {
        if (id == null || "".equals(id) || id.length() > 20) {
            throw new BusinessException("读者证号必须是1-20个字");
        }
        if (name == null || "".equals(name) || name.length() > 20) {
            throw new BusinessException("读者姓名必须是1-20个字");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from beanreader where readerid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, id);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("读者不存在");
            if (rs.getDate("removeDate") != null) throw new BusinessException("读者已经注销");
            rs.close();
            pst.close();
            sql = "update beanreader set readerName=? where readerid=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, name);
            pst.setString(2, id);
            pst.execute();
            pst.close();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }
    }

    public void changeReaderType(String id, int readerTypeId) throws BaseException {
        if (id == null || "".equals(id) || id.length() > 20) {
            throw new BusinessException("读者证号必须是1-20个字");
        }
        if (readerTypeId < 0) {
            throw new BusinessException("读者类别编号不存在");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from beanreader where readerid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, id);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("读者不存在");
            if (rs.getDate("removeDate") != null) throw new BusinessException("读者已经注销");
            if (rs.getInt("readerTypeId") == readerTypeId) throw new BusinessException("没有改变读者类别");
            rs.close();
            pst.close();
            sql = "select lendBookLimitted from beanreadertype where readerTypeId=" + readerTypeId;
            java.sql.Statement st = conn.createStatement();
            rs = st.executeQuery(sql);
            if (!rs.next()) throw new BusinessException("读者类别不存在");
            int lendBookLimitted = rs.getInt(1);

            sql = "update beanreader set readerTypeId=?,lendBookLimitted=? where readerid=?";
            pst = conn.prepareStatement(sql);
            pst.setInt(1, readerTypeId);
            pst.setInt(2, lendBookLimitted);
            pst.setString(3, id);
            pst.execute();
            pst.close();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }
    }

    public void stopReader(String id, String doUserId) throws BaseException {
        if (id == null || "".equals(id) || id.length() > 20) {
            throw new BusinessException("读者证号必须是1-20个字");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from beanreader where readerid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, id);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("读者不存在");
            if (rs.getDate("removeDate") != null) throw new BusinessException("读者已经注销");
            if (rs.getDate("stopDate") != null) throw new BusinessException("该读者已经挂失");
            rs.close();
            pst.close();
            sql = "update beanreader set stopDate=?,stopUserId=? where readerid=?";
            pst = conn.prepareStatement(sql);
            pst.setTimestamp(1, new java.sql.Timestamp(System.currentTimeMillis()));
            pst.setString(2, doUserId);
            pst.setString(3, id);
            pst.execute();
            pst.close();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }
    }

    public void reuseReader(String id, String doUserId) throws BaseException {
        if (id == null || "".equals(id) || id.length() > 20) {
            throw new BusinessException("读者证号必须是1-20个字");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from beanreader where readerid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, id);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("读者不存在");
            if (rs.getDate("removeDate") != null) throw new BusinessException("读者已经注销");
            if (rs.getDate("stopDate") == null) throw new BusinessException("该读者未挂失");
            rs.close();
            pst.close();
            sql = "update beanreader set stopDate=null,stopUserId=? where readerid=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, doUserId);
            pst.setString(2, id);
            pst.execute();
            pst.close();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }
    }

    public void removeReader(String id, String doUserId) throws BaseException {
        if (id == null || "".equals(id) || id.length() > 20) {
            throw new BusinessException("读者证号必须是1-20个字");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from beanreader where readerid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, id);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("读者不存在");
            if (rs.getDate("removeDate") != null) throw new BusinessException("读者已经注销");
            rs.close();
            pst.close();
            sql = "update beanreader set removeDate=?,removerUserId=? where readerid=?";
            pst = conn.prepareStatement(sql);
            pst.setTimestamp(1, new java.sql.Timestamp(System.currentTimeMillis()));
            pst.setString(2, doUserId);
            pst.setString(3, id);
            pst.execute();
            pst.close();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }
    }
    public Map<String, Integer> staticTypeReaderCount() throws DbException {
        Map<String, Integer> resultMap = new HashMap<>();
        Connection conn = null;
        PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            // 关联读者类别表和读者表，统计每个类别的读者数量（包含无读者的类别，数量为0）
            String sql = "SELECT rt.readerTypeName, COUNT(r.readerid) AS readerCount " +
                    "FROM beanreadertype rt " +
                    "LEFT JOIN beanreader r ON rt.readerTypeId = r.readerTypeId " +
                    "GROUP BY rt.readerTypeId, rt.readerTypeName";

            pst = conn.prepareStatement(sql);
            rs = pst.executeQuery();

            while (rs.next()) {
                String typeName = rs.getString("readerTypeName");
                int count = rs.getInt("readerCount");
                resultMap.put(typeName, count);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            // 按顺序关闭资源
            try { if (rs != null) rs.close(); } catch (SQLException e) { e.printStackTrace(); }
            try { if (pst != null) pst.close(); } catch (SQLException e) { e.printStackTrace(); }
            try { if (conn != null) conn.close(); } catch (SQLException e) { e.printStackTrace(); }
        }

        return resultMap;
    }

    // ====================== main测试方法不变 ======================
    public static void main(String[] args) {
        ReaderManager rm = new ReaderManager();
        try {
            String testReaderId = "R0001";
            BeanReader reader = rm.loadReader(testReaderId);

            if (reader == null) {
                System.out.println("❌ 读者 " + testReaderId + " 不存在");
                return;
            }

            System.out.println("==================================================");
            System.out.println("                    读者基本信息                    ");
            System.out.println("==================================================");
            System.out.println("读者编号：" + reader.getReaderid());
            System.out.println("读者姓名：" + reader.getReaderName());
            System.out.println("读者类型：" + reader.getReaderTypeName());
            System.out.println("借阅限额：" + reader.getLendBookLimitted() + " 本");

            System.out.println("\n==================================================");
            System.out.println("                    未归还图书                    ");
            System.out.println("==================================================");

            java.util.List<BeanBook> unreturnedBooks = reader.getUnreturnedBooks();

            if (unreturnedBooks.isEmpty()) {
                System.out.println("✅ 该读者没有未归还的图书");
            } else {
                System.out.println("共 " + unreturnedBooks.size() + " 本未归还：");
                System.out.println("--------------------------------------------------");
                for (int i = 0; i < unreturnedBooks.size(); i++) {
                    BeanBook book = unreturnedBooks.get(i);
                    System.out.println((i+1) + ". 图书条码：" + book.getBarcode());
                    System.out.println("   图书名称：" + book.getBookname());
                    System.out.println("   出版社：" + book.getPubName());
                    System.out.println("--------------------------------------------------");
                }
            }

        } catch (DbException e) {
            System.out.println("❌ 查询失败：" + e.getMessage());
            e.printStackTrace();
        }
    }

}