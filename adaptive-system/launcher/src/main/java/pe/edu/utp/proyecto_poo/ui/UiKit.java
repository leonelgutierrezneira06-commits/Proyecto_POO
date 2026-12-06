package pe.edu.utp.proyecto_poo.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/** Kit visual Swing sin bibliotecas extra ni archivos de fuente. */
final class UiKit {
    static final Color NAVY = new Color(15, 23, 42);
    static final Color NAVY_HOVER = new Color(30, 44, 70);
    static final Color BG = new Color(246, 248, 252);
    static final Color WHITE = Color.WHITE;
    static final Color TEXT = new Color(25, 37, 56);
    static final Color MUTED = new Color(111, 125, 145);
    static final Color BORDER = new Color(228, 234, 243);
    static final Color GREEN = new Color(12, 153, 131);
    static final Color GREEN_SOFT = new Color(223, 246, 240);
    static final Color BLUE = new Color(67, 102, 220);
    static final Color BLUE_SOFT = new Color(235, 239, 255);
    static final Color RED = new Color(208, 67, 77);

    private UiKit() {}

    static Font font(int size, boolean bold) {
        return new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size);
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel result = new JLabel(text);
        result.setFont(font(size, bold));
        result.setForeground(color);
        return result;
    }

    static JTextField field(String initial) {
        JTextField t = new JTextField(initial);
        t.setFont(font(14, false));
        t.setForeground(TEXT);
        t.setBackground(WHITE);
        t.setCaretColor(BLUE);
        t.setBorder(new CompoundBorder(BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(9, 12, 9, 12)));
        t.setPreferredSize(new Dimension(210, 42));
        return t;
    }

    static void decorateCombo(JComboBox<?> combo) {
        combo.setFont(font(14, false));
        combo.setForeground(TEXT);
        combo.setBackground(WHITE);
        combo.setPreferredSize(new Dimension(180, 42));
        combo.setBorder(BorderFactory.createLineBorder(BORDER));
        combo.setFocusable(false);
    }

    static void decorateSpinner(JSpinner spinner) {
        spinner.setFont(font(14, false));
        spinner.setPreferredSize(new Dimension(135, 42));
        JComponent editor = spinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor e) {
            e.getTextField().setFont(font(14, false));
            e.getTextField().setForeground(TEXT);
            e.getTextField().setBorder(new EmptyBorder(6, 10, 6, 10));
        }
    }

    static JButton button(String text, Color background, Color foreground) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D gg = (Graphics2D) g.create();
                gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = getModel().isPressed() ? background.darker()
                    : getModel().isRollover() ? blend(background, foreground, 0.07f) : background;
                gg.setColor(base);
                gg.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 13, 13);
                gg.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(font(13, true));
        b.setForeground(foreground);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(11, 16, 11, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(Math.max(112, b.getPreferredSize().width + 12), 41));
        return b;
    }

    static Color blend(Color a, Color b, float factor) {
        return new Color((int)(a.getRed() * (1 - factor) + b.getRed() * factor),
                (int)(a.getGreen() * (1 - factor) + b.getGreen() * factor),
                (int)(a.getBlue() * (1 - factor) + b.getBlue() * factor));
    }

    static Card card() { return new Card(); }

    static JScrollPane scroll(JComponent component) {
        JScrollPane pane = new JScrollPane(component);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.getViewport().setBackground(BG);
        pane.getVerticalScrollBar().setUnitIncrement(18);
        return pane;
    }

    static JTable table(javax.swing.table.TableModel model) {
        JTable t = new JTable(model);
        t.setFont(font(13, false));
        t.setRowHeight(45);
        t.setForeground(TEXT);
        t.setBackground(WHITE);
        t.setSelectionBackground(BLUE_SOFT);
        t.setSelectionForeground(TEXT);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(new Color(241, 244, 248));
        t.setFillsViewportHeight(true);
        t.setAutoCreateRowSorter(true);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        JTableHeader h = t.getTableHeader();
        h.setFont(font(12, true));
        h.setForeground(MUTED);
        h.setBackground(new Color(250, 251, 253));
        h.setPreferredSize(new Dimension(100, 43));
        h.setReorderingAllowed(false);
        DefaultTableCellRenderer cell = new DefaultTableCellRenderer();
        cell.setBorder(new EmptyBorder(0, 13, 0, 13));
        t.setDefaultRenderer(Object.class, cell);
        t.setDefaultRenderer(Double.class, cell);
        return t;
    }

    static final class Card extends JPanel {
        Card() {
            setOpaque(false);
            setBorder(new EmptyBorder(22, 23, 22, 23));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D gg = (Graphics2D) g.create();
            gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            gg.setColor(new Color(217, 224, 236, 75));
            gg.fillRoundRect(1, 2, getWidth() - 2, getHeight() - 2, 19, 19);
            gg.setColor(WHITE);
            gg.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 3, 19, 19);
            gg.setStroke(new BasicStroke(1f));
            gg.setColor(BORDER);
            gg.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2.5, getHeight() - 4, 19, 19));
            gg.dispose();
            super.paintComponent(g);
        }
    }
}
