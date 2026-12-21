package com.tracedesk.view;

import com.tracedesk.model.FoundItem;
import com.tracedesk.model.Item;
import com.tracedesk.model.ItemType;
import com.tracedesk.model.LostItem;
import com.tracedesk.model.Role;
import com.tracedesk.model.User;
import com.tracedesk.service.PhotoService;
import com.tracedesk.util.UiUtil;
import com.tracedesk.util.ValidationException;
import com.tracedesk.util.Validator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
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
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@SuppressWarnings({"serial", "this-escape"})
public class ItemDialog extends JDialog {
    private final Item initial;
    private final ItemType itemType;
    private final User currentUser;
    private final PhotoService photoService;

    private final JTextField nameField = new JTextField(28);
    private final JComboBox<String> categoryBox = new JComboBox<>();
    private final JTextArea descriptionArea = new JTextArea(5, 28);
    private final JTextField locationField = new JTextField(28);
    private final JTextField dateField = new JTextField(12);
    private final JTextField reporterField = new JTextField(28);
    private final JTextField contactField = new JTextField(28);
    private final JLabel photoLabel = new JLabel("No photo selected", JLabel.CENTER);
    private final JLabel photoNameLabel = new JLabel("Optional · maximum 12 MB");

    private Path selectedPhoto;
    private boolean photoRemoved;
    private boolean approved;
    private Item result;

    public ItemDialog(Frame owner, Item initial, ItemType itemType, User currentUser,
                      List<String> categories, PhotoService photoService) {
        super(owner, initial == null ? "Add " + itemType + " Item" : "Edit Item", true);
        this.initial = initial;
        this.itemType = initial == null ? itemType : initial.getType();
        this.currentUser = currentUser;
        this.photoService = photoService;

        categoryBox.setEditable(true);
        if (categories != null) {
            categories.stream().filter(value -> value != null && !value.isBlank()).distinct()
                    .forEach(categoryBox::addItem);
        }

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        buildUi();
        loadValues();
        pack();
        setMinimumSize(new Dimension(840, 650));
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.SURFACE);
        root.add(createHeader(), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(18, 0));
        content.setBackground(UiUtil.SURFACE);
        content.setBorder(BorderFactory.createEmptyBorder(18, 18, 14, 18));
        content.add(createForm(), BorderLayout.CENTER);
        content.add(createPhotoPanel(), BorderLayout.EAST);
        root.add(content, BorderLayout.CENTER);
        root.add(createButtons(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel createHeader() {
        String titleText = initial == null
                ? "Register a " + itemType.toString().toLowerCase() + " item"
                : "Update item report #" + initial.getId();
        JPanel panel = UiUtil.dialogHeader(
                titleText,
                "Enter accurate details so the item can be searched and matched reliably.");

        JLabel badge = new JLabel(itemType.toString().toUpperCase());
        Color accent = itemType == ItemType.LOST ? UiUtil.RED : UiUtil.BLUE;
        badge.setOpaque(true);
        badge.setBackground(itemType == ItemType.LOST ? UiUtil.LIGHT_RED : UiUtil.LIGHT_BLUE);
        badge.setForeground(accent);
        badge.setFont(UiUtil.semiboldFont(12));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent),
                BorderFactory.createEmptyBorder(6, 11, 6, 11)));
        panel.add(badge, BorderLayout.EAST);
        return panel;
    }

    private JPanel createForm() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(UiUtil.CARD);
        card.setBorder(UiUtil.cardBorder(14, 16, 14, 16));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 5, 6, 5);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addField(card, c, row++, "Item name *", nameField);
        addField(card, c, row++, "Category *", categoryBox);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setPreferredSize(new Dimension(370, 115));
        addField(card, c, row++, "Description", descriptionScroll);
        addField(card, c, row++, "Location *", locationField);
        addField(card, c, row++, "Date *", dateField);
        addHint(card, c, row++, "Use YYYY-MM-DD; future dates are not accepted.");
        addField(card, c, row++, "Reporter name *", reporterField);
        addField(card, c, row++, "Contact / email", contactField);

        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 2;
        c.weighty = 1;
        card.add(new JLabel(), c);
        return card;
    }

    private JPanel createPhotoPanel() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UiUtil.CARD);
        card.setPreferredSize(new Dimension(285, 0));
        card.setBorder(UiUtil.cardBorder(14, 14, 14, 14));

        JLabel heading = new JLabel("ITEM PHOTO");
        heading.setFont(UiUtil.titleFont(13));
        heading.setForeground(UiUtil.NAVY_DARK);

        photoLabel.setPreferredSize(new Dimension(255, 240));
        photoLabel.setOpaque(true);
        photoLabel.setBackground(UiUtil.SURFACE);
        photoLabel.setForeground(UiUtil.MUTED);
        photoLabel.setBorder(BorderFactory.createLineBorder(UiUtil.BORDER));

        photoNameLabel.setForeground(UiUtil.MUTED);
        photoNameLabel.setFont(UiUtil.mediumFont(11));

        JButton choosePhoto = new JButton("Choose photo");
        JButton removePhoto = new JButton("Remove");
        UiUtil.stylePrimary(choosePhoto);
        UiUtil.styleSecondary(removePhoto);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.setOpaque(false);
        actions.add(choosePhoto);
        actions.add(removePhoto);

        JPanel footer = new JPanel(new BorderLayout(0, 7));
        footer.setOpaque(false);
        footer.add(photoNameLabel, BorderLayout.NORTH);
        footer.add(actions, BorderLayout.SOUTH);

        card.add(heading, BorderLayout.NORTH);
        card.add(photoLabel, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        choosePhoto.addActionListener(e -> choosePhoto());
        removePhoto.addActionListener(e -> removePhoto());
        return card;
    }

    private JPanel createButtons() {
        JPanel panel = UiUtil.dialogFooter();
        JButton cancel = new JButton("Cancel");
        JButton save = new JButton(initial == null ? "Save item" : "Save changes");
        UiUtil.styleSecondary(cancel);
        UiUtil.stylePrimary(save);
        panel.add(cancel);
        panel.add(save);
        save.addActionListener(e -> approve());
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(save);
        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints c, int row, String label, Component component) {
        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setFont(fieldLabel.getFont().deriveFont(Font.BOLD));
        fieldLabel.setForeground(UiUtil.TEXT);
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 1;
        c.weightx = 0;
        panel.add(fieldLabel, c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(component, c);
    }

    private void addHint(JPanel panel, GridBagConstraints c, int row, String text) {
        JLabel hint = new JLabel(text);
        hint.setForeground(UiUtil.MUTED);
        hint.setFont(UiUtil.mediumFont(11));
        c.gridy = row;
        c.gridx = 1;
        c.gridwidth = 1;
        c.weightx = 1;
        panel.add(hint, c);
    }

    private void loadValues() {
        dateField.setText(LocalDate.now().toString());
        reporterField.setText(currentUser == null ? "" : currentUser.getFullName());
        contactField.setText(currentUser == null || currentUser.getEmail() == null ? "" : currentUser.getEmail());
        if (currentUser != null && currentUser.getRole() == Role.USER) {
            reporterField.setEditable(false);
            reporterField.setToolTipText("Your account name is used for reports created with a User account.");
        }
        if (initial == null) {
            return;
        }
        nameField.setText(initial.getName());
        categoryBox.setSelectedItem(initial.getCategory());
        descriptionArea.setText(initial.getDescription());
        locationField.setText(initial.getLocation());
        dateField.setText(initial.getEventDate() == null ? LocalDate.now().toString() : initial.getEventDate().toString());
        reporterField.setText(initial.getReporterName());
        contactField.setText(initial.getContact());
        var icon = photoService.loadThumbnail(initial.getPhotoPath(), 230, 230);
        if (icon != null) {
            photoLabel.setText("");
            photoLabel.setIcon(icon);
            photoNameLabel.setText("Current stored photo");
        }
    }

    private void choosePhoto() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose an item photo");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Image files (JPG, PNG, GIF, BMP)", "jpg", "jpeg", "png", "gif", "bmp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path candidate = chooser.getSelectedFile().toPath().toAbsolutePath().normalize();
        if (!photoService.isReadableImage(candidate)) {
            UiUtil.showError(this, new ValidationException(
                    "Choose a readable JPG, PNG, GIF, or BMP image no larger than 12 MB."));
            return;
        }
        var icon = photoService.loadThumbnail(candidate, 230, 230);
        if (icon == null) {
            UiUtil.showError(this, new ValidationException("TraceDesk could not preview the selected image."));
            return;
        }
        selectedPhoto = candidate;
        photoRemoved = false;
        photoLabel.setText("");
        photoLabel.setIcon(icon);
        photoNameLabel.setText(candidate.getFileName().toString());
    }

    private void removePhoto() {
        selectedPhoto = null;
        photoRemoved = true;
        photoLabel.setIcon(null);
        photoLabel.setText("No photo selected");
        photoNameLabel.setText("Photo will be removed when you save");
    }

    private void approve() {
        try {
            String name = Validator.singleLine(nameField.getText(), 120, "Item name", true);
            Object editorValue = categoryBox.isEditable()
                    ? categoryBox.getEditor().getItem() : categoryBox.getSelectedItem();
            String category = Validator.singleLine(
                    editorValue == null ? "" : editorValue.toString(), 80, "Category", true);
            String description = Validator.maxLength(descriptionArea.getText(), 1000, "Description");
            String location = Validator.singleLine(locationField.getText(), 150, "Location", true);
            String reporter = Validator.singleLine(reporterField.getText(), 120, "Reporter name", true);
            String contact = Validator.singleLine(contactField.getText(), 150, "Contact", false);

            LocalDate eventDate;
            try {
                eventDate = LocalDate.parse(dateField.getText().trim());
            } catch (DateTimeParseException e) {
                throw new ValidationException("Enter the item date in YYYY-MM-DD format.");
            }
            Validator.eventDate(eventDate);

            Item item = itemType == ItemType.LOST ? new LostItem() : new FoundItem();
            if (initial != null) {
                item.setId(initial.getId());
                item.setRecordKey(initial.getRecordKey());
                item.setStatus(initial.getStatus());
                item.setReporterUserId(initial.getReporterUserId());
                item.setCreatedAt(initial.getCreatedAt());
                item.setPhotoPath(photoRemoved ? null : initial.getPhotoPath());
            }
            item.setName(name);
            item.setCategory(category);
            item.setDescription(description);
            item.setLocation(location);
            item.setEventDate(eventDate);
            item.setReporterName(reporter);
            item.setContact(contact);
            result = item;
            approved = true;
            dispose();
        } catch (ValidationException e) {
            UiUtil.showError(this, e);
        }
    }

    public boolean isApproved() {
        return approved;
    }

    public Item getResult() {
        return result;
    }

    public Path getSelectedPhoto() {
        return selectedPhoto;
    }

    public boolean isPhotoRemoved() {
        return photoRemoved;
    }
}
