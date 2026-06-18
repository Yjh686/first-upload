package cn.edu.zucc.booklib.control;

import cn.edu.zucc.booklib.model.BeanSystemUser;
import cn.edu.zucc.booklib.util.BaseException;
import cn.edu.zucc.booklib.util.BusinessException;
import cn.edu.zucc.booklib.util.DBUtil;
import cn.edu.zucc.booklib.util.DbException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SystemUserManager {
    public static BeanSystemUser currentUser = null;

    public List<BeanSystemUser> loadAllUsers(boolean withDeletedUser) throws BaseException {
        List<BeanSystemUser> result = new ArrayList<BeanSystemUser>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select userid,username,usertype,createDate from BeanSystemUser";
            if (!withDeletedUser)
                sql += " where removeDate is null ";
            sql += " order by userid";
            java.sql.Statement st = conn.createStatement();
            java.sql.ResultSet rs = st.executeQuery(sql);
            while (rs.next()) {
                BeanSystemUser u = new BeanSystemUser();
                u.setUserid(rs.getString(1));
                u.setUsername(rs.getString(2));
                u.setUsertype(rs.getString(3));
                u.setCreateDate(rs.getDate(4));
                result.add(u);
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

    public void createUser(BeanSystemUser user) throws BaseException {
        if (user.getUserid() == null || "".equals(user.getUserid()) || user.getUserid().length() > 20) {
            throw new BusinessException("登陆账号必须是1-20个字");
        }
        if (user.getUsername() == null || "".equals(user.getUsername()) || user.getUsername().length() > 50) {
            throw new BusinessException("账号名称必须是1-50个字");
        }
        if (!"管理员".equals(user.getUsertype()) && "借阅员".equals(user.getUsertype())) {
            throw new BusinessException("用户类别 必须是借阅员或管理员");
        }


        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from BeanSystemUser where userid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, user.getUserid());
            java.sql.ResultSet rs = pst.executeQuery();
            if (rs.next()) throw new BusinessException("登陆账号已经存在");
            rs.close();
            pst.close();
            sql = "insert into BeanSystemUser(userid,username,pwd,usertype,createDate) values(?,?,?,?,?)";
            pst = conn.prepareStatement(sql);
            pst.setString(1, user.getUserid());
            pst.setString(2, user.getUsername());
            user.setPwd(user.getUserid());//默认密码为账号
            pst.setString(3, user.getPwd());
            pst.setString(4, user.getUsertype());
            pst.setTimestamp(5, new java.sql.Timestamp(System.currentTimeMillis()));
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
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }
    }

    public void changeUserPwd(String userid, String oldPwd, String newPwd) throws BaseException {
        if (oldPwd == null) throw new BusinessException("原始密码不能为空");
        if (newPwd == null || "".equals(newPwd) || newPwd.length() > 16) throw new BusinessException("必须为1-16个字符");
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select pwd from BeanSystemUser where userid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, userid);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("登陆账号不 存在");
            if (!oldPwd.equals(rs.getString(1))) throw new BusinessException("原始密码错误");
            rs.close();
            pst.close();
            sql = "update BeanSystemUser set pwd=? where userid=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, newPwd);
            pst.setString(2, userid);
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
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }
    }

    public void resetUserPwd(String userid) throws BaseException {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select * from BeanSystemUser where userid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, userid);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("登陆账号不 存在");
            rs.close();
            pst.close();
            sql = "update BeanSystemUser set pwd=? where userid=?";
            pst = conn.prepareStatement(sql);
            pst.setString(1, userid);
            pst.setString(2, userid);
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
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
        }
    }

    // 限制删除有借阅记录用户的方法
    public void deleteUser(String userId) throws BaseException {
        // 业务校验
        if (userId == null || "".equals(userId)) {
            throw new BusinessException("用户ID不能为空");
        }

        Connection conn = null;
        java.sql.PreparedStatement checkPst = null;
        java.sql.PreparedStatement deletePst = null;
        java.sql.ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();

            // 第一步：检查该用户是否有借阅记录
            String checkSql = "SELECT COUNT(*) FROM beanlend WHERE userid=?";
            checkPst = conn.prepareStatement(checkSql);
            checkPst.setString(1, userId);
            rs = checkPst.executeQuery();

            if (rs.next() && rs.getInt(1) > 0) {
                throw new BusinessException("该用户有未完成的借阅记录，无法删除");
            }

            // 第二步：没有借阅记录，执行硬删除
            String deleteSql = "DELETE FROM beansystemuser WHERE userid=?";
            deletePst = conn.prepareStatement(deleteSql);
            deletePst.setString(1, userId);

            int affectedRows = deletePst.executeUpdate();
            if (affectedRows == 0) {
                throw new BusinessException("用户不存在，删除失败");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            // 关闭所有资源
            try {
                if (rs != null) rs.close();
                if (checkPst != null) checkPst.close();
                if (deletePst != null) deletePst.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public BeanSystemUser loadUser(String userid) throws BaseException {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "select userid,username,pwd,usertype,createDate,removeDate from BeanSystemUser where userid=?";
            java.sql.PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, userid);
            java.sql.ResultSet rs = pst.executeQuery();
            if (!rs.next()) throw new BusinessException("登陆账号不 存在");
            BeanSystemUser u = new BeanSystemUser();
            u.setUserid(rs.getString(1));
            u.setUsername(rs.getString(2));
            u.setPwd(rs.getString(3));
            u.setUsertype(rs.getString(4));
            u.setCreateDate(rs.getDate(5));
            u.setRemoveDate(rs.getDate(6));
            if (u.getRemoveDate() != null) throw new BusinessException("该账号已经被删除");
            rs.close();
            pst.close();
            return u;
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

    }


    // 利用PreparedStatement修改用户名称（匹配varchar类型的userid）
    public void modifyUserName(String userId, String newUserName) throws BaseException {
        // 业务校验
        if (userId == null || "".equals(userId)) {
            throw new BusinessException("用户ID不能为空");
        }
        if (newUserName == null || "".equals(newUserName) || newUserName.length() > 50) {
            throw new BusinessException("用户名称必须是1-50个字符");
        }

        Connection conn = null;
        java.sql.PreparedStatement pst = null;

        try {
            conn = DBUtil.getConnection();
            String sql = "UPDATE beansystemuser SET username=? WHERE userid=?";

            pst = conn.prepareStatement(sql);
            pst.setString(1, newUserName);
            pst.setString(2, userId); // 关键：用setString匹配varchar类型的userid

            int affectedRows = pst.executeUpdate();
            if (affectedRows == 0) {
                throw new BusinessException("用户不存在，修改失败");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            try {
                if (pst != null) pst.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) {
        SystemUserManager sum = new SystemUserManager();
        try {
            // 关键：userid传字符串"1"，不是数字1
            sum.modifyUserName("1", "超级管理员");
            System.out.println("✅ 用户名称修改成功！");
        } catch (BaseException e) {
            System.out.println("❌ 错误：" + e.getMessage());
        }
    }

}
