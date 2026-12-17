package com.library.ui.dialogs;

import com.library.ui.theme.Theme;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.geom.RoundRectangle2D;

/**
 * Shared helpers for rounded glassmorphic modal dialogs.
 */
final class DialogHelper {
    private DialogHelper() {
    }

    static void applyRoundedShape(JDialog dialog) {
        try {
            dialog.setShape(new RoundRectangle2D.Double(0, 0, dialog.getWidth(), dialog.getHeight(), 24, 24));
        } catch (UnsupportedOperationException ignored) {
        }
    }

    static JPanel labeledField(String labelText, Component comp) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(Theme.fontSemiBold(12f));
        lbl.setForeground(Theme.TEXT_SECONDARY);
        p.add(lbl, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }
}
