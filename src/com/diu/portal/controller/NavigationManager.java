package com.diu.portal.controller;

import com.diu.portal.model.User;
import com.diu.portal.repository.FileManager;
import javafx.scene.control.Button;

import java.util.*;
import java.util.function.Consumer;

/**
 * NavigationManager — centralized browser-style navigation history and UI state manager.
 *
 * Key properties:
 * - Uses a Deque (ArrayDeque) back stack strictly isolated per logged-in user session
 *   ("Role:userId") so Student, Faculty, and Admin histories are never mixed.
 * - Captures and restores per-page UI state (search queries, selected filters,
 *   pagination indices, cached lists, and FileManager dataVersion to skip unnecessary disk reads).
 * - Prevents duplicate consecutive history entries on page refresh/reload and prevents
 *   re-entrant navigation loops during Back restoration.
 */
public final class NavigationManager {

    private static final int MAX_HISTORY_DEPTH = 50;
    private static final NavigationManager INSTANCE = new NavigationManager();

    /**
     * Immutable-keyed snapshot of a visited page and its preserved UI state.
     */
    public static final class NavigationEntry {
        private final String routeId;
        private final String title;
        private final String subtitle;
        private final Object payload;
        private final Map<String, Object> state = new HashMap<>();
        private long dataVersion;

        public NavigationEntry(String routeId, String title, String subtitle) {
            this(routeId, title, subtitle, null, FileManager.getDataVersion());
        }

        public NavigationEntry(String routeId, String title, String subtitle, Object payload, long dataVersion) {
            this.routeId = Objects.requireNonNull(routeId, "routeId must not be null");
            this.title = title != null ? title : "";
            this.subtitle = subtitle != null ? subtitle : "";
            this.payload = payload;
            this.dataVersion = dataVersion;
        }

        public static NavigationEntry of(String routeId, String title, String subtitle,
                                         Object payload, long dataVersion) {
            return new NavigationEntry(routeId, title, subtitle, payload, dataVersion);
        }

        public String getRouteId() {
            return routeId;
        }

        public String getTitle() {
            return title;
        }

        public String getSubtitle() {
            return subtitle;
        }

        public Object getPayload() {
            return payload;
        }

        public Map<String, Object> getState() {
            return state;
        }

        public void setState(Map<String, Object> newState) {
            state.clear();
            if (newState != null) {
                state.putAll(newState);
            }
        }

        public long getDataVersion() {
            return dataVersion;
        }

        public void setDataVersion(long dataVersion) {
            this.dataVersion = dataVersion;
        }

        public void refreshDataVersion() {
            this.dataVersion = FileManager.getDataVersion();
        }
    }

    private static final class SessionHistory {
        final Deque<NavigationEntry> backStack = new ArrayDeque<>();
        NavigationEntry currentEntry;
        boolean restoring = false;
    }

    private final Map<String, SessionHistory> sessions = new HashMap<>();

    private NavigationManager() {
    }

    public static NavigationManager getInstance() {
        return INSTANCE;
    }

    /** Canonical session identifier isolating Student, Faculty, and Admin sessions cleanly. */
    public static String sessionKeyFor(User user) {
        if (user == null) return "Anonymous:none";
        return user.getRole() + ":" + (user.getUserId() != null ? user.getUserId() : user.getUsername());
    }

    public synchronized void resetSession(String sessionKey) {
        if (sessionKey == null) return;
        sessions.put(sessionKey, new SessionHistory());
    }

    public synchronized void clearSession(String sessionKey) {
        if (sessionKey == null) return;
        sessions.remove(sessionKey);
    }

    private SessionHistory getOrCreateSession(String sessionKey) {
        return sessions.computeIfAbsent(sessionKey, k -> new SessionHistory());
    }

    /**
     * Records forward navigation to a target route.
     * - If restoring via Back navigation, does nothing (prevents re-entrant loops).
     * - If target route equals the active route, updates metadata without pushing duplicate entries.
     * - Otherwise captures live UI state into the current entry and pushes it onto the Deque.
     */
    public synchronized void navigate(String sessionKey,
                                      NavigationEntry target,
                                      Consumer<NavigationEntry> currentStateCapturer) {
        if (sessionKey == null || target == null) return;
        SessionHistory session = getOrCreateSession(sessionKey);
        if (session.restoring) {
            return;
        }

        if (session.currentEntry == null) {
            session.currentEntry = target;
            return;
        }

        // Same-route reload / refresh: update active entry without pushing duplicate history
        if (Objects.equals(session.currentEntry.getRouteId(), target.getRouteId())) {
            if (currentStateCapturer != null) {
                currentStateCapturer.accept(target);
            }
            target.refreshDataVersion();
            session.currentEntry = target;
            return;
        }

        // Capture current screen UI state before pushing onto history stack
        if (currentStateCapturer != null) {
            session.currentEntry.getState().clear();
            currentStateCapturer.accept(session.currentEntry);
            session.currentEntry.refreshDataVersion();
        }

        // Guard against consecutive duplicate route entries on stack
        NavigationEntry top = session.backStack.peek();
        if (top == null || !Objects.equals(top.getRouteId(), session.currentEntry.getRouteId())) {
            session.backStack.push(session.currentEntry);
            while (session.backStack.size() > MAX_HISTORY_DEPTH) {
                session.backStack.removeLast();
            }
        }
        session.currentEntry = target;
    }

    /**
     * Pops and returns the immediately previous NavigationEntry, or null if history is empty.
     * Caller should invoke restoreCallback via executeRestore(...) or run inside beginRestore/endRestore
     * so restoring does not re-push onto the stack.
     */
    public synchronized NavigationEntry popBack(String sessionKey) {
        if (sessionKey == null) return null;
        SessionHistory session = sessions.get(sessionKey);
        if (session == null || session.backStack.isEmpty()) {
            return null;
        }
        NavigationEntry previous = session.backStack.pop();
        session.currentEntry = previous;
        return previous;
    }

    /** Executes restoration safely with the restoring guard enabled to eliminate navigation loops. */
    public void runRestoring(String sessionKey, Runnable restoreAction) {
        if (sessionKey == null || restoreAction == null) return;
        SessionHistory session = getOrCreateSession(sessionKey);
        session.restoring = true;
        try {
            restoreAction.run();
        } finally {
            session.restoring = false;
        }
    }

    public synchronized boolean isRestoring(String sessionKey) {
        SessionHistory s = sessions.get(sessionKey);
        return s != null && s.restoring;
    }

    public synchronized boolean canGoBack(String sessionKey) {
        if (sessionKey == null) return false;
        SessionHistory session = sessions.get(sessionKey);
        return session != null && !session.backStack.isEmpty();
    }

    public synchronized int getHistoryDepth(String sessionKey) {
        if (sessionKey == null) return 0;
        SessionHistory session = sessions.get(sessionKey);
        return session != null ? session.backStack.size() : 0;
    }

    public synchronized NavigationEntry getCurrentEntry(String sessionKey) {
        if (sessionKey == null) return null;
        SessionHistory session = sessions.get(sessionKey);
        return session != null ? session.currentEntry : null;
    }

    public synchronized NavigationEntry getPreviousEntry(String sessionKey) {
        if (sessionKey == null) return null;
        SessionHistory session = sessions.get(sessionKey);
        return session != null ? session.backStack.peek() : null;
    }

    public synchronized List<String> getHistoryRouteIds(String sessionKey) {
        if (sessionKey == null) return List.of();
        SessionHistory session = sessions.get(sessionKey);
        if (session == null) return List.of();
        List<String> ids = new ArrayList<>();
        for (NavigationEntry e : session.backStack) {
            ids.add(e.getRouteId());
        }
        return ids;
    }

    /**
     * Synchronizes Back button visibility, disable state, and dynamic destination tooltip.
     */
    public void updateBackButton(Button backBtn, String sessionKey) {
        if (backBtn == null) return;
        NavigationEntry prev = getPreviousEntry(sessionKey);
        boolean canBack = prev != null;
        backBtn.setVisible(canBack);
        backBtn.setManaged(canBack);
        backBtn.setDisable(!canBack);
        if (canBack) {
            UiComponentHelper.withTooltip(backBtn, "Back to " + prev.getTitle());
        }
    }
}
