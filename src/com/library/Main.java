package com.library;

import com.library.service.LibraryService;
import com.library.ui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for AuraLib — Pure-Java Glassmorphism Library Management System.
 */
public class Main {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            LibraryService service = new LibraryService();
            MainFrame frame = new MainFrame(service);
            frame.setVisible(true);
        });
    }
}
