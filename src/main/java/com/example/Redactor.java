package com.example;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.Word;
import net.sourceforge.tess4j.ITessAPI;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.List;
import java.util.regex.Pattern;

public class Redactor extends JFrame {

    private final Robot robot;
    private final Rectangle screenRect;
    private final ITesseract tesseract;
    private final JLabel label;
    private final ConvolveOp blurOp;
    private boolean isProcessing = false;
    private boolean blurEnabled = false; // toggle flag

    public Redactor() throws AWTException {
        // 1. Path Verification
        String tessPath = "C:/Program Files/Tesseract-OCR/tessdata";
        if (!new File(tessPath, "eng.traineddata").exists()) {
            JOptionPane.showMessageDialog(null, "Tesseract data not found at: " + tessPath);
            System.exit(1);
        }

        // 2. Setup
        robot = new Robot();
        screenRect = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
        tesseract = new Tesseract();
        tesseract.setDatapath(tessPath);
        tesseract.setTessVariable("user_defined_dpi", "96");

        // 3. UI Setup
        label = new JLabel();
        add(label);
        setUndecorated(true);
        setAlwaysOnTop(true);
        setBackground(new Color(0, 0, 0, 0));
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setVisible(true);

        // 4. Blur setup
        float[] kernel = new float[25]; // 5x5 kernel
        for (int i = 0; i < 25; i++) kernel[i] = 1f / 25f;
        blurOp = new ConvolveOp(new Kernel(5, 5, kernel));

        // 5. Tray Icon for manual toggle
        setupTrayIcon();

        // 6. Main Loop
        new javax.swing.Timer(200, e -> {
            if (isZoomSharing() && blurEnabled) {
                captureAndProcess();
            } else {
                label.setIcon(null);
            }
        }).start();
    }

    private void setupTrayIcon() {
        if (SystemTray.isSupported()) {
            SystemTray tray = SystemTray.getSystemTray();
            Image trayImage = Toolkit.getDefaultToolkit().createImage("icon.png"); // replace with your icon file
            PopupMenu popup = new PopupMenu();

            MenuItem toggleItem = new MenuItem("Enable Blur");
            toggleItem.addActionListener(e -> {
                blurEnabled = !blurEnabled;
                toggleItem.setLabel(blurEnabled ? "Disable Blur" : "Enable Blur");
            });
            popup.add(toggleItem);

            MenuItem exitItem = new MenuItem("Exit");
            exitItem.addActionListener(e -> System.exit(0));
            popup.add(exitItem);

            TrayIcon trayIcon = new TrayIcon(trayImage, "Sensitive Info Blur", popup);
            trayIcon.setImageAutoSize(true);
            try {
                tray.add(trayIcon);
            } catch (AWTException e) {
                e.printStackTrace();
            }
        }
    }

    private boolean isZoomSharing() {
        try {
            Process process = Runtime.getRuntime().exec("tasklist /FI \"IMAGENAME eq Zoom.exe\"");
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("Zoom.exe")) return true;
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    private void captureAndProcess() {
        if (isProcessing) return;

        BufferedImage screenshot = robot.createScreenCapture(screenRect);

        new Thread(() -> {
            isProcessing = true;
            try {
                BufferedImage cleaned = new BufferedImage(
                        screenshot.getWidth(),
                        screenshot.getHeight(),
                        BufferedImage.TYPE_INT_RGB
                );
                Graphics2D g2d = cleaned.createGraphics();
                g2d.drawImage(screenshot, 0, 0, null);
                g2d.dispose();

                List<Word> words = tesseract.getWords(cleaned, ITessAPI.TessPageIteratorLevel.RIL_WORD);

                boolean redrawNeeded = false;
                for (Word word : words) {
                    if (word.getConfidence() < 65) continue;
                    String text = word.getText();
                    if (isSensitive(text)) {
                        Rectangle rect = word.getBoundingBox();
                        if (rect.width > 500 || rect.height > 100) continue;
                        applyBlur(screenshot, rect);
                        redrawNeeded = true;
                    }
                }

                if (redrawNeeded) {
                    SwingUtilities.invokeLater(() -> label.setIcon(new ImageIcon(screenshot)));
                } else {
                    SwingUtilities.invokeLater(() -> label.setIcon(null));
                }

            } catch (Exception ex) {
                ex.printStackTrace();
            } finally {
                isProcessing = false;
            }
        }).start();
    }

    private boolean isSensitive(String text) {
        if (text == null || text.length() < 4) return false;
        String emailRegex = "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-z]{2,}";
        String ipv4Regex = "\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b";
        String passwordKeyword = "(?i)password|passwd|secret|apikey";

        return Pattern.compile(emailRegex).matcher(text).find()
                || Pattern.compile(ipv4Regex).matcher(text).find()
                || Pattern.compile(passwordKeyword).matcher(text).find();
    }

    private void applyBlur(BufferedImage img, Rectangle rect) {
        int x = Math.max(0, rect.x - 5);
        int y = Math.max(0, rect.y - 2);
        int w = Math.min(rect.width + 10, img.getWidth() - x);
        int h = Math.min(rect.height + 4, img.getHeight() - y);

        if (w <= 0 || h <= 0) return;

        BufferedImage sub = img.getSubimage(x, y, w, h);
        BufferedImage blurred = blurOp.filter(sub, null);

        Graphics2D g = img.createGraphics();
        g.drawImage(blurred, x, y, null);
        g.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new Redactor();
            } catch (AWTException e) {
                e.printStackTrace();
            }
        });
    }
}
