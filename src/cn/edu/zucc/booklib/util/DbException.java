package cn.edu.zucc.booklib.util;

public class DbException extends BaseException {
    public DbException(String 批量借书操作失败, Exception ex) {
        super("数据库操作错误：" + ex.getMessage());
    }
}