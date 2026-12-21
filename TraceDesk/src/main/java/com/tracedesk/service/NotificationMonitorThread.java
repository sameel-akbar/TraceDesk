package com.tracedesk.service;

import com.tracedesk.model.Item;
import com.tracedesk.model.ItemType;
import com.tracedesk.model.MatchResult;
import com.tracedesk.model.NotificationType;

import java.util.List;

/** Periodically checks the local database for likely lost/found matches. */
@SuppressWarnings("this-escape")
public class NotificationMonitorThread extends Thread {
    private final ItemService itemService;
    private final MatchService matchService;
    private final NotificationDispatcher dispatcher;
    private final SettingsService settingsService;
    private volatile boolean running = true;

    public NotificationMonitorThread(ItemService itemService, MatchService matchService,
                                     NotificationDispatcher dispatcher, SettingsService settingsService) {
        super("TraceDesk-Notification-Monitor");
        this.itemService = itemService;
        this.matchService = matchService;
        this.dispatcher = dispatcher;
        this.settingsService = settingsService;
        setDaemon(true);
    }

    @Override
    public void run() {
        while (running && !isInterrupted()) {
            try {
                scanForMatches();
                int seconds = settingsService.getIntInRange(
                        SettingsService.MATCH_INTERVAL_SECONDS, 60, 30, 3600);
                Thread.sleep(seconds * 1000L);
            } catch (InterruptedException e) {
                interrupt();
                break;
            } catch (Exception e) {
                System.err.println("Notification monitor failed: " + e.getMessage());
                try {
                    Thread.sleep(30_000L);
                } catch (InterruptedException interruptedException) {
                    interrupt();
                    break;
                }
            }
        }
    }

    void scanForMatches() throws Exception {
        List<Item> openItems = itemService.listOpenItems();
        for (Item lost : openItems) {
            if (lost.getType() != ItemType.LOST) {
                continue;
            }
            List<MatchResult> matches = matchService.findMatches(lost, openItems);
            for (MatchResult result : matches.stream().limit(3).toList()) {
                if (result.score() < 8) {
                    continue;
                }
                Item found = result.item();
                String title = "Possible item match";
                String message = "A found item (" + found.getName() + ") may match your lost item ("
                        + lost.getName() + "). Match score: " + result.score() + ".";
                String key = "match:" + stableKey(lost) + ":" + stableKey(found);
                if (lost.getReporterUserId() != null) {
                    dispatcher.notifyUser(lost.getReporterUserId(), title, message,
                            NotificationType.MATCH, lost.getId(), key);
                } else {
                    dispatcher.notifyStaff(title, message, NotificationType.MATCH, lost.getId(), key);
                }
            }
        }
    }

    private String stableKey(Item item) {
        return item.getRecordKey() == null || item.getRecordKey().isBlank()
                ? Long.toString(item.getId()) : item.getRecordKey();
    }

    public void shutdown() {
        running = false;
        interrupt();
    }
}
