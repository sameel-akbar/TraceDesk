package com.tracedesk.view;

import com.tracedesk.model.Item;
import com.tracedesk.model.MatchResult;
import com.tracedesk.util.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.util.List;

@SuppressWarnings({"serial", "this-escape"})
public final class MatchDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    public MatchDialog(Frame owner, Item target, List<MatchResult> results) {
        super(owner, "Possible Matches - TraceDesk", true);
        setContentPane(buildContent(target, results == null ? List.of() : results));
        setSize(1020, 520);
        setMinimumSize(new java.awt.Dimension(840, 430));
        setLocationRelativeTo(owner);
    }

    private JPanel buildContent(Item target, List<MatchResult> results) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.SURFACE);

        JPanel header = UiUtil.dialogHeader(
                "Possible item matches",
                "Comparing #" + target.getId() + " · " + safe(target.getName())
                        + " · " + results.size() + " candidate(s)");

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Score", "ID", "Type", "Item", "Category", "Location", "Date", "Why it matched"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (MatchResult result : results) {
            Item item = result.item();
            model.addRow(new Object[]{result.score(), item.getId(), item.getType(), item.getName(),
                    item.getCategory(), item.getLocation(), item.getEventDate(), result.explanation()});
        }

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiUtil.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(55);
        table.getColumnModel().getColumn(3).setPreferredWidth(150);
        table.getColumnModel().getColumn(7).setPreferredWidth(260);

        DefaultTableCellRenderer scoreRenderer = new DefaultTableCellRenderer();
        scoreRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        scoreRenderer.setFont(scoreRenderer.getFont().deriveFont(Font.BOLD));
        table.getColumnModel().getColumn(0).setCellRenderer(scoreRenderer);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiUtil.BORDER));

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(18, 18, 12, 18));
        JLabel guidance = new JLabel("Higher scores indicate stronger rule-based similarity. Review the details before approving a claim.");
        guidance.setForeground(UiUtil.MUTED);
        body.add(guidance, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);

        JButton close = new JButton("Close");
        UiUtil.stylePrimary(close);
        close.addActionListener(e -> dispose());
        JPanel footer = UiUtil.dialogFooter();
        footer.add(close);

        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(close);
        return root;
    }

    private String safe(String text) {
        return text == null || text.isBlank() ? "Unnamed item" : text;
    }
}
