package com.filesectool.core;

import com.filesectool.util.DESUtil;

import javax.swing.*;
import java.io.*;
import java.util.function.Consumer;

public class FileTask implements Runnable {
    private final File file;
    private final byte[] key;
    private final JProgressBar progressBar;
    private final Consumer<String> logger;

    public FileTask(File file, byte[] key, JProgressBar progressBar, Consumer<String> logger) {
        this.file = file;
        this.key = key;
        this.progressBar = progressBar;
        this.logger = logger;
    }

    @Override
    public void run() {
        try {
            logger.accept("[INFO] 开始处理: " + file.getAbsolutePath());
            boolean isEnc = file.getName().toLowerCase().endsWith(".enc");
            if (!file.exists() || !file.isFile()) {
                logger.accept("[ERROR] 文件无效: " + file.getAbsolutePath());
                setProgress(0);
                return;
            }

            FileInputStream fis = new FileInputStream(file);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();

            // 读取并显示进度（按字节）
            long total = file.length();
            byte[] buffer = new byte[4096];
            int read;
            long processed = 0;
            while ((read = fis.read(buffer)) != -1) {
                baos.write(buffer, 0, read);
                processed += read;
                int percent = total == 0 ? 0 : (int) ((processed * 100) / total);
                setProgress(percent);
            }
            fis.close();
            byte[] inputData = baos.toByteArray();

            byte[] result;
            if (isEnc) {
                // 解密
                logger.accept("[INFO] 进行解密: " + file.getName());
                result = DESUtil.deCode(key, inputData);
                if (result == null) {
                    logger.accept("[ERROR] 解密失败（可能密钥错误或文件损坏）: " + file.getName());
                    setProgress(0);
                    return;
                }
                // 输出解密文件（加时间戳）
                String origName = file.getName();
                if (origName.endsWith(".enc")) origName = origName.substring(0, origName.length() - 4);
                String outName = System.currentTimeMillis() + "-" + origName;
                File outFile = new File(file.getParentFile(), outName);
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    fos.write(result);
                }
                logger.accept("[INFO] 解密完成，输出: " + outFile.getAbsolutePath());
            } else {
                // 加密
                logger.accept("[INFO] 进行加密: " + file.getName());
                result = DESUtil.enCode(key, inputData);
                if (result == null) {
                    logger.accept("[ERROR] 加密过程中出现异常: " + file.getName());
                    setProgress(0);
                    return;
                }
                String outName = file.getName() + ".enc";
                File outFile = new File(file.getParentFile(), outName);
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    fos.write(result);
                }
                logger.accept("[INFO] 加密完成，输出: " + outFile.getAbsolutePath());
            }
            setProgress(100);
        } catch (Exception e) {
            logger.accept("[ERROR] 处理文件异常: " + file.getAbsolutePath() + " -> " + e.getMessage());
            setProgress(0);
        }
    }

    private void setProgress(int percent) {
        SwingUtilities.invokeLater(() -> progressBar.setValue(percent));
    }
}
