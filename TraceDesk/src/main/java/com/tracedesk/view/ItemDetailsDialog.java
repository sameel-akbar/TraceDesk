package com.tracedesk.view;

import com.tracedesk.model.Claim;
import com.tracedesk.model.Item;
import com.tracedesk.service.PhotoService;
import com.tracedesk.util.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.List;

@SuppressWarnings({"serial", "this-escape"})
public final class ItemDetailsDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public ItemDetailsDialog(Frame owner, Item item, List<Claim> claims, PhotoService photoService) {
        super(owner, "Item Details - TraceDesk", true);
        java.util.Objects.requireNonNull(item, "item");
        java.util.Objects.requireNonNull(photoService, "photoService");
        setContentPane(buildContent(item, claims == null ? List.of() : claims, photoService));
        setSize(900, 610);
        setMinimumSize(new Dimension(760, 540));
        setLocationRelativeTo(owner);
    }

    private JPanel buildContent(Item item, List<Claim> claims, PhotoService photoService) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.SURFACE);

        JPanel header = UiUtil.dialogHeader(
                safe(item.getName(), "Unnamed item"),
                "Record #" + item.getId() + " · " + item.getType() + " · " + item.getStatus());

        JPanel details = buildDetailsPanel(item);
        JTextArea narrative = buildNarrative(item, claims);
        JScrollPane narrativeScroll = new JScrollPane(narrative);
        narrativeScroll.setBorder(BorderFactory.createLineBorder(UiUtil.BORDER));

        JPanel left = new JPanel(new BorderLayout(0, 12));
        left.setOpaque(false);
        left.add(details, BorderLayout.NORTH);
        left.add(narrativeScroll, BorderLayout.CENTER);

        JLabel photo = new JLabel("No photo attached", SwingConstants.CENTER);
        photo.setOpaque(true);
        photo.setBackground(UiUtil.SURFACE);
        photo.setForeground(UiUtil.MUTED);
        photo.setPreferredSize(new Dimension(300, 300));
        photo.setBorder(UiUtil.cardBorder(12, 12, 12, 12));
        var icon = photoService.loadThumbnail(item.getPhotoPath(), 276, 276);
        if (icon != null) {
            photo.setText("");
            photo.setIcon(icon);
        }

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(18, 18, 12, 18));
        body.add(left, BorderLayout.CENTER);
        body.add(photo, BorderLayout.EAST);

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

    private JPanel buildDetailsPanel(Item item) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UiUtil.CARD);
        panel.setBorder(UiUtil.cardBorder(12, 14, 12, 14));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 12);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        addField(panel, c, 0, "Category", safe(item.getCategory(), "—"));
        addField(panel, c, 1, "Location", safe(item.getLocation(), "—"));
        addField(panel, c, 2, "Event date", item.getEventDate() == null ? "—" : item.getEventDate().format(DATE_FORMAT));
        addField(panel, c, 3, "Reporter", safe(item.getReporterName(), "—"));
        addField(panel, c, 4, "Contact", safe(item.getContact(), "—"));
        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints c, int row, String name, String value) {
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        JLabel label = new JLabel(name);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        label.setForeground(UiUtil.MUTED);
        panel.add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        JLabel valueLabel = new JLabel(value);
        valueLabel.setForeground(UiUtil.TEXT);
        panel.add(valueLabel, c);
    }

    private JTextArea buildNarrative(Item item, List<Claim> claims) {
        JTextArea text = new JTextArea();
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setBackground(UiUtil.CARD);
        text.setForeground(UiUtil.TEXT);
        text.setFont(UiUtil.mediumFont(13));
        text.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        text.append("DESCRIPTION\n");
        text.append(safe(item.getDescription(), "No description was provided."));
        text.append("\n\nCLAIM HISTORY\n");
        if (claims.isEmpty()) {
            text.append("No claims have been recorded.");
        } else {
            for (Claim claim : claims) {
                text.append("• ");
                text.append(claim.getClaimDate() == null ? "Unknown date" : claim.getClaimDate().format(DATE_FORMAT));
                text.append(" — ");
                text.append(safe(claim.getClaimantName(), "Unknown claimant"));
                text.append(" (");
                text.append(safe(claim.getClaimantContact(), "No contact"));
                text.append(")\n  Proof: ");
                text.append(safe(claim.getProof(), "No proof details"));
                text.append("\n\n");
            }
        }
        text.setCaretPosition(0);
        return text;
    }

    private String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
