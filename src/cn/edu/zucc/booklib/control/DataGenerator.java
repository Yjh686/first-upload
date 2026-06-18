package cn.edu.zucc.booklib.control;

import cn.edu.zucc.booklib.util.DBUtil;
import cn.edu.zucc.booklib.util.DbException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Random;

public class DataGenerator {
    private static final int TOTAL_COUNT = 1000;
    private static final Random random = new Random();

    public static void generateAllData() throws DbException {
        Connection conn = null;

        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            // ========== 第一步：先清空依赖表（避免外键冲突） ==========
            System.out.println("正在清空beanlend和beanreader表...");
            conn.prepareStatement("DELETE FROM beanlend").executeUpdate();
            conn.prepareStatement("DELETE FROM beanreader").executeUpdate();
            conn.commit();
            System.out.println("✅ 依赖表清空完成");

            // ========== 第二步：先检查并插入读者类型 ==========
            System.out.println("\n正在检查读者类型表...");
            ResultSet rs = conn.prepareStatement("SELECT COUNT(*) FROM beanreadertype").executeQuery();
            rs.next();
            int typeCount = rs.getInt(1);

            if (typeCount == 0) {
                System.out.println("读者类型表为空，正在插入3个基础类型...");
                String typeSql = "INSERT INTO beanreadertype(readerTypeName, lendBookLimitted) VALUES (?, ?)";
                PreparedStatement typePst = conn.prepareStatement(typeSql);
                typePst.setString(1, "学生");
                typePst.setInt(2, 5);
                typePst.addBatch();
                typePst.setString(1, "教师");
                typePst.setInt(2, 10);
                typePst.addBatch();
                typePst.setString(1, "管理员");
                typePst.setInt(2, 20);
                typePst.addBatch();
                typePst.executeBatch();
                conn.commit();
                System.out.println("✅ 3个读者类型插入完成");
            } else {
                System.out.println("✅ 读者类型表已有数据，跳过插入");
            }

            // ========== 第三步：生成1000个读者（单独提交） ==========
            System.out.println("\n正在生成1000个读者...");
            String readerSql = "INSERT INTO beanreader(readerid, readerName, readerTypeId, lendBookLimitted) VALUES (?, ?, ?, ?)";
            PreparedStatement readerPst = conn.prepareStatement(readerSql);

            for (int i = 1; i <= TOTAL_COUNT; i++) {
                readerPst.setString(1, "R" + String.format("%04d", i));
                readerPst.setString(2, "读者" + i);
                readerPst.setInt(3, random.nextInt(3) + 1); // 1-3对应3个读者类型
                readerPst.setInt(4, random.nextInt(5) + 3);
                readerPst.addBatch();

                // 每100条提交一次，避免内存溢出
                if (i % 100 == 0) {
                    readerPst.executeBatch();
                    conn.commit();
                    System.out.println("  已生成 " + i + " 个读者");
                }
            }
            readerPst.executeBatch();
            conn.commit();
            System.out.println("✅ 1000个读者全部生成完成");

            // ========== 第四步：生成2000条借阅记录（单独提交） ==========
            System.out.println("\n正在生成2000条借阅记录...");
            String lendSql = "INSERT INTO beanlend(barcode, userId, operatorId, lendDate, returnOperatorId, returnDate) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement lendPst = conn.prepareStatement(lendSql);

            for (int i = 1; i <= 2000; i++) {
                int readerIndex = random.nextInt(TOTAL_COUNT) + 1;
                int bookIndex = random.nextInt(TOTAL_COUNT) + 1;
                long lendTime = System.currentTimeMillis() - random.nextLong() % (30L * 24 * 60 * 60 * 1000);

                lendPst.setString(1, "B" + String.format("%04d", bookIndex));
                lendPst.setString(2, "R" + String.format("%04d", readerIndex));
                lendPst.setString(3, "1"); // 操作员ID=1
                lendPst.setTimestamp(4, new java.sql.Timestamp(lendTime));

                // 70%已归还，30%未归还
                if (random.nextDouble() < 0.7) {
                    long returnTime = lendTime + random.nextLong() % (20L * 24 * 60 * 60 * 1000);
                    lendPst.setString(5, "1");
                    lendPst.setTimestamp(6, new java.sql.Timestamp(returnTime));
                } else {
                    lendPst.setNull(5, java.sql.Types.VARCHAR);
                    lendPst.setNull(6, java.sql.Types.TIMESTAMP);
                }

                lendPst.addBatch();

                // 每100条提交一次
                if (i % 100 == 0) {
                    lendPst.executeBatch();
                    conn.commit();
                    System.out.println("  已生成 " + i + " 条借阅记录");
                }
            }
            lendPst.executeBatch();
            conn.commit();
            System.out.println("✅ 2000条借阅记录全部生成完成");

            System.out.println("\n🎉 所有测试数据生成完成！");
            System.out.println("测试读者ID：R0001、R0002、R0003...");
            System.out.println("运行ReaderManager.main()即可查看结果");

        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
            throw new DbException("批量借书操作失败", e);
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) {
        try {
            generateAllData();
        } catch (DbException e) {
            e.printStackTrace();
        }
    }
}