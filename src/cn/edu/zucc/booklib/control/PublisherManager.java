package cn.edu.zucc.booklib.control;

import cn.edu.zucc.booklib.model.BeanPublisher;
import cn.edu.zucc.booklib.util.BaseException;
import cn.edu.zucc.booklib.util.BusinessException;
import cn.edu.zucc.booklib.util.DBUtil;
import cn.edu.zucc.booklib.util.DbException;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PublisherManager {
    public List<BeanPublisher> loadAllPublisher() throws BaseException {
        List<BeanPublisher> result = new ArrayList<BeanPublisher>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select pubid,publisherName,address from beanpublisher order by pubid";
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);
            while (rs.next()) {
                BeanPublisher p = new BeanPublisher();
                p.setPubid(rs.getString(1));
                p.setPublisherName(rs.getString(2));
                p.setAddress(rs.getString(3));
                result.add(p);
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

    // ===================== 【作业要求新增：按名称精确查询出版社】 =====================
    public BeanPublisher loadPubByName(String name) throws BaseException {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.createStatement();

            // 精确查询（完全匹配），使用 Statement
            String sql = "SELECT pubid,publisherName,address FROM beanpublisher WHERE publisherName='" + name + "'";
            rs = stmt.executeQuery(sql);

            if (rs.next()) {
                BeanPublisher pub = new BeanPublisher();
                pub.setPubid(rs.getString("pubid"));
                pub.setPublisherName(rs.getString("publisherName"));
                pub.setAddress(rs.getString("address"));
                return pub;
            } else {
                // 找不到返回 null（题目要求）
                return null;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (Exception e) {
            }
        }
    }
    // ===================== 替换为Statement实现（保留所有原有校验） =====================
    public void createPublisher(BeanPublisher p) throws BaseException {
        // 完全保留你原有的所有业务校验
        if (p.getPubid() == null || "".equals(p.getPubid()) || p.getPubid().length() > 20) {
            throw new BusinessException("出版社编号必须是1-20个字");
        }
        if (p.getPublisherName() == null || "".equals(p.getPublisherName()) || p.getPublisherName().length() > 50) {
            throw new BusinessException("出版社名称必须是1-50个字");
        }
        if (p.getAddress() == null || "".equals(p.getAddress()) || p.getAddress().length() > 100) {
            throw new BusinessException("出版地址必须是1-100个字");
        }

        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.createStatement();

            // 1. 检查出版社编号是否已存在（Statement拼接SQL）
            String checkIdSql = "SELECT * FROM beanpublisher WHERE pubid='" + p.getPubid() + "'";
            rs = stmt.executeQuery(checkIdSql);
            if (rs.next()) {
                throw new BusinessException("出版社编号已经被占用");
            }
            rs.close();

            // 2. 检查出版社名称是否已存在（保留你原有的名称唯一校验）
            String checkNameSql = "SELECT * FROM beanpublisher WHERE publisherName='" + p.getPublisherName() + "'";
            rs = stmt.executeQuery(checkNameSql);
            if (rs.next()) {
                throw new BusinessException("出版社名称已经存在");
            }
            rs.close();

            // 3. Statement执行INSERT插入
            String insertSql = "INSERT INTO beanpublisher(pubid, publisherName, address) " +
                    "VALUES('" + p.getPubid() + "', '" + p.getPublisherName() + "', '" + p.getAddress() + "')";
            stmt.executeUpdate(insertSql);

        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            // 补充关闭Statement和ResultSet资源
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }



    public void modifyPublisher(BeanPublisher p) throws BaseException {
        if (p.getPubid() == null || "".equals(p.getPubid()) || p.getPubid().length() > 20) {
            throw new BusinessException("出版社编号必须是1-20个字");
        }
        if (p.getPublisherName() == null || "".equals(p.getPublisherName()) || p.getPublisherName().length() > 50) {
            throw new BusinessException("出版社名称必须是1-50个字");
        }
        if (p.getAddress() == null || "".equals(p.getAddress()) || p.getAddress().length() > 100) {
            throw new BusinessException("出版地址必须是1-100个字");
        }

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from beanpublisher where pubid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, p.getPubid());
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("出版社不存在");
            rs.close();
            pst.close();
            sql = "select * from beanpublisher where publisherName=? and pubid<>?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, p.getPublisherName());
            pst.setString(2, p.getPubid());
            rs = pst.executeQuery();
            if (rs.next()) throw new BusinessException("同名出版社已经存在");
            rs.close();
            pst.close();
            sql = "update beanpublisher set publisherName=?,address=? where pubid=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, p.getPublisherName());
            pst.setString(2, p.getAddress());
            pst.setString(3, p.getPubid());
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

    public void deletePublisher(String id) throws BaseException {
        if (id == null || "".equals(id) || id.length() > 20) {
            throw new BusinessException("出版社编号必须是1-20个字");
        }
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select publisherName from beanpublisher where pubid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, id);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("出版社不存在");
            String publisherName = rs.getString(1);
            rs.close();
            pst.close();
            sql = "select count(*) from BeanBook where pubid=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, id);
            rs = pst.executeQuery();
            rs.next();
            int n = rs.getInt(1);
            pst.close();
            if (n > 0) throw new BusinessException("已经有" + n + "本图书的出版社是" + publisherName + "了，不能删除");
            pst = conn.prepareStatement("delete from beanpublisher where pubid=?");
            pst.setString(1, id);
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

    // ===================== 【作业要求：清空并重新写 main 函数】 =====================


    public List<BeanPublisher> searchPubsByName(String name)throws BaseException{
        List<BeanPublisher> pubList = new ArrayList<>();
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try{
            //沿用项目DBUtil，和你loadAll写法统一
            conn = DBUtil.getConnection();
            //模糊查询 %关键字% 包含匹配
            String sql = "select pubid,publisherName,address from beanpublisher where publisherName like '%"+name+"%'";
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);
            while(rs.next()){
                BeanPublisher pub = new BeanPublisher();
                pub.setPubid(rs.getString("pubid"));
                pub.setPublisherName(rs.getString("publisherName"));
                pub.setAddress(rs.getString("address"));
                pubList.add(pub);
            }
        }catch(SQLException e){
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        }finally{
            try {
                if(rs!=null) rs.close();
                if(stmt!=null) stmt.close();
                if(conn!=null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return pubList;
    }
    // ===================== 实验要求：PreparedStatement模糊查询出版社 =====================
    public List<BeanPublisher> searchPublisher(String keyword) throws BaseException {
        List<BeanPublisher> pubList = new ArrayList<>();
        Connection conn = null;
        java.sql.PreparedStatement pst = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            // PreparedStatement用?占位符，防止SQL注入
            String sql = "SELECT pubid, publisherName, address FROM beanpublisher " +
                    "WHERE publisherName LIKE ? OR address LIKE ?";

            pst = conn.prepareStatement(sql);
            // 设置模糊查询参数：%关键字% 包含匹配
            String likeKeyword = "%" + keyword + "%";
            pst.setString(1, likeKeyword);
            pst.setString(2, likeKeyword);

            rs = pst.executeQuery();

            // 封装结果集
            while (rs.next()) {
                BeanPublisher pub = new BeanPublisher();
                pub.setPubid(rs.getString("pubid"));
                pub.setPublisherName(rs.getString("publisherName"));
                pub.setAddress(rs.getString("address"));
                pubList.add(pub);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            // 关闭资源
            try {
                if (rs != null) rs.close();
                if (pst != null) pst.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return pubList;
    }

    // ===================== main测试函数 =====================
    public static void main(String[] args) {
        PublisherManager pm = new PublisherManager();
        try {
            // 测试添加新出版社
            BeanPublisher newPub = new BeanPublisher();
            newPub.setPubid("P003");
            newPub.setPublisherName("机械工业出版社");
            newPub.setAddress("北京市西城区百万庄大街22号");
            pm.createPublisher(newPub);
            System.out.println("✅ 出版社添加成功！");

            // 测试重复编号（预期抛出异常）
            BeanPublisher dupIdPub = new BeanPublisher();
            dupIdPub.setPubid("P003");
            dupIdPub.setPublisherName("测试出版社");
            dupIdPub.setAddress("测试地址");
            pm.createPublisher(dupIdPub);

        } catch (BaseException e) {
            System.out.println("❌ 错误：" + e.getMessage());
        }
    }
}


