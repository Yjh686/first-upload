package cn.edu.zucc.booklib;

import cn.edu.zucc.booklib.ui.FrmMain;

import javax.swing.*;

public class BookLibStarter {
    public static void main(String[] args) {
        // 设置Swing外观为系统默认
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 在事件调度线程中启动主界面
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                FrmMain mainFrame = new FrmMain();
                mainFrame.setLocationRelativeTo(null); // 居中显示
                mainFrame.setVisible(true);
            }
        });
    }
}