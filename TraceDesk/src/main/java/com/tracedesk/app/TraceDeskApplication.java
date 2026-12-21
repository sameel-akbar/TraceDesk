package com.tracedesk.app;

import com.tracedesk.controller.MainController;
import com.tracedesk.model.User;
import com.tracedesk.util.UiUtil;
import com.tracedesk.view.ChangePasswordDialog;
import com.tracedesk.view.LoginFrame;
import com.tracedesk.view.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

public class TraceDeskApplication {
    private ApplicationContext context;
    private LoginFrame loginFrame;
    private MainFrame mainFrame;
    private MainController mainController;

    public void start() {
        try {
            context = new ApplicationContext();
            context.startBackgroundServices();
            showLogin();
        } catch (Exception e) {
            UiUtil.showError(null, e);
            System.exit(1);
        }
    }

    private void showLogin() {
        if (mainController != null) {
            mainController.shutdown();
            mainController = null;
        }
        if (mainFrame != null) {
            mainFrame.dispose();
            mainFrame = null;
        }
        loginFrame = new LoginFrame();
        loginFrame.setDefaultCloseOperation(javax.swing.JFrame.DO_NOTHING_ON_CLOSE);
        loginFrame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                requestExit();
            }
        });
        loginFrame.setLoginAction(this::attemptLogin);
        loginFrame.setVisible(true);
    }

    private void attemptLogin() {
        String username = loginFrame.getUsername();
        char[] password = loginFrame.getPassword();
        loginFrame.setBusy(true, "Signing in...");
        new SwingWorker<User, Void>() {
            @Override
            protected User doInBackground() throws Exception {
                return context.authService().authenticate(username, password);
            }

            @Override
            protected void done() {
                try {
                    User user = get();
                    loginFrame.setBusy(false, " ");
                    if (user.isMustChangePassword()) {
                        ChangePasswordDialog dialog = new ChangePasswordDialog(
                                loginFrame, context.authService(), user, true);
                        dialog.setVisible(true);
                        if (!dialog.isChanged()) {
                            loginFrame.clearPassword();
                            return;
                        }
                    }
                    loginFrame.dispose();
                    loginFrame = null;
                    showMain(user);
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    loginFrame.setBusy(false, cause.getMessage());
                    loginFrame.clearPassword();
                }
            }
        }.execute();
    }

    private void showMain(User user) {
        mainFrame = new MainFrame(user);
        mainController = new MainController(context, mainFrame, user, this::showLogin, this::requestExit);
        mainFrame.setVisible(true);
    }

    private void requestExit() {
        int choice = JOptionPane.showConfirmDialog(mainFrame,
                "Close TraceDesk?", "Exit", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            shutdown();
        }
    }

    private void shutdown() {
        if (mainController != null) mainController.shutdown();
        if (context != null) context.close();
        if (mainFrame != null) mainFrame.dispose();
        if (loginFrame != null) loginFrame.dispose();
        System.exit(0);
    }
}
