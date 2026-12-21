package com.tracedesk.view;

import com.tracedesk.model.Claim;
import com.tracedesk.util.UiUtil;
import com.tracedesk.util.ValidationException;
import com.tracedesk.util.Validator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@SuppressWarnings({"serial", "this-escape"})
public class ClaimDialog extends JDialog {
    private final JTextField nameField = new JTextField(26);
    private final JTextField contactField = new JTextField(26);
    private final JTextArea proofArea = new JTextArea(6, 26);
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 12);
    private boolean approved;
    private Claim result;

    public ClaimDialog(Frame owner) {
        super(owner, "Record Item Claim", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        pack();
        setMinimumSize(new Dimension(580, 455));
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.SURFACE);

        JPanel header = UiUtil.dialogHeader(
                "Verify and record the claim",
                "Keep clear proof of ownership before releasing an item.");
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiUtil.CARD);
        form.setBorder(UiUtil.cardBorder(16, 18, 16, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 6, 7, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        addField(form, c, 0, "Claimant name *", nameField);
        addField(form, c, 1, "Contact", contactField);
        proofArea.setLineWrap(true);
        proofArea.setWrapStyleWord(true);
        JScrollPane proofScroll = new JScrollPane(proofArea);
        proofScroll.setPreferredSize(new Dimension(340, 130));
        addField(form, c, 2, "Verification / proof *", proofScroll);
        addField(form, c, 3, "Claim date *", dateField);
        JLabel hint = new JLabel("Date format: YYYY-MM-DD. Future dates are not accepted.");
        hint.setForeground(UiUtil.MUTED);
        hint.setFont(UiUtil.mediumFont(11));
        c.gridy = 4;
        c.gridx = 1;
        c.weightx = 1;
        form.add(hint, c);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(UiUtil.SURFACE);
        center.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        center.add(form, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel buttons = UiUtil.dialogFooter();
        JButton cancel = new JButton("Cancel");
        JButton save = new JButton("Confirm claim");
        UiUtil.styleSecondary(cancel);
        UiUtil.styleSuccess(save);
        buttons.add(cancel);
        buttons.add(save);
        root.add(buttons, BorderLayout.SOUTH);

        save.addActionListener(e -> approve());
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(save);
        return root;
    }

    private void addField(JPanel panel, GridBagConstraints c, int row, String label, Component component) {
        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setFont(fieldLabel.getFont().deriveFont(Font.BOLD));
        fieldLabel.setForeground(UiUtil.TEXT);
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        panel.add(fieldLabel, c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(component, c);
    }

    private void approve() {
        try {
            String claimantName = Validator.singleLine(nameField.getText(), 120, "Claimant name", true);
            String claimantContact = Validator.singleLine(contactField.getText(), 150, "Contact", false);
            String proof = Validator.maxLength(
                    Validator.required(proofArea.getText(), "Verification/proof"), 1000, "Verification/proof");
            LocalDate claimDate;
            try {
                claimDate = LocalDate.parse(dateField.getText().trim());
            } catch (DateTimeParseException e) {
                throw new ValidationException("Enter the claim date in YYYY-MM-DD format.");
            }
            Validator.claimDate(claimDate);

            Claim claim = new Claim();
            claim.setClaimantName(claimantName);
            claim.setClaimantContact(claimantContact);
            claim.setProof(proof);
            claim.setClaimDate(claimDate);
            result = claim;
            approved = true;
            dispose();
        } catch (ValidationException e) {
            UiUtil.showError(this, e);
        }
    }

    public boolean isApproved() {
        return approved;
    }

    public Claim getResult() {
        return result;
    }
}
