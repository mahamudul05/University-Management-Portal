package com.diu.portal.controller;

import com.diu.portal.model.AcademicAnnouncement;
import com.diu.portal.model.AcademicSchedulingRequest;
import com.diu.portal.model.Course;
import com.diu.portal.model.Faculty;
import com.diu.portal.model.Message;
import com.diu.portal.model.SectionDesignation;
import com.diu.portal.model.Student;
import com.diu.portal.model.StudentNotification;
import com.diu.portal.model.User;
import com.diu.portal.repository.FileManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * MessagingController — modular reusable Student <-> Faculty one-to-one messaging controller.
 * Shared across both Student and Faculty portals via fx:include to keep code DRY and maintainable.
 * Demonstrates: Polymorphism (operating on User references dispatched by Student/Faculty runtime types),
 * Encapsulation, Persistent Storage Integration, Role-Based Access Enforcement, and Live Auto-Refresh.
 */
public class MessagingController {

    private static final Duration AUTO_REFRESH_INTERVAL = Duration.seconds(3);

    @FXML private VBox messagesRoot;
    @FXML private Label msgErrorBanner;

    // Left panel — Directory & Conversations
    @FXML private Label contactDirectoryTitle;
    @FXML private Label totalUnreadPill;
    @FXML private TextField contactSearchField;
    @FXML private Button clearSearchBtn;
    @FXML private Button filterAllBtn;
    @FXML private Button filterConversationsBtn;
    @FXML private Button filterNotificationsBtn;
    @FXML private ScrollPane contactScrollPane;
    @FXML private VBox contactListBox;

    // Center panel — Empty state, Notifications & Active chat
    @FXML private VBox emptyStatePane;
    @FXML private Label emptyStateSubtitle;
    @FXML private VBox notificationsPane;
    @FXML private Label notificationsCountLabel;
    @FXML private Button markAllNotifsReadBtn;
    @FXML private VBox notificationsFeedBox;
    @FXML private VBox activeChatPane;
    @FXML private Label chatPartnerAvatar;
    @FXML private Label chatPartnerName;
    @FXML private Label chatPartnerRolePill;
    @FXML private Label chatPartnerDetails;
    @FXML private Button refreshChatBtn;
    @FXML private ScrollPane messagesScrollPane;
    @FXML private VBox messagesBox;
    @FXML private TextField messageInputField;
    @FXML private Button sendBtn;

    private final FileManager fileManager = new FileManager();
    private User currentUser;
    private User selectedPartner;
    private boolean conversationsOnlyFilter = false;
    private boolean notificationsViewActive = false;
    private Consumer<Integer> unreadCountListener;
    private Timeline autoRefreshTimeline;
    private String lastRenderedSignature = "";
    private int lastRenderedCount = -1;
    private String editingMessageId = null;
    private boolean suppressSearchListener = false;
    private Runnable extraBadgeRefreshCallback;
    private Consumer<String> openTicketCallback;

    public void setNotificationCallbacks(Runnable extraBadgeRefreshCallback, Consumer<String> openTicketCallback) {
        this.extraBadgeRefreshCallback = extraBadgeRefreshCallback;
        this.openTicketCallback = openTicketCallback;
    }

    @FXML
    public void initialize() {
        contactSearchField.textProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasText = newVal != null && !newVal.trim().isEmpty();
            clearSearchBtn.setVisible(hasText);
            clearSearchBtn.setManaged(hasText);
            if (!suppressSearchListener) {
                refreshContacts();
            }
        });

        sendBtn.setDisable(true);
        messageInputField.textProperty().addListener((obs, oldVal, newVal) ->
                sendBtn.setDisable(newVal == null || newVal.trim().isEmpty() || selectedPartner == null));

        // Stop polling automatically if the host window closes
        messagesRoot.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.windowProperty().addListener((wObs, oldWin, newWin) -> {
                    if (newWin != null) {
                        newWin.showingProperty().addListener((sObs, wasShowing, isShowing) -> {
                            if (!isShowing) {
                                stopAutoRefresh();
                            }
                        });
                    }
                });
            }
        });
    }

    /**
     * Initializes messaging context for the authenticated Student or Faculty user.
     */
    public void initMessaging(User user, Consumer<Integer> unreadCountListener) {
        this.currentUser = user;
        this.unreadCountListener = unreadCountListener;
        this.selectedPartner = null;
        this.lastRenderedSignature = "";
        this.lastRenderedCount = -1;
        this.editingMessageId = null;
        hideError();

        if (user instanceof Student) {
            contactDirectoryTitle.setText("Faculty Directory");
            contactSearchField.setPromptText("Search faculty by name, dept, or course...");
            emptyStateSubtitle.setText(
                    "Select a faculty member from the directory on the left to ask academic questions or view previous conversations.");
            if (filterNotificationsBtn != null) {
                filterNotificationsBtn.setVisible(true);
                filterNotificationsBtn.setManaged(true);
            }
        } else if (user instanceof Faculty) {
            contactDirectoryTitle.setText("Student Directory");
            contactSearchField.setPromptText("Search students by name, Student ID, or section...");
            emptyStateSubtitle.setText(
                    "Select a student from the directory on the left to start a private conversation or reply to incoming messages.");
            if (filterNotificationsBtn != null) {
                filterNotificationsBtn.setVisible(true);
                filterNotificationsBtn.setManaged(true);
            }
        } else {
            contactDirectoryTitle.setText("Messages");
            emptyStateSubtitle.setText("Messaging is available exclusively between Students and Faculty members.");
            if (filterNotificationsBtn != null) {
                filterNotificationsBtn.setVisible(false);
                filterNotificationsBtn.setManaged(false);
            }
        }

        this.notificationsViewActive = false;
        showEmptyState();
        updateFilterButtonsStyle();
        refreshAll(false);
        startAutoRefresh();
    }

    /** Called when user navigates to the Messages tab so contacts and unread badges stay up to date. */
    public void onPanelActivated() {
        hideError();
        refreshAll(true);
    }

    public String getSearchText() {
        return contactSearchField.getText();
    }

    public boolean isConversationsOnlyFilter() {
        return conversationsOnlyFilter;
    }

    public String getSelectedPartnerUserId() {
        return selectedPartner != null ? selectedPartner.getUserId() : null;
    }

    /** Restores messaging search, filter pill, and active conversation state during Back navigation. */
    public void restoreState(String search, boolean conversationsOnly, String partnerUserId) {
        if (currentUser == null) return;
        hideError();
        suppressSearchListener = true;
        try {
            String text = search != null ? search : "";
            contactSearchField.setText(text);
            boolean hasText = !text.trim().isEmpty();
            clearSearchBtn.setVisible(hasText);
            clearSearchBtn.setManaged(hasText);
            this.conversationsOnlyFilter = conversationsOnly;
            updateFilterButtonsStyle();
        } finally {
            suppressSearchListener = false;
        }

        if (partnerUserId != null && !partnerUserId.trim().isEmpty()) {
            User partner = fileManager.findUserAccountById(partnerUserId);
            if (partner != null && fileManager.canUsersMessage(currentUser.getUserId(), partner.getUserId())) {
                openConversation(partner);
                return;
            }
        }
        this.selectedPartner = null;
        this.notificationsViewActive = false;
        showEmptyState();
        refreshAll(false);
    }

    public boolean isNotificationsViewActive() {
        return notificationsViewActive;
    }

    /** Cleanly stops background auto-refresh polling (e.g. on logout). */
    public void stopAutoRefresh() {
        if (autoRefreshTimeline != null) {
            autoRefreshTimeline.stop();
            autoRefreshTimeline = null;
        }
    }

    private void startAutoRefresh() {
        stopAutoRefresh();
        autoRefreshTimeline = new Timeline(new KeyFrame(AUTO_REFRESH_INTERVAL, e -> onAutoRefreshTick()));
        autoRefreshTimeline.setCycleCount(Timeline.INDEFINITE);
        autoRefreshTimeline.play();
    }

    private void onAutoRefreshTick() {
        if (currentUser == null) return;
        try {
            updateTotalUnreadIndicators();
            if (messagesRoot.isVisible()) {
                refreshContacts();
                if (notificationsViewActive) {
                    refreshNotificationsFeed();
                } else if (selectedPartner != null) {
                    loadActiveConversation(true, false);
                }
            }
        } catch (Exception ex) {
            // Avoid interrupting background timer; display banner only while viewing messages
            if (messagesRoot.isVisible()) {
                showError("Unable to sync messages: " + ex.getMessage());
            }
        }
    }

    // ============================================================
    //  FILTER & SEARCH HANDLERS
    // ============================================================

    @FXML
    void clearContactSearch(ActionEvent event) {
        contactSearchField.clear();
    }

    @FXML
    void selectAllFilter(ActionEvent event) {
        conversationsOnlyFilter = false;
        notificationsViewActive = false;
        if (selectedPartner == null) showEmptyState();
        else showActiveChatHeader(selectedPartner);
        updateFilterButtonsStyle();
        refreshContacts();
    }

    @FXML
    void selectConversationsFilter(ActionEvent event) {
        conversationsOnlyFilter = true;
        notificationsViewActive = false;
        if (selectedPartner == null) showEmptyState();
        else showActiveChatHeader(selectedPartner);
        updateFilterButtonsStyle();
        refreshContacts();
    }

    @FXML
    void selectNotificationsFilter(ActionEvent event) {
        if (currentUser == null) return;
        notificationsViewActive = true;
        updateFilterButtonsStyle();
        showNotificationsPane();
        refreshNotificationsFeed();
    }

    @FXML
    void handleMarkAllNotificationsRead(ActionEvent event) {
        if (currentUser == null) return;
        fileManager.markAllNotificationsRead(currentUser.getUserId());
        refreshNotificationsFeed();
        refreshContacts();
        updateTotalUnreadIndicators();
    }

    @FXML
    void handleManualRefresh(ActionEvent event) {
        hideError();
        refreshAll(true);
    }

    private void updateFilterButtonsStyle() {
        filterAllBtn.getStyleClass().removeAll("filter-pill", "filter-pill-active");
        filterConversationsBtn.getStyleClass().removeAll("filter-pill", "filter-pill-active");
        if (notificationsViewActive && currentUser != null) {
            filterAllBtn.getStyleClass().add("filter-pill");
            filterConversationsBtn.getStyleClass().add("filter-pill");
        } else {
            filterAllBtn.getStyleClass().add(conversationsOnlyFilter ? "filter-pill" : "filter-pill-active");
            filterConversationsBtn.getStyleClass().add(conversationsOnlyFilter ? "filter-pill-active" : "filter-pill");
        }
        if (filterNotificationsBtn != null) {
            filterNotificationsBtn.getStyleClass().removeAll("filter-pill", "filter-pill-active");
            filterNotificationsBtn.getStyleClass().add(notificationsViewActive ? "filter-pill-active" : "filter-pill");
        }
    }

    // ============================================================
    //  DATA REFRESH & CONTACT LIST RENDERING
    // ============================================================

    public void refreshAll(boolean markActiveRead) {
        if (currentUser == null) return;
        try {
            if (selectedPartner != null) {
                User refreshedPartner = fileManager.findUserAccountById(selectedPartner.getUserId());
                if (refreshedPartner == null || !fileManager.canUsersMessage(currentUser.getUserId(), refreshedPartner.getUserId())) {
                    selectedPartner = null;
                    if (!notificationsViewActive) showEmptyState();
                } else {
                    selectedPartner = refreshedPartner;
                }
            }
            if (notificationsViewActive) {
                showNotificationsPane();
                refreshNotificationsFeed();
            } else if (selectedPartner != null) {
                loadActiveConversation(markActiveRead, false);
            }
            refreshContacts();
            updateTotalUnreadIndicators();
        } catch (SecurityException | IllegalStateException ex) {
            showError(ex.getMessage());
        }
    }

    private void updateTotalUnreadIndicators() {
        if (currentUser == null) return;
        int totalUnread = fileManager.getUnreadCount(currentUser.getUserId());
        int notifUnread = fileManager.getUnreadNotificationCount(currentUser.getUserId());
        totalUnreadPill.getStyleClass().removeAll("unread-pill-header", "all-read-pill");
        if (totalUnread > 0) {
            totalUnreadPill.setText(totalUnread + " Unread");
            totalUnreadPill.getStyleClass().add("unread-pill-header");
        } else {
            totalUnreadPill.setText("All Read");
            totalUnreadPill.getStyleClass().add("all-read-pill");
        }
        if (unreadCountListener != null) {
            unreadCountListener.accept(totalUnread);
        }
        if (filterNotificationsBtn != null) {
            filterNotificationsBtn.setText(notifUnread > 0 ? "Notifications (" + notifUnread + ")" : "Notifications");
        }
        if (extraBadgeRefreshCallback != null) {
            extraBadgeRefreshCallback.run();
        }
    }

    private void refreshContacts() {
        if (currentUser == null) return;
        try {
            String keyword = contactSearchField.getText();
            List<User> contacts = fileManager.getAllowedMessagingContacts(currentUser, keyword);
            Map<String, List<Message>> convMap = fileManager.getConversationsForUser(currentUser.getUserId());
            List<Course> allCourses = (currentUser instanceof Student) ? fileManager.loadCourses() : List.of();

            contactListBox.getChildren().clear();
            int renderedCount = 0;

            for (User partner : contacts) {
                List<Message> conv = convMap.get(partner.getUserId());
                boolean hasHistory = conv != null && !conv.isEmpty();
                if (conversationsOnlyFilter && !hasHistory) {
                    continue;
                }
                int unreadFromPartner = countUnreadFrom(conv, partner.getUserId());
                Message lastMsg = hasHistory ? conv.get(conv.size() - 1) : null;
                contactListBox.getChildren().add(createContactRow(partner, lastMsg, unreadFromPartner, allCourses));
                renderedCount++;
            }

            if (renderedCount == 0) {
                Label emptyContacts = new Label();
                emptyContacts.setWrapText(true);
                emptyContacts.setMaxWidth(290);
                emptyContacts.setStyle("-fx-padding: 24 14 24 14; -fx-alignment: CENTER;");
                emptyContacts.getStyleClass().add("muted-label");
                if (keyword != null && !keyword.trim().isEmpty()) {
                    emptyContacts.setText("No matching contacts found for \"" + keyword.trim() + "\".");
                } else if (conversationsOnlyFilter) {
                    emptyContacts.setText("No previous conversations yet. Switch to \"All Contacts\" to start chatting.");
                } else {
                    emptyContacts.setText("No contacts available.");
                }
                contactListBox.getChildren().add(emptyContacts);
            }
        } catch (IllegalStateException ex) {
            showError(ex.getMessage());
        }
    }

    private int countUnreadFrom(List<Message> conv, String partnerUserId) {
        if (conv == null || conv.isEmpty()) return 0;
        int count = 0;
        for (Message m : conv) {
            if (Objects.equals(m.getSenderUserId(), partnerUserId)
                    && Objects.equals(m.getReceiverUserId(), currentUser.getUserId())
                    && !m.isRead()) {
                count++;
            }
        }
        return count;
    }

    private HBox createContactRow(User partner, Message lastMsg, int unreadCount, List<Course> allCourses) {
        boolean isSelected = selectedPartner != null && Objects.equals(selectedPartner.getUserId(), partner.getUserId());

        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add(isSelected ? "contact-item-active" : "contact-item");
        row.setUserData(partner.getUserId());

        Label avatar = new Label(UiComponentHelper.extractInitials(partner.getName()));
        avatar.getStyleClass().addAll("avatar-circle",
                (partner instanceof Faculty) ? "avatar-faculty" : "avatar-student");
        UiComponentHelper.applyUserAvatarToLabel(avatar, partner, (partner instanceof Faculty), 38);

        VBox textCol = new VBox(2);
        textCol.setMinWidth(0);
        HBox.setHgrow(textCol, Priority.ALWAYS);

        // Top line: Name + Time
        HBox topRow = new HBox(6);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label nameLbl = new Label(nonEmptyOrDash(partner.getName()));
        nameLbl.getStyleClass().add("contact-name");
        nameLbl.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(nameLbl, Priority.ALWAYS);
        topRow.getChildren().add(nameLbl);

        if (partner instanceof Student) {
            List<String> badges = fileManager.getStudentDesignationBadges(partner.getUserId());
            if (!badges.isEmpty()) {
                String first = badges.get(0);
                boolean isCr = first.startsWith(SectionDesignation.ROLE_CR + " ");
                Label desigBadge = new Label(isCr ? "CR" : "CO-CR");
                desigBadge.getStyleClass().add(isCr ? "badge-cr" : "badge-cocr");
                UiComponentHelper.withTooltip(desigBadge, String.join(", ", badges));
                topRow.getChildren().add(desigBadge);
            }
        }

        if (lastMsg != null) {
            Label timeLbl = new Label(lastMsg.getShortTime());
            timeLbl.getStyleClass().add("contact-time");
            topRow.getChildren().add(timeLbl);
        }

        // Subtitle: Dept/Designation/Course or Student ID/Section
        Label subLbl = new Label(formatPartnerShortSubtitle(partner, allCourses));
        subLbl.getStyleClass().add("contact-sub");

        textCol.getChildren().addAll(topRow, subLbl);

        // Preview + Unread badge row (when conversation history exists)
        if (lastMsg != null) {
            HBox bottomRow = new HBox(6);
            bottomRow.setAlignment(Pos.CENTER_LEFT);
            String prefix = Objects.equals(lastMsg.getSenderUserId(), currentUser.getUserId()) ? "You: " : "";
            Label previewLbl = new Label(prefix + lastMsg.getContent().replace('\n', ' '));
            previewLbl.getStyleClass().add(unreadCount > 0 ? "contact-preview-unread" : "contact-preview");
            previewLbl.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(previewLbl, Priority.ALWAYS);
            bottomRow.getChildren().add(previewLbl);

            if (unreadCount > 0) {
                Label badge = new Label(String.valueOf(unreadCount));
                badge.getStyleClass().add("unread-badge");
                bottomRow.getChildren().add(badge);
            }
            textCol.getChildren().add(bottomRow);
        }

        row.getChildren().addAll(avatar, textCol);
        row.setOnMouseClicked(e -> openConversation(partner));
        return row;
    }

    // ============================================================
    //  CONVERSATION SELECTION & MESSAGE RENDERING
    // ============================================================

    public void openConversation(User partner) {
        if (currentUser == null || partner == null) return;
        hideError();

        if (!fileManager.canUsersMessage(currentUser.getUserId(), partner.getUserId())) {
            showError("Access denied: you are only authorized to message "
                    + (currentUser instanceof Student ? "faculty members." : "students."));
            return;
        }

        this.selectedPartner = partner;
        this.notificationsViewActive = false;
        this.lastRenderedSignature = "";
        this.lastRenderedCount = -1;
        this.editingMessageId = null;

        updateFilterButtonsStyle();
        showActiveChatHeader(partner);
        loadActiveConversation(true, true);
        refreshContacts();
        updateTotalUnreadIndicators();

        sendBtn.setDisable(messageInputField.getText() == null || messageInputField.getText().trim().isEmpty());
        messageInputField.requestFocus();
    }

    private void showEmptyState() {
        emptyStatePane.setVisible(true);
        emptyStatePane.setManaged(true);
        if (notificationsPane != null) {
            notificationsPane.setVisible(false);
            notificationsPane.setManaged(false);
        }
        activeChatPane.setVisible(false);
        activeChatPane.setManaged(false);
    }

    private void showNotificationsPane() {
        emptyStatePane.setVisible(false);
        emptyStatePane.setManaged(false);
        if (notificationsPane != null) {
            notificationsPane.setVisible(true);
            notificationsPane.setManaged(true);
        }
        activeChatPane.setVisible(false);
        activeChatPane.setManaged(false);
    }

    private void showActiveChatHeader(User partner) {
        emptyStatePane.setVisible(false);
        emptyStatePane.setManaged(false);
        if (notificationsPane != null) {
            notificationsPane.setVisible(false);
            notificationsPane.setManaged(false);
        }
        activeChatPane.setVisible(true);
        activeChatPane.setManaged(true);

        chatPartnerAvatar.getStyleClass().removeAll("avatar-faculty", "avatar-student");
        chatPartnerAvatar.getStyleClass().add((partner instanceof Faculty) ? "avatar-faculty" : "avatar-student");
        UiComponentHelper.applyUserAvatarToLabel(chatPartnerAvatar, partner, (partner instanceof Faculty), 40);

        chatPartnerName.setText(nonEmptyOrDash(partner.getName()));
        chatPartnerRolePill.setText(partner.getRole().toUpperCase());
        chatPartnerDetails.setText(formatPartnerHeaderDetails(partner));
    }

    private void loadActiveConversation(boolean markAsRead, boolean forceScrollToBottom) {
        if (currentUser == null || selectedPartner == null) return;
        // Avoid replacing bubble DOM while user has an inline edit box active
        if (editingMessageId != null && !forceScrollToBottom) {
            return;
        }
        try {
            if (markAsRead) {
                int marked = fileManager.markConversationRead(currentUser.getUserId(), selectedPartner.getUserId());
                if (marked > 0) {
                    updateTotalUnreadIndicators();
                    refreshContacts();
                }
            }

            List<Message> messages = fileManager.getConversation(currentUser.getUserId(), selectedPartner.getUserId());
            String signature = buildRenderSignature(selectedPartner.getUserId(), messages);

            if (signature.equals(lastRenderedSignature)) {
                return;
            }

            boolean shouldScroll = (forceScrollToBottom || messages.size() > lastRenderedCount) && editingMessageId == null;
            lastRenderedSignature = signature;
            lastRenderedCount = messages.size();
            renderMessages(messages, shouldScroll);
        } catch (SecurityException | IllegalStateException ex) {
            showError(ex.getMessage());
        }
    }

    private String buildRenderSignature(String partnerId, List<Message> messages) {
        String editState = editingMessageId != null ? editingMessageId : "NONE";
        if (messages.isEmpty()) {
            return partnerId + "|EMPTY|" + editState;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(partnerId).append('|').append(messages.size()).append('|').append(editState);
        for (Message m : messages) {
            sb.append('|').append(m.getMessageId())
                    .append(':').append(m.isRead() ? 'R' : 'U')
                    .append(':').append(m.isEdited() ? nonEmptyOrDash(m.getEditedTimestamp()) : "0")
                    .append(':').append(m.getMessageType());
            if (Message.TYPE_ROOM_REQUEST.equals(m.getMessageType()) && m.getReferenceId() != null) {
                AcademicSchedulingRequest r = fileManager.findSchedulingRequestById(m.getReferenceId());
                if (r != null) {
                    sb.append(':').append(r.getStatus()).append(':').append(nonEmptyOrDash(r.getRespondedAt()));
                }
            }
        }
        return sb.toString();
    }

    private void renderMessages(List<Message> messages, boolean scrollToBottom) {
        messagesBox.getChildren().clear();

        if (messages.isEmpty()) {
            VBox starter = new VBox(6);
            starter.setAlignment(Pos.CENTER);
            starter.setPadding(new Insets(48, 20, 48, 20));
            Label title = new Label("Start a conversation with " + selectedPartner.getName());
            title.getStyleClass().add("section-title");
            Label hint = new Label("Send a message below. Messages are saved persistently and accessible anytime.");
            hint.getStyleClass().add("muted-label");
            hint.setWrapText(true);
            starter.getChildren().addAll(title, hint);
            messagesBox.getChildren().add(starter);
            return;
        }

        String currentDateLabel = null;
        for (Message msg : messages) {
            String dateLabel = msg.getDateGroupLabel();
            if (!dateLabel.isEmpty() && !dateLabel.equals(currentDateLabel)) {
                currentDateLabel = dateLabel;
                HBox dividerRow = new HBox();
                dividerRow.setAlignment(Pos.CENTER);
                dividerRow.setPadding(new Insets(8, 0, 6, 0));
                Label pill = new Label(dateLabel);
                pill.getStyleClass().add("chat-date-divider");
                dividerRow.getChildren().add(pill);
                messagesBox.getChildren().add(dividerRow);
            }
            messagesBox.getChildren().add(createMessageBubbleRow(msg));
        }

        if (scrollToBottom) {
            Platform.runLater(() -> {
                messagesBox.applyCss();
                messagesBox.layout();
                messagesScrollPane.layout();
                messagesScrollPane.setVvalue(1.0);
            });
        }
    }

    private HBox createMessageBubbleRow(Message msg) {
        if (Message.TYPE_ROOM_REQUEST.equals(msg.getMessageType())) {
            return createRoomRequestCardRow(msg);
        }
        if (Message.TYPE_ROOM_RESPONSE.equals(msg.getMessageType())) {
            return createRoomResponseCardRow(msg);
        }
        if (Message.TYPE_ACADEMIC_ANNOUNCEMENT.equals(msg.getMessageType())) {
            return createAnnouncementCardRow(msg);
        }

        boolean isSentByMe = Objects.equals(msg.getSenderUserId(), currentUser.getUserId());
        boolean isEditingThis = isSentByMe && Objects.equals(msg.getMessageId(), editingMessageId);

        HBox row = new HBox();
        row.setFillHeight(false);
        row.setAlignment(isSentByMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        row.setPadding(new Insets(1, 0, 1, 0));

        VBox bubble = new VBox(5);
        bubble.getStyleClass().add(isSentByMe ? "msg-bubble-sent" : "msg-bubble-received");
        bubble.maxWidthProperty().bind(messagesScrollPane.widthProperty().multiply(0.68));
        bubble.setMinWidth(130);

        if (isEditingThis) {
            TextField editField = new TextField(msg.getContent());
            editField.getStyleClass().add("msg-edit-input");
            editField.setMinWidth(230);
            editField.setOnAction(e -> saveInlineEdit(msg, editField.getText()));

            Button saveBtn = UiComponentHelper.withTooltip(new Button("Save"), "Save edited message");
            saveBtn.getStyleClass().add("msg-edit-save-btn");
            saveBtn.setOnAction(e -> saveInlineEdit(msg, editField.getText()));

            Button cancelBtn = UiComponentHelper.withTooltip(new Button("Cancel"), "Cancel editing and keep original");
            cancelBtn.getStyleClass().add("msg-edit-cancel-btn");
            cancelBtn.setOnAction(e -> cancelInlineEdit());

            HBox editBtns = new HBox(8, cancelBtn, saveBtn);
            editBtns.setAlignment(Pos.CENTER_RIGHT);

            bubble.getChildren().addAll(editField, editBtns);
            Platform.runLater(() -> {
                editField.requestFocus();
                editField.positionCaret(editField.getText().length());
            });
        } else {
            HBox topLine = new HBox(6);
            topLine.setAlignment(Pos.TOP_LEFT);

            Label contentLbl = new Label(msg.getContent());
            contentLbl.setWrapText(true);
            contentLbl.getStyleClass().add(isSentByMe ? "msg-text-sent" : "msg-text-received");
            HBox.setHgrow(contentLbl, Priority.ALWAYS);
            topLine.getChildren().add(contentLbl);

            // Three-dot menu strictly on user's OWN sent messages (Edit & Delete)
            if (isSentByMe) {
                MenuItem editItem = new MenuItem("Edit");
                editItem.setOnAction(e -> beginInlineEdit(msg));
                MenuItem deleteItem = new MenuItem("Delete");
                deleteItem.setOnAction(e -> confirmAndDeleteMessage(msg));

                MenuButton menuBtn = new MenuButton("⋮", null, editItem, deleteItem);
                menuBtn.getStyleClass().add("msg-menu-btn");
                UiComponentHelper.withTooltip(menuBtn, "Message options (Edit / Delete)");
                topLine.getChildren().add(menuBtn);
            }

            HBox metaRow = new HBox(6);
            metaRow.setAlignment(isSentByMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

            String timeText = msg.getShortTime();
            if (timeText.isEmpty()) {
                timeText = msg.getDisplayTimestamp();
            }
            Label timeLbl = new Label(timeText);
            timeLbl.getStyleClass().add(isSentByMe ? "msg-meta-sent" : "msg-meta-received");
            metaRow.getChildren().add(timeLbl);

            if (msg.isEdited()) {
                Label editedLbl = new Label("•  Edited");
                editedLbl.getStyleClass().add(isSentByMe ? "msg-edited-tag" : "msg-edited-tag-received");
                String editedWhen = msg.getFormattedEditedTimestamp();
                if (!editedWhen.isEmpty()) {
                    UiComponentHelper.withTooltip(editedLbl, "Edited on " + editedWhen);
                }
                metaRow.getChildren().add(editedLbl);
            }

            if (isSentByMe) {
                Label receiptLbl = new Label(msg.isRead() ? "•  Seen" : "•  Sent");
                receiptLbl.getStyleClass().add("msg-meta-sent");
                metaRow.getChildren().add(receiptLbl);
            }

            bubble.getChildren().addAll(topLine, metaRow);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        if (isSentByMe) {
            row.getChildren().addAll(spacer, bubble);
        } else {
            row.getChildren().addAll(bubble, spacer);
        }
        return row;
    }

    public void beginInlineEdit(Message msg) {
        if (currentUser == null || msg == null) return;
        if (!Objects.equals(msg.getSenderUserId(), currentUser.getUserId())) {
            showError("Permission denied: you can only edit messages you personally sent.");
            return;
        }
        hideError();
        this.editingMessageId = msg.getMessageId();
        loadActiveConversation(false, true);
    }

    public void cancelInlineEdit() {
        hideError();
        this.editingMessageId = null;
        loadActiveConversation(false, false);
    }

    public void saveInlineEdit(Message msg, String newContent) {
        if (currentUser == null || msg == null) return;
        hideError();
        try {
            fileManager.editMessage(currentUser.getUserId(), msg.getMessageId(), newContent);
            this.editingMessageId = null;
            this.lastRenderedSignature = "";
            loadActiveConversation(false, false);
            refreshContacts();
        } catch (IllegalArgumentException | SecurityException | IllegalStateException ex) {
            showError(ex.getMessage());
        }
    }

    private void confirmAndDeleteMessage(Message msg) {
        if (currentUser == null || msg == null) return;
        if (!Objects.equals(msg.getSenderUserId(), currentUser.getUserId())) {
            showError("Permission denied: you can only delete messages you personally sent.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        LoginController.applyDialogStyle(confirm);
        confirm.setTitle("Delete Message");
        confirm.setHeaderText("Delete this message permanently?");
        confirm.setContentText("Once deleted, this message will be removed from the conversation for both participants.");
        ButtonType deleteType = new ButtonType("Delete", ButtonBar.ButtonData.OK_DONE);
        confirm.getButtonTypes().setAll(deleteType, ButtonType.CANCEL);

        Button delBtnNode = (Button) confirm.getDialogPane().lookupButton(deleteType);
        delBtnNode.getStyleClass().add("tbl-btn-delete");

        confirm.showAndWait().ifPresent(btn -> {
            if (btn == deleteType) {
                deleteMessageDirect(msg);
            }
        });
    }

    public void deleteMessageDirect(Message msg) {
        if (currentUser == null || msg == null) return;
        hideError();
        try {
            fileManager.deleteMessage(currentUser.getUserId(), msg.getMessageId());
            if (Objects.equals(msg.getMessageId(), editingMessageId)) {
                editingMessageId = null;
            }
            this.lastRenderedSignature = "";
            loadActiveConversation(false, false);
            refreshContacts();
            updateTotalUnreadIndicators();
        } catch (IllegalArgumentException | SecurityException | IllegalStateException ex) {
            showError(ex.getMessage());
        }
    }

    // ============================================================
    //  SEND MESSAGE
    // ============================================================

    @FXML
    void handleSendMessage(ActionEvent event) {
        hideError();
        if (currentUser == null || selectedPartner == null) {
            showError("Please select a conversation recipient first.");
            return;
        }
        String content = messageInputField.getText();
        if (content == null || content.trim().isEmpty()) {
            return;
        }

        try {
            fileManager.sendMessage(currentUser.getUserId(), selectedPartner.getUserId(), content);
            messageInputField.clear();
            loadActiveConversation(false, true);
            refreshContacts();
            updateTotalUnreadIndicators();
            messageInputField.requestFocus();
        } catch (IllegalArgumentException | SecurityException | IllegalStateException ex) {
            showError(ex.getMessage());
        }
    }

    // ============================================================
    //  STRUCTURED CARDS: CR ROOM VERIFICATION & ACADEMIC NOTIFICATIONS
    // ============================================================

    private HBox createRoomRequestCardRow(Message msg) {
        boolean isSentByMe = Objects.equals(msg.getSenderUserId(), currentUser.getUserId());
        AcademicSchedulingRequest req = msg.getReferenceId() != null
                ? fileManager.findSchedulingRequestById(msg.getReferenceId()) : null;

        HBox row = new HBox();
        row.setAlignment(isSentByMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        row.setPadding(new Insets(2, 0, 2, 0));

        VBox card = new VBox(10);
        card.getStyleClass().add("cr-request-card");
        card.maxWidthProperty().bind(messagesScrollPane.widthProperty().multiply(0.78));
        card.setMinWidth(320);

        // Top badge + status pill
        HBox hdr = new HBox(8);
        hdr.setAlignment(Pos.CENTER_LEFT);
        Label badge = new Label("ROOM AVAILABILITY REQUEST");
        badge.getStyleClass().add("badge-warning");
        Label title = new Label(req != null
                ? req.getPurpose() + ": " + nonEmptyOrDash(req.getTitle())
                : "Classroom Availability Check");
        title.getStyleClass().add("cr-request-title");
        title.setWrapText(true);
        HBox.setHgrow(title, Priority.ALWAYS);

        String status = req != null ? nonEmptyOrDash(req.getStatus()) : "UNKNOWN";
        String statusClass = switch (status) {
            case AcademicSchedulingRequest.STATUS_ROOM_CONFIRMED,
                 AcademicSchedulingRequest.STATUS_PUBLISHED -> "badge-success";
            case AcademicSchedulingRequest.STATUS_PENDING_ROOM_CONFIRMATION -> "badge-warning";
            case AcademicSchedulingRequest.STATUS_ROOM_UNAVAILABLE -> "badge-error";
            default -> "badge-neutral";
        };
        Label statusPill = new Label(status);
        statusPill.getStyleClass().add(statusClass);
        hdr.getChildren().addAll(badge, statusPill);

        VBox headerWrap = new VBox(4, hdr, title);

        GridPane meta = new GridPane();
        meta.setHgap(12);
        meta.setVgap(4);
        if (req != null) {
            addMetaRow(meta, 0, "Request ID:", req.getRequestId());
            addMetaRow(meta, 1, "Faculty:", req.getFacultyName());
            addMetaRow(meta, 2, "Course:", req.getCourseCode() + " — " + req.getCourseName());
            addMetaRow(meta, 3, "Section / Sem:", req.getSection() + "  •  " + req.getSemester());
            addMetaRow(meta, 4, "Date & Time:", req.getRequestedDate() + " at " + req.getRequestedTime() + " (" + req.getDuration() + ")");
            addMetaRow(meta, 5, "Room Need:", nonEmptyOrDash(req.getRoomRequirement()));
        } else {
            Label raw = new Label(msg.getContent());
            raw.setWrapText(true);
            raw.getStyleClass().add("cr-meta-val");
            meta.add(raw, 0, 0);
        }

        card.getChildren().addAll(headerWrap, meta);

        // STRICT CR AUTHORIZATION + SINGLE-RESPONSE GUARD
        boolean canCrRespond = currentUser instanceof Student
                && req != null
                && Objects.equals(currentUser.getUserId(), req.getDesignatedCrUserId())
                && fileManager.isDesignatedCrForSection(req.getSection(), currentUser.getUserId())
                && AcademicSchedulingRequest.STATUS_PENDING_ROOM_CONFIRMATION.equals(req.getStatus());

        if (canCrRespond) {
            Button foundBtn = new Button("FOUND – EXTRA CLASSROOM AVAILABLE");
            foundBtn.getStyleClass().add("btn-cr-found");
            foundBtn.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(foundBtn, Priority.ALWAYS);

            Button notFoundBtn = new Button("NOT FOUND – NO CLASSROOM AVAILABLE");
            notFoundBtn.getStyleClass().add("btn-cr-notfound");
            notFoundBtn.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(notFoundBtn, Priority.ALWAYS);

            foundBtn.setOnAction(e -> promptAndRespondToRoomRequest(req, true));
            notFoundBtn.setOnAction(e -> promptAndRespondToRoomRequest(req, false));

            HBox actions = new HBox(8, foundBtn, notFoundBtn);
            card.getChildren().add(actions);
        } else if (req != null && !AcademicSchedulingRequest.STATUS_PENDING_ROOM_CONFIRMATION.equals(req.getStatus())) {
            String resolvedWhen = req.getRespondedAt() != null ? formatDisplayDateTime(req.getRespondedAt()) : "-";
            String roomDetail = (req.getRoomAllocated() != null && !req.getRoomAllocated().isEmpty())
                    ? "  •  Room: " + req.getRoomAllocated()
                    : (req.getCrNotes() != null && !req.getCrNotes().isEmpty() ? "  •  Note: " + req.getCrNotes() : "");
            Label resolvedLbl = new Label("Responded by " + nonEmptyOrDash(req.getRespondedByName())
                    + " (" + resolvedWhen + ")" + roomDetail);
            resolvedLbl.getStyleClass().add("info-strip");
            resolvedLbl.setWrapText(true);
            card.getChildren().add(resolvedLbl);
        }

        Label timeLbl = new Label("Sent " + msg.getDisplayTimestamp());
        timeLbl.getStyleClass().add("muted-label");
        card.getChildren().add(timeLbl);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        if (isSentByMe) row.getChildren().addAll(spacer, card);
        else row.getChildren().addAll(card, spacer);
        return row;
    }

    private void promptAndRespondToRoomRequest(AcademicSchedulingRequest req, boolean roomFound) {
        Dialog<String> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle(roomFound ? "Confirm Extra Classroom Found" : "Report No Classroom Available");
        dialog.setHeaderText(req.getCourseCode() + " [" + req.getSection() + "] — "
                + req.getRequestedDate() + " at " + req.getRequestedTime());

        ButtonType confirmBtn = new ButtonType(
                roomFound ? "Confirm FOUND & Publish" : "Submit NOT FOUND",
                ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmBtn, ButtonType.CANCEL);

        VBox box = new VBox(10);
        box.setPadding(new Insets(14));
        box.setPrefWidth(440);
        Label promptLbl = new Label(roomFound
                ? "Clicking FOUND will notify " + req.getFacultyName()
                + ", automatically publish \"" + req.getTitle() + "\", and alert all section students."
                : "Clicking NOT FOUND will notify " + req.getFacultyName()
                + " to choose another date/time. No general students will be notified.");
        promptLbl.setWrapText(true);
        TextField noteField = new TextField(roomFound ? nonEmptyOrDash(req.getRoomRequirement()) : "");
        noteField.setPromptText(roomFound ? "Enter confirmed room number (e.g. AB4-502)" : "Optional reason / note for faculty");
        box.getChildren().addAll(promptLbl, new Label(roomFound ? "Confirmed Room / Note:" : "Note (Optional):"), noteField);
        dialog.getDialogPane().setContent(box);

        Button okNode = (Button) dialog.getDialogPane().lookupButton(confirmBtn);
        okNode.getStyleClass().add(roomFound ? "btn-cr-found" : "btn-cr-notfound");
        dialog.setResultConverter(btn -> btn == confirmBtn ? noteField.getText() : null);

        dialog.showAndWait().ifPresent(note -> respondToRoomRequestDirect(req.getRequestId(), roomFound, note));
    }

    /**
     * Executes CR classroom response directly through FileManager RBAC checks and refreshes UI.
     */
    public AcademicSchedulingRequest respondToRoomRequestDirect(String requestId, boolean roomFound, String crNote) {
        if (currentUser == null) throw new SecurityException("Authentication required.");
        hideError();
        try {
            AcademicSchedulingRequest updated = fileManager.respondToRoomRequest(
                    currentUser.getUserId(), requestId, roomFound, crNote);
            this.lastRenderedSignature = "";
            loadActiveConversation(true, true);
            refreshContacts();
            updateTotalUnreadIndicators();
            return updated;
        } catch (IllegalArgumentException | IllegalStateException | SecurityException ex) {
            showError(ex.getMessage());
            throw ex;
        }
    }

    private HBox createRoomResponseCardRow(Message msg) {
        boolean isSentByMe = Objects.equals(msg.getSenderUserId(), currentUser.getUserId());
        AcademicSchedulingRequest req = msg.getReferenceId() != null
                ? fileManager.findSchedulingRequestById(msg.getReferenceId()) : null;
        boolean confirmed = req != null
                && (AcademicSchedulingRequest.STATUS_ROOM_CONFIRMED.equals(req.getStatus())
                || AcademicSchedulingRequest.STATUS_PUBLISHED.equals(req.getStatus()));
        if (req == null && msg.getContent() != null && msg.getContent().contains("[ROOM CONFIRMED]")) {
            confirmed = true;
        }

        HBox row = new HBox();
        row.setAlignment(isSentByMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        row.setPadding(new Insets(2, 0, 2, 0));

        VBox card = new VBox(8);
        card.getStyleClass().add(confirmed ? "room-response-confirmed" : "room-response-unavailable");
        card.maxWidthProperty().bind(messagesScrollPane.widthProperty().multiply(0.76));
        card.setMinWidth(300);

        HBox hdr = new HBox(8);
        hdr.setAlignment(Pos.CENTER_LEFT);
        Label badge = new Label(confirmed ? "ROOM CONFIRMED" : "ROOM UNAVAILABLE");
        badge.getStyleClass().add(confirmed ? "badge-success" : "badge-error");
        Label title = new Label(req != null ? req.getPurpose() + ": " + req.getTitle() : "CR Room Verification Update");
        title.getStyleClass().add("section-title");
        title.setWrapText(true);
        hdr.getChildren().addAll(badge, title);

        Label body = new Label(msg.getContent());
        body.setWrapText(true);
        body.getStyleClass().add("cr-meta-val");

        Label timeLbl = new Label(msg.getDisplayTimestamp());
        timeLbl.getStyleClass().add("muted-label");

        card.getChildren().addAll(hdr, body, timeLbl);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        if (isSentByMe) row.getChildren().addAll(spacer, card);
        else row.getChildren().addAll(card, spacer);
        return row;
    }

    private HBox createAnnouncementCardRow(Message msg) {
        boolean isSentByMe = Objects.equals(msg.getSenderUserId(), currentUser.getUserId());
        AcademicAnnouncement ann = msg.getReferenceId() != null
                ? fileManager.findAnnouncementById(msg.getReferenceId()) : null;

        HBox row = new HBox();
        row.setAlignment(isSentByMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        row.setPadding(new Insets(2, 0, 2, 0));

        VBox card = new VBox(8);
        card.getStyleClass().add("announcement-card");
        card.maxWidthProperty().bind(messagesScrollPane.widthProperty().multiply(0.78));
        card.setMinWidth(320);

        if (ann != null) {
            populateAnnouncementCardContent(card, ann, null, false);
        } else {
            Label content = new Label(msg.getContent());
            content.setWrapText(true);
            content.getStyleClass().add("cr-meta-val");
            Label ts = new Label(msg.getDisplayTimestamp());
            ts.getStyleClass().add("muted-label");
            card.getChildren().addAll(content, ts);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        if (isSentByMe) row.getChildren().addAll(spacer, card);
        else row.getChildren().addAll(card, spacer);
        return row;
    }

    private void refreshNotificationsFeed() {
        if (currentUser == null || notificationsFeedBox == null) return;
        notificationsFeedBox.getChildren().clear();
        List<StudentNotification> notifs = fileManager.getNotificationsForUser(currentUser.getUserId());
        int unread = 0;
        for (StudentNotification n : notifs) if (!n.isRead()) unread++;
        notificationsCountLabel.setText(notifs.size() + " notification(s)  •  " + unread + " unread");

        if (notifs.isEmpty()) {
            String emptyMsg = (currentUser instanceof Student)
                    ? "Published Quizzes, Assignments, Course Announcements, and Support Ticket updates appear here."
                    : "Support Ticket replies and system alerts will appear here.";
            notificationsFeedBox.getChildren().add(UiComponentHelper.createEmptyPlaceholder(
                    "No Notifications Yet", emptyMsg));
            return;
        }

        for (StudentNotification n : notifs) {
            VBox card = NotificationDetailHelper.createNotificationCard(
                    fileManager,
                    currentUser,
                    n,
                    () -> {
                        refreshNotificationsFeed();
                        refreshContacts();
                        updateTotalUnreadIndicators();
                    },
                    openTicketCallback
            );
            notificationsFeedBox.getChildren().add(card);
        }
    }

    private void populateAnnouncementCardContent(VBox card, AcademicAnnouncement ann,
                                                 StudentNotification notifRef, boolean showReadToggle) {
        HBox hdr = new HBox(8);
        hdr.setAlignment(Pos.CENTER_LEFT);
        Label badge = new Label(nonEmptyOrDash(ann.getPurpose()));
        badge.getStyleClass().add(AcademicSchedulingRequest.PURPOSE_QUIZ.equals(ann.getPurpose()) ? "badge-info" : "badge-success");
        Label title = new Label(nonEmptyOrDash(ann.getTitle()));
        title.getStyleClass().add("announcement-title");
        title.setWrapText(true);
        HBox.setHgrow(title, Priority.ALWAYS);
        hdr.getChildren().addAll(badge, title);

        if (showReadToggle && notifRef != null) {
            Label status = new Label(notifRef.isRead() ? "Read" : "Unread");
            status.getStyleClass().add(notifRef.isRead() ? "badge-neutral" : "badge-warning");
            hdr.getChildren().add(status);
            if (!notifRef.isRead()) {
                Button markBtn = new Button("Mark Read");
                markBtn.getStyleClass().add("tbl-btn-view");
                markBtn.setOnAction(e -> {
                    fileManager.markNotificationRead(currentUser.getUserId(), notifRef.getNotificationId());
                    refreshNotificationsFeed();
                    refreshContacts();
                    updateTotalUnreadIndicators();
                });
                hdr.getChildren().add(markBtn);
            }
        }

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(3);
        addMetaRow(grid, 0, "Course:", ann.getCourseCode() + " — " + nonEmptyOrDash(ann.getCourseName()));
        addMetaRow(grid, 1, "Faculty:", nonEmptyOrDash(ann.getFacultyName()));
        addMetaRow(grid, 2, "Section / Sem:", nonEmptyOrDash(ann.getSection()) + "  •  " + nonEmptyOrDash(ann.getSemester()));
        addMetaRow(grid, 3, "Date & Time:", nonEmptyOrDash(ann.getScheduledDate()) + " at " + nonEmptyOrDash(ann.getStartTime())
                + " (" + nonEmptyOrDash(ann.getDuration()) + ")");
        addMetaRow(grid, 4, "Room:", nonEmptyOrDash(ann.getRoomInfo()));

        Label desc = new Label(nonEmptyOrDash(ann.getDescription()));
        desc.setWrapText(true);
        desc.getStyleClass().add("cr-meta-val");

        Label pubLbl = new Label("Published: " + formatDisplayDateTime(ann.getPublishedAt()));
        pubLbl.getStyleClass().add("muted-label");

        card.getChildren().addAll(hdr, grid, desc, pubLbl);
    }

    private void addMetaRow(GridPane grid, int rowIdx, String key, String val) {
        Label k = new Label(key);
        k.getStyleClass().add("cr-meta-key");
        Label v = new Label(nonEmptyOrDash(val));
        v.getStyleClass().add("cr-meta-val");
        v.setWrapText(true);
        grid.add(k, 0, rowIdx);
        grid.add(v, 1, rowIdx);
    }

    private String formatDisplayDateTime(String iso) {
        if (iso == null || iso.trim().isEmpty()) return "-";
        try {
            return LocalDateTime.parse(iso.trim())
                    .format(DateTimeFormatter.ofPattern("MMM dd, yyyy  hh:mm a"));
        } catch (Exception e) {
            return iso;
        }
    }

    // ============================================================
    //  HELPERS & FORMATTING
    // ============================================================

    private String formatPartnerShortSubtitle(User partner, List<Course> allCourses) {
        if (partner instanceof Faculty) {
            Faculty f = (Faculty) partner;
            StringBuilder sb = new StringBuilder();
            sb.append(nonEmptyOrDash(f.getDepartment())).append(" • ").append(nonEmptyOrDash(f.getDesignation()));
            if (allCourses != null && !allCourses.isEmpty()) {
                StringBuilder codes = new StringBuilder();
                for (Course c : allCourses) {
                    boolean assigned = (c.getFacultyUserId() != null && !c.getFacultyUserId().isEmpty())
                            ? Objects.equals(f.getUserId(), c.getFacultyUserId())
                            : Objects.equals(f.getFacultyId(), c.getFacultyId());
                    if (assigned) {
                        if (codes.length() > 0) codes.append(", ");
                        codes.append(c.getCourseCode());
                    }
                }
                if (codes.length() > 0) {
                    sb.append(" • ").append(codes);
                }
            }
            return sb.toString();
        } else if (partner instanceof Student) {
            Student s = (Student) partner;
            return "ID: " + nonEmptyOrDash(s.getStudentId())
                    + "  •  Sec " + nonEmptyOrDash(s.getSection());
        }
        return nonEmptyOrDash(partner.getRole());
    }

    private String formatPartnerHeaderDetails(User partner) {
        if (partner instanceof Faculty) {
            Faculty f = (Faculty) partner;
            List<Course> assigned = fileManager.getCoursesForFaculty(f.getUserId());
            StringBuilder coursesStr = new StringBuilder();
            for (Course c : assigned) {
                if (coursesStr.length() > 0) coursesStr.append(", ");
                coursesStr.append(c.getCourseCode()).append(" [").append(c.getCourseSection()).append("]");
            }
            String base = "Dept: " + nonEmptyOrDash(f.getDepartment())
                    + "  •  " + nonEmptyOrDash(f.getDesignation())
                    + "  •  ID: " + nonEmptyOrDash(f.getFacultyId());
            return coursesStr.length() > 0 ? base + "  •  Courses: " + coursesStr : base;
        } else if (partner instanceof Student) {
            Student s = (Student) partner;
            return "Student ID: " + nonEmptyOrDash(s.getStudentId())
                    + "  •  Reg No: " + nonEmptyOrDash(s.getRegistrationNumber())
                    + "  •  Section: " + nonEmptyOrDash(s.getSection())
                    + "  •  Dept: " + nonEmptyOrDash(s.getDepartment());
        }
        return nonEmptyOrDash(partner.getEmail());
    }

    private void showError(String msg) {
        msgErrorBanner.setText(msg != null ? msg : "An unexpected error occurred.");
        msgErrorBanner.setVisible(true);
        msgErrorBanner.setManaged(true);
    }

    private void hideError() {
        msgErrorBanner.setText("");
        msgErrorBanner.setVisible(false);
        msgErrorBanner.setManaged(false);
    }

    private String nonEmptyOrDash(String s) {
        return (s != null && !s.trim().isEmpty()) ? s : "-";
    }
}
