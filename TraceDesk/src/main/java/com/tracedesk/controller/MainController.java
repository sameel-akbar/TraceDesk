package com.tracedesk.controller;

import com.tracedesk.app.ApplicationContext;
import com.tracedesk.model.Claim;
import com.tracedesk.model.FoundItem;
import com.tracedesk.model.Item;
import com.tracedesk.model.ItemStatus;
import com.tracedesk.model.ItemType;
import com.tracedesk.model.LostItem;
import com.tracedesk.model.MatchResult;
import com.tracedesk.model.NotificationType;
import com.tracedesk.model.Permission;
import com.tracedesk.model.User;
import com.tracedesk.util.AppPaths;
import com.tracedesk.util.UiUtil;
import com.tracedesk.view.ChangePasswordDialog;
import com.tracedesk.view.ClaimDialog;
import com.tracedesk.view.ItemDetailsDialog;
import com.tracedesk.view.ItemDialog;
import com.tracedesk.view.MainFrame;
import com.tracedesk.view.MatchDialog;
import com.tracedesk.view.NotificationsDialog;
import com.tracedesk.view.SettingsDialog;
import com.tracedesk.view.UserManagementDialog;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@SuppressWarnings("this-escape")
public class MainController {
    private final ApplicationContext context;
    private final MainFrame frame;
    private final User currentUser;
    private final Runnable logoutAction;
    private final Runnable exitAction;
    private final Timer refreshTimer;

    public MainController(ApplicationContext context, MainFrame frame, User currentUser,
                          Runnable logoutAction, Runnable exitAction) {
        this.context = context;
        this.frame = frame;
        this.currentUser = currentUser;
        this.logoutAction = logoutAction;
        this.exitAction = exitAction;
        frame.configureForUser(context.authorizationService());
        bindActions();
        refreshData();
        refreshTimer = new Timer(15_000, e -> refreshQuietly());
        refreshTimer.start();
    }

    private void bindActions() {
        frame.getSearchButton().addActionListener(e -> refreshData());
        frame.getSearchField().addActionListener(e -> refreshData());
        frame.getResetButton().addActionListener(e -> {
            frame.resetFilters();
            refreshData();
        });
        frame.getAddLostButton().addActionListener(e -> addItem(ItemType.LOST));
        frame.getAddFoundButton().addActionListener(e -> addItem(ItemType.FOUND));
        frame.getEditButton().addActionListener(e -> editSelected());
        frame.getDetailsButton().addActionListener(e -> showDetails());
        frame.getClaimButton().addActionListener(e -> claimSelected());
        frame.getReopenButton().addActionListener(e -> reopenSelected());
        frame.getMatchesButton().addActionListener(e -> showMatches());
        frame.getDeleteButton().addActionListener(e -> deleteSelected());
        frame.getExportCsvButton().addActionListener(e -> export(true));
        frame.getExportReportButton().addActionListener(e -> export(false));
        frame.getBackupButton().addActionListener(e -> backup());
        frame.getNotificationsButton().addActionListener(e -> openNotifications());
        frame.getUsersButton().addActionListener(e -> openUsers());
        frame.getSettingsButton().addActionListener(e -> openSettings());
        frame.getChangePasswordButton().addActionListener(e -> changePassword());
        frame.getLogoutButton().addActionListener(e -> logout());
        frame.getItemTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateSelectionState();
        });
        frame.getItemTable().addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) showDetails();
            }
        });
        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { exitAction.run(); }
        });
    }

    public void refreshData() {
        try {
            frame.setCategories(context.itemService().listCategories());
            frame.setItems(context.itemService().search(frame.getSearchCriteria(), currentUser));
            frame.setStats(context.itemService().getDashboardStats());
            frame.setNotificationCount(context.notificationService().unreadCount(currentUser));
            updateSelectionState();
        } catch (Exception e) {
            UiUtil.showError(frame, e);
        }
    }

    private void refreshQuietly() {
        try {
            frame.setItems(context.itemService().search(frame.getSearchCriteria(), currentUser));
            frame.setStats(context.itemService().getDashboardStats());
            frame.setNotificationCount(context.notificationService().unreadCount(currentUser));
            updateSelectionState();
        } catch (Exception e) {
            System.err.println("Automatic refresh warning: " + e.getMessage());
        }
    }

    private void updateSelectionState() {
        Item item = frame.getSelectedItem();
        frame.updatePreview(item, context.photoService());
        boolean selected = item != null;
        frame.getDetailsButton().setEnabled(selected);
        frame.getMatchesButton().setEnabled(selected);
        frame.getEditButton().setEnabled(selected && context.authorizationService().canEdit(currentUser, item));
        frame.getClaimButton().setEnabled(selected
                && context.authorizationService().has(currentUser, Permission.CLAIM_ITEM)
                && item.getStatus() == ItemStatus.OPEN);
        frame.getReopenButton().setEnabled(selected
                && context.authorizationService().has(currentUser, Permission.REOPEN_ITEM)
                && item.getStatus() == ItemStatus.CLAIMED);
        frame.getDeleteButton().setEnabled(selected
                && context.authorizationService().has(currentUser, Permission.DELETE_ITEM));
    }

    private void addItem(ItemType type) {
        String savedPhoto = null;
        Item item = null;
        try {
            ItemDialog dialog = new ItemDialog(frame, null, type, currentUser,
                    context.itemService().listCategories(), context.photoService());
            dialog.setVisible(true);
            if (!dialog.isApproved()) return;
            item = dialog.getResult();
            item.setRecordKey(UUID.randomUUID().toString());
            if (dialog.getSelectedPhoto() != null) {
                savedPhoto = context.photoService().savePhoto(dialog.getSelectedPhoto(), item.getRecordKey());
                item.setPhotoPath(savedPhoto);
            }
            context.itemService().addItem(item, currentUser);
            Item savedItem = item;
            notifyBestEffort(() -> context.notificationDispatcher().notifyStaff(
                    "New " + type.toString().toLowerCase() + " item report",
                    currentUser.getFullName() + " reported: " + savedItem.getName() + " at "
                            + savedItem.getLocation() + ".",
                    NotificationType.INFO, savedItem.getId(), "new-item:" + savedItem.getRecordKey()));
            frame.setStatusMessage("Item #" + item.getId() + " saved successfully.");
            refreshData();
        } catch (Exception e) {
            if (item == null || item.getId() == 0) {
                context.photoService().deletePhoto(savedPhoto);
            }
            UiUtil.showError(frame, e);
        }
    }

    private void editSelected() {
        Item selected = requireSelected();
        if (selected == null) return;
        String newPhoto = null;
        try {
            if (!context.authorizationService().canEdit(currentUser, selected)) {
                throw new SecurityException("You can only edit your own reports.");
            }
            ItemDialog dialog = new ItemDialog(frame, selected, selected.getType(), currentUser,
                    context.itemService().listCategories(), context.photoService());
            dialog.setVisible(true);
            if (!dialog.isApproved()) return;
            Item updated = dialog.getResult();
            String oldPhoto = selected.getPhotoPath();
            if (dialog.getSelectedPhoto() != null) {
                newPhoto = context.photoService().savePhoto(dialog.getSelectedPhoto(), selected.getRecordKey());
                updated.setPhotoPath(newPhoto);
            } else if (dialog.isPhotoRemoved()) {
                updated.setPhotoPath(null);
            }
            context.itemService().updateItem(updated, currentUser);
            if ((newPhoto != null || dialog.isPhotoRemoved()) && oldPhoto != null
                    && !oldPhoto.equals(updated.getPhotoPath())) {
                context.photoService().deletePhoto(oldPhoto);
            }
            frame.setStatusMessage("Item updated successfully.");
            refreshData();
        } catch (Exception e) {
            context.photoService().deletePhoto(newPhoto);
            UiUtil.showError(frame, e);
        }
    }

    private void showDetails() {
        Item selected = requireSelected();
        if (selected == null) return;
        try {
            Item current = context.itemService().getById(selected.getId());
            if (current == null) {
                UiUtil.showInfo(frame, "The selected item no longer exists. Refreshing the table.");
                refreshData();
                return;
            }
            new ItemDetailsDialog(frame, current, context.itemService().listClaimsForItem(current.getId()),
                    context.photoService()).setVisible(true);
        } catch (Exception e) {
            UiUtil.showError(frame, e);
        }
    }

    private void claimSelected() {
        Item item = requireSelected();
        if (item == null) return;
        ClaimDialog dialog = new ClaimDialog(frame);
        dialog.setVisible(true);
        if (!dialog.isApproved()) return;
        try {
            Claim claim = context.itemService().claimItem(item.getId(), dialog.getResult(), currentUser);
            String message = "Your reported item '" + item.getName() + "' was marked as claimed by "
                    + claim.getClaimantName() + ".";
            notifyBestEffort(() -> {
                if (item.getReporterUserId() != null) {
                    context.notificationDispatcher().notifyUser(item.getReporterUserId(), "Item claimed", message,
                            NotificationType.CLAIM, item.getId(), "claim:" + claim.getRecordKey());
                }
            });
            frame.setStatusMessage("Claim recorded successfully.");
            refreshData();
        } catch (Exception e) {
            UiUtil.showError(frame, e);
        }
    }

    private void reopenSelected() {
        Item item = requireSelected();
        if (item == null) return;
        if (JOptionPane.showConfirmDialog(frame, "Reopen this item as available?",
                "Reopen Item", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            context.itemService().reopenItem(item.getId(), currentUser);
            notifyBestEffort(() -> {
                if (item.getReporterUserId() != null) {
                    context.notificationDispatcher().notifyUser(item.getReporterUserId(), "Item reopened",
                            "Your item '" + item.getName() + "' is open again.", NotificationType.INFO,
                            item.getId(), "reopen:" + item.getRecordKey() + ":" + System.currentTimeMillis());
                }
            });
            frame.setStatusMessage("Item reopened successfully.");
            refreshData();
        } catch (Exception e) {
            UiUtil.showError(frame, e);
        }
    }

    private void showMatches() {
        Item item = requireSelected();
        if (item == null) return;
        if (item.getStatus() != ItemStatus.OPEN) {
            UiUtil.showInfo(frame, "Possible matches are available only for open items.");
            return;
        }
        try {
            List<MatchResult> matches = context.matchService().findMatches(item, context.itemService().listOpenItems());
            if (matches.isEmpty()) {
                UiUtil.showInfo(frame, "No likely matches were found for this item.");
                return;
            }
            new MatchDialog(frame, item, matches).setVisible(true);
        } catch (Exception e) {
            UiUtil.showError(frame, e);
        }
    }

    private void deleteSelected() {
        Item item = requireSelected();
        if (item == null) return;
        if (JOptionPane.showConfirmDialog(frame,
                "Permanently delete item #" + item.getId() + " and its claim history?",
                "Delete Item", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        try {
            Item deleted = context.itemService().deleteItem(item.getId(), currentUser);
            if (deleted != null) {
                context.photoService().deletePhoto(deleted.getPhotoPath());
                frame.setStatusMessage("Item #" + deleted.getId() + " deleted successfully.");
            } else {
                frame.setStatusMessage("The item had already been removed.");
            }
            refreshData();
        } catch (Exception e) {
            UiUtil.showError(frame, e);
        }
    }

    private void export(boolean csv) {
        try {
            context.authorizationService().require(currentUser, Permission.EXPORT_DATA);
        } catch (Exception e) {
            UiUtil.showError(frame, e);
            return;
        }
        JFileChooser chooser = new JFileChooser(AppPaths.exports().toFile());
        chooser.setDialogTitle(csv ? "Export CSV" : "Export Text Report");
        chooser.setSelectedFile(AppPaths.exports().resolve(csv ? "tracedesk-items.csv" : "tracedesk-report.txt").toFile());
        chooser.setFileFilter(new FileNameExtensionFilter(csv ? "CSV file" : "Text file", csv ? "csv" : "txt"));
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        try {
            Path destination = withExtension(chooser.getSelectedFile().toPath(), csv ? ".csv" : ".txt");
            if (java.nio.file.Files.exists(destination)
                    && JOptionPane.showConfirmDialog(frame,
                    "Replace the existing file?\n" + destination.toAbsolutePath(),
                    "Confirm Export", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
                return;
            }
            List<Item> items = context.itemService().search(frame.getSearchCriteria(), currentUser);
            if (csv) context.exportService().exportCsv(items, destination);
            else context.exportService().exportTextReport(items, destination);
            UiUtil.showSuccess(frame, "Export completed:\n" + destination.toAbsolutePath());
            frame.setStatusMessage(items.size() + " record(s) exported successfully.");
        } catch (Exception e) {
            UiUtil.showError(frame, e);
        }
    }


    private Path withExtension(Path destination, String extension) {
        String fileName = destination.getFileName() == null ? "" : destination.getFileName().toString();
        if (fileName.toLowerCase(java.util.Locale.ROOT).endsWith(extension)) {
            return destination;
        }
        Path parent = destination.getParent();
        Path named = Path.of(fileName + extension);
        return parent == null ? named : parent.resolve(named);
    }

    private void backup() {
        try {
            context.authorizationService().require(currentUser, Permission.BACKUP_DATABASE);
        } catch (Exception e) {
            UiUtil.showError(frame, e);
            return;
        }
        JFileChooser chooser = new JFileChooser(AppPaths.backups().toFile());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("Choose backup folder");
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        runBackground("Creating backup...", () -> {
            Path path = context.backupService().createTimestampedBackup(chooser.getSelectedFile().toPath());
            return "Full backup created:\n" + path.toAbsolutePath();
        });
    }

    private void openNotifications() {
        new NotificationsDialog(frame, context.notificationService(), currentUser, this::refreshQuietly).setVisible(true);
        refreshQuietly();
    }

    private void openUsers() {
        try {
            context.authorizationService().require(currentUser, Permission.MANAGE_USERS);
            new UserManagementDialog(frame, context.authService()).setVisible(true);
            refreshData();
        } catch (Exception e) {
            UiUtil.showError(frame, e);
        }
    }

    private void openSettings() {
        try {
            context.authorizationService().require(currentUser, Permission.CONFIGURE_SETTINGS);
            new SettingsDialog(frame, context.settingsService(),
                    context.notificationDispatcher()::refreshTrayRegistration).setVisible(true);
        } catch (Exception e) {
            UiUtil.showError(frame, e);
        }
    }

    private void changePassword() {
        new ChangePasswordDialog(frame, context.authService(), currentUser, false).setVisible(true);
    }

    private void logout() {
        if (JOptionPane.showConfirmDialog(frame, "Sign out of TraceDesk?", "Logout",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            shutdown();
            logoutAction.run();
        }
    }

    private Item requireSelected() {
        Item item = frame.getSelectedItem();
        if (item == null) UiUtil.showInfo(frame, "Select an item first.");
        return item;
    }

    private void notifyBestEffort(NotificationOperation operation) {
        try {
            operation.run();
        } catch (Exception e) {
            System.err.println("TraceDesk notification warning: " + e.getMessage());
            frame.setStatusMessage("The main operation succeeded, but a notification could not be delivered.");
        }
    }

    private void runBackground(String status, BackgroundOperation operation) {
        frame.setStatusMessage(status);
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() throws Exception { return operation.run(); }
            @Override protected void done() {
                try {
                    String message = get();
                    UiUtil.showInfo(frame, message);
                    refreshData();
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    UiUtil.showError(frame, cause);
                    frame.setStatusMessage("Operation failed.");
                }
            }
        }.execute();
    }

    public void shutdown() {
        if (refreshTimer != null) refreshTimer.stop();
    }

    @FunctionalInterface
    private interface BackgroundOperation {
        String run() throws Exception;
    }

    @FunctionalInterface
    private interface NotificationOperation {
        void run() throws Exception;
    }
}
