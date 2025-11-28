package com.filesectool;


import javax.swing.SwingUtilities;
import com.filesectool.ui.MainFrame;

public class Main {
    public static void main(String[] args) {
        // 在 EDT（事件分发线程）上启动 Swing 应用
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
