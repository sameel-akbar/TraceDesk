package com.tracedesk.util;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.Enumeration;

/** Shared visual style and user-message helpers for the Swing interface. */
public final class UiUtil {
    /** Core blue-and-white desktop palette. */
    public static final Color NAVY_DARK = new Color(19, 45, 76);
    public static final Color NAVY = new Color(28, 64, 105);
    public static final Color BLUE_DARK = NAVY_DARK;
    public static final Color BLUE = new Color(32, 101, 178);
    public static final Color BLUE_HOVER = new Color(26, 83, 146);

    /** Semantic colors are used only where the meaning requires them. */
    public static final Color RED = new Color(180, 35, 24);
    public static final Color YELLOW = new Color(181, 113, 0);
    public static final Color GREEN = new Color(19, 115, 80);

    /* Legacy names are retained so existing view code and behavior stay compatible. */
    public static final Color TEAL = BLUE;
    public static final Color ORANGE = YELLOW;
    public static final Color PURPLE = NAVY;

    public static final Color SURFACE = new Color(245, 247, 250);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(214, 221, 230);
    public static final Color BORDER_STRONG = new Color(183, 194, 207);
    public static final Color TEXT = new Color(31, 41, 55);
    public static final Color MUTED = new Color(98, 112, 130);
    public static final Color TABLE_HEADER = new Color(238, 242, 247);
    public static final Color LIGHT_BLUE = new Color(232, 241, 252);
    public static final Color LIGHT_TEAL = LIGHT_BLUE;
    public static final Color LIGHT_GREEN = new Color(235, 247, 241);
    public static final Color LIGHT_ORANGE = new Color(255, 247, 230);
    public static final Color LIGHT_RED = new Color(254, 237, 235);

    static {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
    }

    private static final String FONT_FAMILY = resolveFontFamily();
    private static final Font BASE_FONT = new Font(FONT_FAMILY, Font.PLAIN, 13);

    private UiUtil() {
    }

    /** Installs a restrained system-style theme with a consistent professional type scale. */
    public static void installTheme() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Swing's cross-platform look and feel remains available.
        }

        FontUIResource font = new FontUIResource(BASE_FONT);
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof Font) {
                UIManager.put(key, font);
            }
        }

        ColorUIResource surface = new ColorUIResource(SURFACE);
        ColorUIResource card = new ColorUIResource(CARD);
        ColorUIResource text = new ColorUIResource(TEXT);
        ColorUIResource muted = new ColorUIResource(MUTED);
        ColorUIResource border = new ColorUIResource(BORDER);
        ColorUIResource lightBlue = new ColorUIResource(LIGHT_BLUE);

        UIManager.put("control", card);
        UIManager.put("info", card);
        UIManager.put("text", text);
        UIManager.put("nimbusBase", new ColorUIResource(NAVY));
        UIManager.put("nimbusBlueGrey", border);
        UIManager.put("nimbusLightBackground", card);

        UIManager.put("Panel.background", surface);
        UIManager.put("Label.foreground", text);
        UIManager.put("CheckBox.background", card);
        UIManager.put("CheckBox.foreground", text);
        UIManager.put("RadioButton.background", card);
        UIManager.put("RadioButton.foreground", text);

        UIManager.put("TextField.background", card);
        UIManager.put("TextField.foreground", text);
        UIManager.put("TextField.caretForeground", text);
        UIManager.put("PasswordField.background", card);
        UIManager.put("PasswordField.foreground", text);
        UIManager.put("PasswordField.caretForeground", text);
        UIManager.put("FormattedTextField.background", card);
        UIManager.put("FormattedTextField.foreground", text);
        UIManager.put("TextArea.background", card);
        UIManager.put("TextArea.foreground", text);
        UIManager.put("TextPane.background", card);
        UIManager.put("TextPane.foreground", text);
        UIManager.put("EditorPane.background", card);
        UIManager.put("EditorPane.foreground", text);
        UIManager.put("ComboBox.background", card);
        UIManager.put("ComboBox.foreground", text);
        UIManager.put("Spinner.background", card);

        Border inputBorder = new BorderUIResource.CompoundBorderUIResource(
                BorderFactory.createLineBorder(BORDER_STRONG),
                BorderFactory.createEmptyBorder(6, 8, 6, 8));
        UIManager.put("TextField.border", inputBorder);
        UIManager.put("PasswordField.border", inputBorder);
        UIManager.put("FormattedTextField.border", inputBorder);
        UIManager.put("TextArea.margin", new Insets(7, 8, 7, 8));
        UIManager.put("TextField.margin", new Insets(6, 8, 6, 8));
        UIManager.put("PasswordField.margin", new Insets(6, 8, 6, 8));
        UIManager.put("FormattedTextField.margin", new Insets(6, 8, 6, 8));
        UIManager.put("ComboBox.padding", new Insets(5, 7, 5, 7));

        UIManager.put("Button.background", card);
        UIManager.put("Button.foreground", text);
        UIManager.put("Button.margin", new Insets(7, 13, 7, 13));
        UIManager.put("Button.focus", lightBlue);
        UIManager.put("Button.select", lightBlue);

        UIManager.put("Table.background", card);
        UIManager.put("Table.foreground", text);
        UIManager.put("Table.alternateRowColor", new ColorUIResource(new Color(249, 250, 252)));
        UIManager.put("Table.selectionBackground", lightBlue);
        UIManager.put("Table.selectionForeground", text);
        UIManager.put("Table.gridColor", new ColorUIResource(new Color(230, 235, 241)));
        UIManager.put("Table.focusCellHighlightBorder", BorderFactory.createEmptyBorder());
        UIManager.put("TableHeader.background", new ColorUIResource(TABLE_HEADER));
        UIManager.put("TableHeader.foreground", text);
        UIManager.put("TableHeader.font", new FontUIResource(BASE_FONT.deriveFont(Font.BOLD, 12.5f)));
        UIManager.put("TableHeader.cellBorder", BorderFactory.createMatteBorder(0, 0, 1, 1, BORDER));

        UIManager.put("ScrollPane.background", card);
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDER));
        UIManager.put("Viewport.background", card);
        UIManager.put("Separator.foreground", border);
        UIManager.put("TitledBorder.font", new FontUIResource(BASE_FONT.deriveFont(Font.BOLD, 12f)));
        UIManager.put("TitledBorder.titleColor", muted);

        UIManager.put("TabbedPane.background", surface);
        UIManager.put("TabbedPane.foreground", text);
        UIManager.put("TabbedPane.selected", card);
        UIManager.put("TabbedPane.contentAreaColor", card);
        UIManager.put("TabbedPane.focus", lightBlue);

        UIManager.put("OptionPane.background", card);
        UIManager.put("OptionPane.messageForeground", text);
        UIManager.put("ToolTip.background", new ColorUIResource(new Color(255, 255, 235)));
        UIManager.put("ToolTip.foreground", text);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(BORDER_STRONG));
    }

    private static String resolveFontFamily() {
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String candidate : new String[]{"Segoe UI", "Arial", "Tahoma", Font.SANS_SERIF}) {
            if (Arrays.stream(available).anyMatch(name -> name.equalsIgnoreCase(candidate))) {
                return candidate;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font titleFont(float size) {
        return BASE_FONT.deriveFont(Font.BOLD, size);
    }

    public static Font mediumFont(float size) {
        return BASE_FONT.deriveFont(Font.PLAIN, size);
    }

    public static Font semiboldFont(float size) {
        return BASE_FONT.deriveFont(Font.BOLD, size);
    }

    public static Border cardBorder() {
        return cardBorder(12, 14, 12, 14);
    }

    public static Border cardBorder(int top, int left, int bottom, int right) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(top, left, bottom, right));
    }

    public static void titledBorder(JComponent component, String title) {
        component.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER), title));
    }

    /** Creates the common understated header used by modal windows. */
    public static JPanel dialogHeader(String titleText, String subtitleText) {
        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setBackground(CARD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                BorderFactory.createEmptyBorder(17, 20, 16, 20)));

        JPanel accent = new JPanel();
        accent.setBackground(BLUE);
        accent.setPreferredSize(new Dimension(4, 42));

        JPanel text = new JPanel(new GridLayout(2, 1, 0, 3));
        text.setOpaque(false);
        JLabel title = new JLabel(titleText);
        title.setFont(titleFont(19));
        title.setForeground(NAVY_DARK);
        JLabel subtitle = new JLabel(subtitleText);
        subtitle.setFont(mediumFont(12));
        subtitle.setForeground(MUTED);
        text.add(title);
        text.add(subtitle);

        header.add(accent, BorderLayout.WEST);
        header.add(text, BorderLayout.CENTER);
        return header;
    }

    /** Creates the shared bottom action strip used by modal windows. */
    public static JPanel dialogFooter() {
        JPanel footer = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 11));
        footer.setBackground(CARD);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER));
        return footer;
    }

    public static void styleTable(JTable table) {
        table.setBackground(CARD);
        table.setForeground(TEXT);
        table.setSelectionBackground(LIGHT_BLUE);
        table.setSelectionForeground(TEXT);
        table.setGridColor(new Color(230, 235, 241));
        table.setRowHeight(32);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setFont(mediumFont(12.5f));
        table.getTableHeader().setBackground(TABLE_HEADER);
        table.getTableHeader().setForeground(TEXT);
        table.getTableHeader().setFont(semiboldFont(12.5f));
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getTableHeader().setReorderingAllowed(false);
    }

    public static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER));
        scrollPane.getViewport().setBackground(CARD);
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text, SwingConstants.LEFT);
        label.setForeground(TEXT);
        label.setFont(semiboldFont(12.5f));
        return label;
    }

    public static void stylePrimary(AbstractButton button) {
        styleButton(button, BLUE, Color.BLACK, BLUE);
    }

    public static void styleSuccess(AbstractButton button) {
        stylePrimary(button);
    }

    public static void styleWarning(AbstractButton button) {
        styleButton(button, CARD, YELLOW, new Color(205, 151, 60));
    }

    public static void styleDanger(AbstractButton button) {
        styleButton(button, CARD, RED, new Color(219, 118, 110));
    }

    public static void styleTeal(AbstractButton button) {
        styleButton(button, CARD, BLUE, new Color(130, 168, 210));
    }

    public static void styleSecondary(AbstractButton button) {
        styleButton(button, CARD, TEXT, BORDER_STRONG);
    }

    public static void styleHeaderButton(AbstractButton button) {
        styleButton(button, NAVY_DARK, Color.BLACK, new Color(80, 111, 145));
        button.setFont(semiboldFont(12f));
    }

    public static void styleHeaderAttention(AbstractButton button) {
        styleButton(button, Color.WHITE, NAVY_DARK, Color.WHITE);
        button.setFont(semiboldFont(12f));
    }

    private static void styleButton(AbstractButton button, Color background, Color foreground, Color borderColor) {
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(semiboldFont(12.5f));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(7, 13, 7, 13));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(5, 11, 5, 11)));
    }

    public static void showError(Component parent, Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null
                && (cause instanceof java.util.concurrent.ExecutionException
                || cause instanceof java.lang.reflect.InvocationTargetException)) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        if (message == null || message.isBlank()) {
            message = cause.getClass().getSimpleName();
        }
        JOptionPane.showMessageDialog(parent, message, "TraceDesk Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "TraceDesk", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "TraceDesk - Success", JOptionPane.INFORMATION_MESSAGE);
    }
}
