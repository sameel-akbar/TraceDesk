package com.tracedesk;

import com.tracedesk.app.TraceDeskApplication;
import com.tracedesk.util.UiUtil;

import javax.swing.SwingUtilities;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UiUtil.installTheme();
            new TraceDeskApplication().start();
        });
    }
}
