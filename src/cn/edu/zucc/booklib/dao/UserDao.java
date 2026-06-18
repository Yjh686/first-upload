package cn.edu.zucc.booklib.dao;

import cn.edu.zucc.booklib.model.BeanBook;
import cn.edu.zucc.booklib.model.BeanSystemUser;
import cn.edu.zucc.booklib.util.DBUtil;
import cn.edu.zucc.booklib.util.BaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class UserDao {
    public BeanSystemUser loadUser(String uname) throws BaseException{
        Connection conn=null;
        PreparedStatement pst=null;
        ResultSet rs=null;
        try {
            conn=DBUtil.getConnection();
            //直接写死表名beansystemuser
            String sql="select * from beansystemuser where username=?";
            pst=conn.prepareStatement(sql);
            pst.setString(1,uname);
            rs=pst.executeQuery();
            if(rs.next()){
                BeanSystemUser u=new BeanSystemUser();
                u.setUserid(rs.getString("userid"));
                u.setPwd(rs.getString("pwd"));
                return u;
            }else{
                throw new BaseException("用户名不存在");
            }
        }catch (Exception e){
            e.printStackTrace(); //报错会打印在下方黑框！
            throw new BaseException("异常");
        }finally {
            try {if(rs!=null) rs.close();}catch (Exception e){}
            try {if(pst!=null) pst.close();}catch (Exception e){}
            try {if(conn!=null) conn.close();}catch (Exception e){}
        }
    }

}