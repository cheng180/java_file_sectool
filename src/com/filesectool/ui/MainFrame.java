package com.filesectool.ui;

import com.filesectool.core.FileTask;
import com.filesectool.model.FileEntry;
import com.filesectool.util.ConfigUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public class MainFrame extends JFrame {
    private final DefaultListModel<FileEntry> listModel = new DefaultListModel<>();
    private final JList<FileEntry> fileList = new JList<>(listModel);
    private final JPanel progressPanel = new JPanel();
    private final JTextArea logArea = new JTextArea(8, 60);
    private final JTextField keyField = new JTextField(24);
    private final JButton encryptButton = new JButton("加/解密");
    private final JButton chooseButton = new JButton("选择文件");
    private final JButton saveKeyButton = new JButton("保存密钥");

    // 存放 FileEntry -> 对应 JProgressBar
    private final Map<FileEntry, JProgressBar> progressMap = new HashMap<>();

    public MainFrame() {
        setTitle("file-sec-tool");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        initUI();
        loadConfig();
        setupListeners();
    }

    private void initUI() {
        Container c = getContentPane();
        c.setLayout(new BorderLayout(8, 8));

        // 左侧：文件选择 + 列表
        JPanel left = new JPanel(new BorderLayout(6, 6));
        chooseButton.setToolTipText("添加文件到待处理列表（支持多选）");
        left.add(chooseButton, BorderLayout.NORTH);

        fileList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof FileEntry) {
                    setText(((FileEntry) value).getFile().getAbsolutePath());
                }
                return this;
            }
        });
        JScrollPane listScroll = new JScrollPane(fileList);
        listScroll.setPreferredSize(new Dimension(360, 200));
        left.add(listScroll, BorderLayout.CENTER);
        c.add(left, BorderLayout.WEST);

        // 中部：进度条区域（垂直排列）
        progressPanel.setLayout(new BoxLayout(progressPanel, BoxLayout.Y_AXIS));
        JScrollPane progressScroll = new JScrollPane(progressPanel);
        progressScroll.setBorder(BorderFactory.createTitledBorder("进度"));
        c.add(progressScroll, BorderLayout.CENTER);

        // 下方：密钥、按钮与日志
        JPanel bottom = new JPanel(new BorderLayout(6, 6));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        controls.add(new JLabel("密钥（24 字符）："));
        keyField.setColumns(24);
        controls.add(keyField);
        controls.add(saveKeyButton);

        encryptButton.setEnabled(false);
        controls.add(encryptButton);
        bottom.add(controls, BorderLayout.NORTH);

        logArea.setEditable(false);
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("日志"));
        bottom.add(logScroll, BorderLayout.CENTER);

        c.add(bottom, BorderLayout.SOUTH);

        // 右侧留白
        JPanel right = new JPanel();
        right.setPreferredSize(new Dimension(120, 10));
        c.add(right, BorderLayout.EAST);
    }

    private void loadConfig() {
        String savedKey = ConfigUtil.loadKey();
        if (savedKey != null && !savedKey.isEmpty()) {
            keyField.setText(savedKey);
        }
        validateEnableState();
    }

    private void setupListeners() {
        chooseButton.addActionListener(e -> onChooseFiles());
        saveKeyButton.addActionListener(e -> onSaveKey());
        encryptButton.addActionListener(e -> onEncryptDecrypt());

        // 限制 keyField 长度为 24（使用标准 DocumentFilter）
        Document doc = keyField.getDocument();
        if (doc instanceof AbstractDocument) {
            ((AbstractDocument) doc).setDocumentFilter(new LimitDocumentFilter(24));
        }

        keyField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { validateEnableState(); }
            @Override public void removeUpdate(DocumentEvent e) { validateEnableState(); }
            @Override public void changedUpdate(DocumentEvent e) { validateEnableState(); }
        });

        // 右键从列表移除文件项
        fileList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent evt) {
                if (SwingUtilities.isRightMouseButton(evt)) {
                    int idx = fileList.locationToIndex(evt.getPoint());
                    if (idx >= 0) {
                        FileEntry entry = listModel.get(idx);
                        int res = JOptionPane.showConfirmDialog(MainFrame.this,
                                "从列表中移除该文件？\n" + entry.getFile().getAbsolutePath(),
                                "确认移除", JOptionPane.YES_NO_OPTION);
                        if (res == JOptionPane.YES_OPTION) {
                            removeFileEntry(entry);
                        }
                    }
                }
            }
        });
    }

    private void validateEnableState() {
        String key = keyField.getText();
        boolean keyOk = key != null && key.length() == 24;
        boolean hasFiles = listModel.getSize() > 0;
        encryptButton.setEnabled(keyOk && hasFiles);
    }

    private void onChooseFiles() {
        JFileChooser jfc = new JFileChooser();
        jfc.setMultiSelectionEnabled(true);
        jfc.setFileSelectionMode(JFileChooser.FILES_ONLY);
        int ok = jfc.showOpenDialog(this);
        if (ok == JFileChooser.APPROVE_OPTION) {
            File[] sel = jfc.getSelectedFiles();
            for (File f : sel) addFileEntry(f);
        }
        validateEnableState();
    }

    private void addFileEntry(File file) {
        // 防止重复添加
        for (int i = 0; i < listModel.getSize(); i++) {
            if (listModel.get(i).getFile().equals(file)) return;
        }
        FileEntry entry = new FileEntry(file);
        listModel.addElement(entry);

        // 添加对应进度条行
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setStringPainted(true);
        bar.setValue(0);
        JPanel row = new JPanel(new BorderLayout(6, 6));
        row.add(new JLabel(file.getName()), BorderLayout.WEST);
        row.add(bar, BorderLayout.CENTER);

        progressPanel.add(row);
        progressPanel.revalidate();
        progressPanel.repaint();
        progressMap.put(entry, bar);
    }

    private void removeFileEntry(FileEntry entry) {
        int idx = -1;
        for (int i = 0; i < listModel.getSize(); i++) {
            if (listModel.get(i).equals(entry)) { idx = i; break; }
        }
        if (idx >= 0) {
            listModel.remove(idx);
            JProgressBar bar = progressMap.remove(entry);
            if (bar != null) {
                Container parent = bar.getParent();
                if (parent != null) {
                    progressPanel.remove(parent);
                    progressPanel.revalidate();
                    progressPanel.repaint();
                }
            }
        }
        validateEnableState();
    }

    private void onSaveKey() {
        String key = keyField.getText();
        if (key == null || key.length() != 24) {
            JOptionPane.showMessageDialog(this, "密钥必须为 24 个字符。", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        boolean ok = ConfigUtil.saveKey(key);
        if (ok) appendLog("[INFO] 已保存密钥到配置文件。");
        else appendLog("[ERROR] 保存密钥失败。");
    }

    private void onEncryptDecrypt() {
        String key = keyField.getText();
        if (key == null || key.length() != 24) {
            JOptionPane.showMessageDialog(this, "密钥必须为 24 个字符。", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }

        List<FileEntry> tasks = new ArrayList<>();
        for (int i = 0; i < listModel.getSize(); i++) tasks.add(listModel.get(i));

        for (FileEntry entry : tasks) {
            JProgressBar bar = progressMap.get(entry);
            if (bar == null) continue;
            FileTask task = new FileTask(entry.getFile(), key.getBytes(), bar, this::appendLog);
            Thread t = new Thread(task);
            t.start();
        }
    }

    public void appendLog(String text) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(text + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    /**
     * 内部类：限制文本长度的 DocumentFilter（纯 JDK 实现，兼容所有 JDK 版本）
     */
    private static class LimitDocumentFilter extends DocumentFilter {
        private final int limit;
        public LimitDocumentFilter(int limit) { this.limit = limit; }

        @Override
        public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                throws BadLocationException {
            if (string == null) return;
            int newLen = fb.getDocument().getLength() + string.length();
            if (newLen <= limit) {
                super.insertString(fb, offset, string, attr);
            } else {
                // 剪切超长部分后插入（可选）
                int allowed = limit - fb.getDocument().getLength();
                if (allowed > 0) {
                    String cut = string.substring(0, allowed);
                    super.insertString(fb, offset, cut, attr);
                }
            }
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            if (text == null) return;
            int newLen = fb.getDocument().getLength() - length + text.length();
            if (newLen <= limit) {
                super.replace(fb, offset, length, text, attrs);
            } else {
                int allowed = limit - (fb.getDocument().getLength() - length);
                if (allowed > 0) {
                    String cut = text.substring(0, allowed);
                    super.replace(fb, offset, length, cut, attrs);
                }
            }
        }
    }
}
