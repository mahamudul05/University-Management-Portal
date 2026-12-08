package com.diu.portal.controller;

import com.diu.portal.model.SupportTicket;
import com.diu.portal.model.TicketReply;
import com.diu.portal.model.User;
import com.diu.portal.repository.FileManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.awt.Desktop;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * SupportTicketPanelHelper — clean DIU ERP Support Ticket System UI for Student,
 * Faculty, and Admin portals with real-time conversation sync and full Light/Dark theme support.
 */
public final class SupportTicketPanelHelper {

    public static final String PROP_REFRESH_CALLBACK = "erpTicketRefreshCallback";

    private SupportTicketPanelHelper() {
    }

    // =========================================================================
    //  STUDENT / FACULTY SUPPORT TICKET PORTAL
    // =========================================================================

    public static VBox buildUserTicketPanel(FileManager fm,
                                            User caller,
                                            Map<String, Object> restoredState,
                                            String preselectTicketId,
                                            Runnable onTicketsUpdated) {
        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        // KPI Row
        Label kpiTotal = new Label("0");
        kpiTotal.getStyleClass().add("stat-value");
        Label kpiOpen = new Label("0");
        kpiOpen.getStyleClass().add("stat-value");
        kpiOpen.setStyle("-fx-text-fill: #D97706;");
        Label kpiResolved = new Label("0");
        kpiResolved.getStyleClass().add("stat-value");
        kpiResolved.setStyle("-fx-text-fill: #16A34A;");
        Label kpiUnread = new Label("0");
        kpiUnread.getStyleClass().add("stat-value");
        kpiUnread.setStyle("-fx-text-fill: #2563EB;");

        HBox kpiRow = new HBox(14,
                buildKpiCard("MY TICKETS", kpiTotal, "Submitted help requests", "stat-card-navy"),
                buildKpiCard("ACTIVE / OPEN", kpiOpen, "Open, In Progress, or Waiting", "stat-card-warning"),
                buildKpiCard("RESOLVED / CLOSED", kpiResolved, "Completed tickets", "stat-card-success"),
                buildKpiCard("UNREAD REPLIES", kpiUnread, "Admin updates awaiting review", "stat-card-blue")
        );

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        // ---- Tab 1: My Tickets & Conversation ----
        HBox splitBox = new HBox(14);
        VBox.setVgrow(splitBox, Priority.ALWAYS);
        splitBox.setPadding(new Insets(10, 0, 0, 0));

        VBox listCard = new VBox(10);
        listCard.getStyleClass().add("card");
        listCard.setPrefWidth(480);
        listCard.setMinWidth(380);
        HBox.setHgrow(listCard, Priority.SOMETIMES);

        HBox listHdr = new HBox(8);
        listHdr.setAlignment(Pos.CENTER_LEFT);
        Label listTitle = new Label("My Support Tickets");
        listTitle.getStyleClass().add("section-title");
        Region listSpacer = new Region();
        HBox.setHgrow(listSpacer, Priority.ALWAYS);
        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");
        Button newQuickBtn = new Button("+ New Ticket");
        newQuickBtn.getStyleClass().add("btn-primary");
        listHdr.getChildren().addAll(listTitle, listSpacer, refreshBtn, newQuickBtn);

        TableView<SupportTicket> ticketTable = new TableView<>();
        ticketTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        ticketTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Support Tickets Yet",
                "Click \"+ New Ticket\" to report login, notification, quiz, routine, or technical issues."));
        VBox.setVgrow(ticketTable, Priority.ALWAYS);

        TableColumn<SupportTicket, String> colId = new TableColumn<>("Ticket ID");
        colId.setPrefWidth(120);
        colId.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getTicketId())));

        TableColumn<SupportTicket, String> colSubj = new TableColumn<>("Subject & Category");
        colSubj.setPrefWidth(190);
        colSubj.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmpty(c.getValue().getSubject()) + (c.getValue().isUnreadByOwner() ? " [NEW REPLY]" : "")));

        TableColumn<SupportTicket, String> colPrio = new TableColumn<>("Priority");
        colPrio.setPrefWidth(80);
        colPrio.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getPriority())));
        colPrio.setCellFactory(col -> badgeCell(SupportTicketPanelHelper::priorityBadgeClass));

        TableColumn<SupportTicket, String> colStat = new TableColumn<>("Status");
        colStat.setPrefWidth(115);
        colStat.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getStatus())));
        colStat.setCellFactory(col -> badgeCell(SupportTicketPanelHelper::statusBadgeClass));

        ticketTable.getColumns().addAll(List.of(colId, colSubj, colPrio, colStat));
        listCard.getChildren().addAll(listHdr, ticketTable);

        // Right Conversation Card
        VBox detailCard = new VBox(12);
        detailCard.getStyleClass().add("card");
        HBox.setHgrow(detailCard, Priority.ALWAYS);

        splitBox.getChildren().addAll(listCard, detailCard);
        Tab myTicketsTab = new Tab("My Tickets & Conversation", splitBox);

        // ---- Tab 2: Submit New Support Ticket ----
        VBox formWrap = new VBox(12);
        formWrap.setPadding(new Insets(10, 0, 0, 0));
        VBox formCard = new VBox(14);
        formCard.getStyleClass().add("card");

        Label formTitle = new Label("Submit a New Support Ticket");
        formTitle.getStyleClass().add("section-title");
        Label formSub = new Label("Tickets are tracked permanently with a unique Ticket ID and routed to University Administration.");
        formSub.getStyleClass().add("section-subtitle");

        Label formFeedback = new Label();
        formFeedback.setVisible(false);
        formFeedback.setManaged(false);
        formFeedback.setWrapText(true);

        GridPane formGrid = new GridPane();
        formGrid.setHgap(14);
        formGrid.setVgap(10);

        TextField subjectField = new TextField();
        subjectField.setPromptText("Brief summary of the issue (e.g., Missing Quiz notification for CSE221)");
        subjectField.setPrefWidth(460);

        ComboBox<String> categoryCombo = new ComboBox<>(FXCollections.observableArrayList(SupportTicket.CATEGORIES));
        categoryCombo.setValue(SupportTicket.CATEGORIES.get(0));
        categoryCombo.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> priorityCombo = new ComboBox<>(FXCollections.observableArrayList(SupportTicket.PRIORITIES));
        priorityCombo.setValue(SupportTicket.PRIORITY_MEDIUM);
        priorityCombo.setMaxWidth(Double.MAX_VALUE);

        TextArea descArea = new TextArea();
        descArea.setPromptText("Describe the problem in detail (steps, course/section, dates, or error message)...");
        descArea.setPrefRowCount(5);
        descArea.setWrapText(true);

        File[] chosenFile = {null};
        Label attachLbl = new Label("No file attached");
        attachLbl.getStyleClass().add("muted-label");
        Button chooseFileBtn = new Button("Attach File (Optional)");
        chooseFileBtn.getStyleClass().add("btn-secondary");
        Button clearFileBtn = new Button("Remove");
        clearFileBtn.getStyleClass().add("tbl-btn-delete");
        clearFileBtn.setVisible(false);
        clearFileBtn.setManaged(false);
        HBox attachRow = new HBox(10, chooseFileBtn, attachLbl, clearFileBtn);
        attachRow.setAlignment(Pos.CENTER_LEFT);

        formGrid.add(reqLabel("Ticket Subject *:"), 0, 0); formGrid.add(subjectField, 1, 0);
        formGrid.add(reqLabel("Issue Category *:"), 0, 1); formGrid.add(categoryCombo, 1, 1);
        formGrid.add(reqLabel("Priority *:"), 0, 2);       formGrid.add(priorityCombo, 1, 2);
        formGrid.add(reqLabel("Description *:"), 0, 3);    formGrid.add(descArea, 1, 3);
        formGrid.add(reqLabel("Attachment:"), 0, 4);       formGrid.add(attachRow, 1, 4);

        HBox formBtns = new HBox(10);
        formBtns.setAlignment(Pos.CENTER_RIGHT);
        Button clearFormBtn = new Button("Clear");
        clearFormBtn.getStyleClass().add("btn-secondary");
        Button submitTicketBtn = new Button("Submit Support Ticket");
        submitTicketBtn.getStyleClass().add("btn-success");
        formBtns.getChildren().addAll(clearFormBtn, submitTicketBtn);

        formCard.getChildren().addAll(formTitle, formSub, new Separator(), formFeedback, formGrid, formBtns);
        formWrap.getChildren().add(formCard);
        Tab createTab = new Tab("Create Support Ticket", formWrap);

        tabs.getTabs().addAll(myTicketsTab, createTab);
        VBox tabCard = new VBox(tabs);
        tabCard.getStyleClass().add("card");
        VBox.setVgrow(tabCard, Priority.ALWAYS);

        root.getChildren().addAll(kpiRow, tabCard);

        final String[] selectedId = {preselectTicketId};
        if (selectedId[0] == null && restoredState != null && restoredState.get("selectedTicketId") instanceof String) {
            selectedId[0] = (String) restoredState.get("selectedTicketId");
        }

        final Runnable[] renderDetailRef = new Runnable[1];
        final Runnable[] reloadTableRef = new Runnable[1];

        renderDetailRef[0] = () -> {
            SupportTicket sel = ticketTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                detailCard.getChildren().setAll(UiComponentHelper.createEmptyPlaceholder(
                        "Select a Ticket",
                        "Choose any ticket from the left list to view full details, status updates, and Admin conversation."));
                return;
            }
            selectedId[0] = sel.getTicketId();
            if (sel.isUnreadByOwner()) {
                fm.markTicketViewed(caller.getUserId(), sel.getTicketId());
                sel.setUnreadByOwner(false);
                ticketTable.refresh();
                if (onTicketsUpdated != null) onTicketsUpdated.run();
            }
            populateTicketConversationPane(detailCard, fm, caller, sel, false, () -> {
                reloadTableRef[0].run();
                if (onTicketsUpdated != null) onTicketsUpdated.run();
            });
        };

        reloadTableRef[0] = () -> {
            List<SupportTicket> myTickets = fm.getTicketsForUser(caller.getUserId());
            int openCount = 0, resolvedCount = 0, unreadCount = 0;
            for (SupportTicket t : myTickets) {
                if (SupportTicket.STATUS_RESOLVED.equalsIgnoreCase(t.getStatus())
                        || SupportTicket.STATUS_CLOSED.equalsIgnoreCase(t.getStatus())) {
                    resolvedCount++;
                } else {
                    openCount++;
                }
                if (t.isUnreadByOwner()) unreadCount++;
            }
            kpiTotal.setText(String.valueOf(myTickets.size()));
            kpiOpen.setText(String.valueOf(openCount));
            kpiResolved.setText(String.valueOf(resolvedCount));
            kpiUnread.setText(String.valueOf(unreadCount));

            ticketTable.setItems(FXCollections.observableArrayList(myTickets));
            SupportTicket toSelect = null;
            if (selectedId[0] != null) {
                for (SupportTicket t : myTickets) {
                    if (Objects.equals(selectedId[0], t.getTicketId())) {
                        toSelect = t;
                        break;
                    }
                }
            }
            if (toSelect == null && !myTickets.isEmpty()) toSelect = myTickets.get(0);
            if (toSelect != null) {
                ticketTable.getSelectionModel().select(toSelect);
            }
            renderDetailRef[0].run();
        };

        ticketTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> renderDetailRef[0].run());
        refreshBtn.setOnAction(e -> reloadTableRef[0].run());
        newQuickBtn.setOnAction(e -> tabs.getSelectionModel().select(createTab));

        chooseFileBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Select Ticket Attachment");
            File picked = fc.showOpenDialog(root.getScene() != null ? root.getScene().getWindow() : null);
            if (picked != null) {
                chosenFile[0] = picked;
                attachLbl.setText(picked.getName());
                clearFileBtn.setVisible(true);
                clearFileBtn.setManaged(true);
            }
        });
        clearFileBtn.setOnAction(e -> {
            chosenFile[0] = null;
            attachLbl.setText("No file attached");
            clearFileBtn.setVisible(false);
            clearFileBtn.setManaged(false);
        });
        clearFormBtn.setOnAction(e -> {
            subjectField.clear();
            descArea.clear();
            priorityCombo.setValue(SupportTicket.PRIORITY_MEDIUM);
            categoryCombo.setValue(SupportTicket.CATEGORIES.get(0));
            clearFileBtn.fire();
            formFeedback.setVisible(false);
            formFeedback.setManaged(false);
        });
        submitTicketBtn.setOnAction(e -> {
            try {
                SupportTicket created = fm.createSupportTicket(
                        caller.getUserId(),
                        subjectField.getText(),
                        categoryCombo.getValue(),
                        descArea.getText(),
                        priorityCombo.getValue(),
                        chosenFile[0]
                );
                selectedId[0] = created.getTicketId();
                subjectField.clear();
                descArea.clear();
                clearFileBtn.fire();
                setBanner(formFeedback, true, "Ticket " + created.getTicketId()
                        + " submitted successfully! Administration has been notified.");
                reloadTableRef[0].run();
                tabs.getSelectionModel().select(myTicketsTab);
                if (onTicketsUpdated != null) onTicketsUpdated.run();
            } catch (Exception ex) {
                setBanner(formFeedback, false, ex.getMessage());
            }
        });

        if (restoredState != null) {
            if (restoredState.get("tabIndex") instanceof Number && preselectTicketId == null) {
                tabs.getSelectionModel().select(((Number) restoredState.get("tabIndex")).intValue());
            }
            if (restoredState.get("draftSubject") instanceof String) subjectField.setText((String) restoredState.get("draftSubject"));
            if (restoredState.get("draftDesc") instanceof String) descArea.setText((String) restoredState.get("draftDesc"));
        }

        reloadTableRef[0].run();

        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> st = new HashMap<>();
            st.put("tabIndex", tabs.getSelectionModel().getSelectedIndex());
            st.put("selectedTicketId", selectedId[0]);
            st.put("draftSubject", subjectField.getText());
            st.put("draftDesc", descArea.getText());
            return st;
        };
        root.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        root.getProperties().put(PROP_REFRESH_CALLBACK, reloadTableRef[0]);
        return root;
    }

    // =========================================================================
    //  ADMIN SUPPORT TICKETS DASHBOARD
    // =========================================================================

    public static VBox buildAdminTicketPanel(FileManager fm,
                                             User adminUser,
                                             Map<String, Object> restoredState,
                                             String preselectTicketId,
                                             Runnable onTicketsUpdated) {
        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        Label kpiTotal = new Label("0");
        kpiTotal.getStyleClass().add("stat-value");
        Label kpiOpen = new Label("0");
        kpiOpen.getStyleClass().add("stat-value");
        kpiOpen.setStyle("-fx-text-fill: #D97706;");
        Label kpiProgress = new Label("0");
        kpiProgress.getStyleClass().add("stat-value");
        kpiProgress.setStyle("-fx-text-fill: #2563EB;");
        Label kpiResolved = new Label("0");
        kpiResolved.getStyleClass().add("stat-value");
        kpiResolved.setStyle("-fx-text-fill: #16A34A;");
        Label kpiUnread = new Label("0");
        kpiUnread.getStyleClass().add("stat-value");
        kpiUnread.setStyle("-fx-text-fill: #DC2626;");

        HBox kpiRow = new HBox(12,
                buildKpiCard("TOTAL TICKETS", kpiTotal, "All Student & Faculty tickets", "stat-card-navy"),
                buildKpiCard("OPEN", kpiOpen, "Awaiting initial triage", "stat-card-warning"),
                buildKpiCard("IN PROGRESS / WAITING", kpiProgress, "Active support threads", "stat-card-blue"),
                buildKpiCard("RESOLVED / CLOSED", kpiResolved, "Completed tickets", "stat-card-success"),
                buildKpiCard("UNREAD BY ADMIN", kpiUnread, "New tickets or user replies", "stat-card-blue")
        );

        // Filter bar
        VBox filterCard = new VBox(10);
        filterCard.getStyleClass().add("card");
        HBox filterRow = new HBox(10);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        ComboBox<String> roleCombo = new ComboBox<>(FXCollections.observableArrayList("All Roles", "Student", "Faculty"));
        roleCombo.setValue("All Roles");

        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().add("All Statuses");
        statusCombo.getItems().addAll(SupportTicket.STATUSES);
        statusCombo.setValue("All Statuses");

        ComboBox<String> priorityCombo = new ComboBox<>();
        priorityCombo.getItems().add("All Priorities");
        priorityCombo.getItems().addAll(SupportTicket.PRIORITIES);
        priorityCombo.setValue("All Priorities");

        TextField searchField = new TextField();
        searchField.setPromptText("Search by Ticket ID, Sender Name, ID, or Subject...");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button clearBtn = new Button("Clear");
        clearBtn.getStyleClass().add("btn-secondary");
        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("btn-primary");

        filterRow.getChildren().addAll(roleCombo, statusCombo, priorityCombo, searchField, clearBtn, refreshBtn);
        filterCard.getChildren().add(filterRow);

        // Split Pane: Table + Conversation/Status Detail
        HBox splitBox = new HBox(14);
        VBox.setVgrow(splitBox, Priority.ALWAYS);

        VBox tableCard = new VBox(10);
        tableCard.getStyleClass().add("card");
        tableCard.setPrefWidth(540);
        tableCard.setMinWidth(420);
        HBox.setHgrow(tableCard, Priority.SOMETIMES);

        TableView<SupportTicket> ticketTable = new TableView<>();
        ticketTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        ticketTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Matching Support Tickets",
                "Adjust filters or wait for Student/Faculty helpdesk submissions."));
        VBox.setVgrow(ticketTable, Priority.ALWAYS);

        TableColumn<SupportTicket, String> colId = new TableColumn<>("Ticket ID");
        colId.setPrefWidth(118);
        colId.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmpty(c.getValue().getTicketId()) + (c.getValue().isUnreadByAdmin() ? " *" : "")));

        TableColumn<SupportTicket, String> colSender = new TableColumn<>("Submitted By");
        colSender.setPrefWidth(155);
        colSender.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmpty(c.getValue().getSenderName()) + " (" + nonEmpty(c.getValue().getSenderRole()) + ")"));

        TableColumn<SupportTicket, String> colSubject = new TableColumn<>("Subject");
        colSubject.setPrefWidth(155);
        colSubject.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getSubject())));

        TableColumn<SupportTicket, String> colPrio = new TableColumn<>("Priority");
        colPrio.setPrefWidth(72);
        colPrio.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getPriority())));
        colPrio.setCellFactory(col -> badgeCell(SupportTicketPanelHelper::priorityBadgeClass));

        TableColumn<SupportTicket, String> colStat = new TableColumn<>("Status");
        colStat.setPrefWidth(115);
        colStat.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getStatus())));
        colStat.setCellFactory(col -> badgeCell(SupportTicketPanelHelper::statusBadgeClass));

        ticketTable.getColumns().addAll(List.of(colId, colSender, colSubject, colPrio, colStat));
        tableCard.getChildren().add(ticketTable);

        VBox detailCard = new VBox(12);
        detailCard.getStyleClass().add("card");
        HBox.setHgrow(detailCard, Priority.ALWAYS);

        splitBox.getChildren().addAll(tableCard, detailCard);
        root.getChildren().addAll(kpiRow, filterCard, splitBox);

        final String[] selectedId = {preselectTicketId};
        if (selectedId[0] == null && restoredState != null && restoredState.get("selectedTicketId") instanceof String) {
            selectedId[0] = (String) restoredState.get("selectedTicketId");
        }
        final boolean[] suppress = {false};

        if (restoredState != null) {
            suppress[0] = true;
            try {
                if (restoredState.get("role") instanceof String) roleCombo.setValue((String) restoredState.get("role"));
                if (restoredState.get("status") instanceof String) statusCombo.setValue((String) restoredState.get("status"));
                if (restoredState.get("priority") instanceof String) priorityCombo.setValue((String) restoredState.get("priority"));
                if (restoredState.get("search") instanceof String) searchField.setText((String) restoredState.get("search"));
            } finally {
                suppress[0] = false;
            }
        }

        final Runnable[] renderDetailRef = new Runnable[1];
        final Runnable[] reloadRef = new Runnable[1];

        renderDetailRef[0] = () -> {
            SupportTicket sel = ticketTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                detailCard.getChildren().setAll(UiComponentHelper.createEmptyPlaceholder(
                        "Select a Support Ticket",
                        "Click any ticket row on the left to inspect issue details, reply, or update status."));
                return;
            }
            selectedId[0] = sel.getTicketId();
            if (sel.isUnreadByAdmin()) {
                fm.markTicketViewed(adminUser.getUserId(), sel.getTicketId());
                sel.setUnreadByAdmin(false);
                ticketTable.refresh();
                if (onTicketsUpdated != null) onTicketsUpdated.run();
            }
            populateTicketConversationPane(detailCard, fm, adminUser, sel, true, () -> {
                reloadRef[0].run();
                if (onTicketsUpdated != null) onTicketsUpdated.run();
            });
        };

        reloadRef[0] = () -> {
            List<SupportTicket> all = fm.getAllTicketsForAdmin(adminUser.getUserId(), "All Roles", "All Statuses", "All Priorities", "");
            int open = 0, progress = 0, resolved = 0, unread = 0;
            for (SupportTicket t : all) {
                if (SupportTicket.STATUS_OPEN.equalsIgnoreCase(t.getStatus())) open++;
                else if (SupportTicket.STATUS_RESOLVED.equalsIgnoreCase(t.getStatus())
                        || SupportTicket.STATUS_CLOSED.equalsIgnoreCase(t.getStatus())) resolved++;
                else progress++;
                if (t.isUnreadByAdmin()) unread++;
            }
            kpiTotal.setText(String.valueOf(all.size()));
            kpiOpen.setText(String.valueOf(open));
            kpiProgress.setText(String.valueOf(progress));
            kpiResolved.setText(String.valueOf(resolved));
            kpiUnread.setText(String.valueOf(unread));

            List<SupportTicket> filtered = fm.getAllTicketsForAdmin(
                    adminUser.getUserId(),
                    roleCombo.getValue(),
                    statusCombo.getValue(),
                    priorityCombo.getValue(),
                    searchField.getText()
            );
            ticketTable.setItems(FXCollections.observableArrayList(filtered));

            SupportTicket toSelect = null;
            if (selectedId[0] != null) {
                for (SupportTicket t : filtered) {
                    if (Objects.equals(selectedId[0], t.getTicketId())) {
                        toSelect = t;
                        break;
                    }
                }
            }
            if (toSelect == null && !filtered.isEmpty()) toSelect = filtered.get(0);
            if (toSelect != null) ticketTable.getSelectionModel().select(toSelect);
            renderDetailRef[0].run();
        };

        ticketTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> renderDetailRef[0].run());
        roleCombo.setOnAction(e -> { if (!suppress[0]) reloadRef[0].run(); });
        statusCombo.setOnAction(e -> { if (!suppress[0]) reloadRef[0].run(); });
        priorityCombo.setOnAction(e -> { if (!suppress[0]) reloadRef[0].run(); });
        searchField.textProperty().addListener((obs, o, n) -> { if (!suppress[0]) reloadRef[0].run(); });
        refreshBtn.setOnAction(e -> reloadRef[0].run());
        clearBtn.setOnAction(e -> {
            suppress[0] = true;
            try {
                roleCombo.setValue("All Roles");
                statusCombo.setValue("All Statuses");
                priorityCombo.setValue("All Priorities");
                searchField.clear();
            } finally {
                suppress[0] = false;
            }
            reloadRef[0].run();
        });

        reloadRef[0].run();

        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> st = new HashMap<>();
            st.put("role", roleCombo.getValue());
            st.put("status", statusCombo.getValue());
            st.put("priority", priorityCombo.getValue());
            st.put("search", searchField.getText());
            st.put("selectedTicketId", selectedId[0]);
            return st;
        };
        root.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        root.getProperties().put(PROP_REFRESH_CALLBACK, reloadRef[0]);
        return root;
    }

    // =========================================================================
    //  SHARED TICKET CONVERSATION & STATUS PANE
    // =========================================================================

    private static void populateTicketConversationPane(VBox container,
                                                       FileManager fm,
                                                       User viewer,
                                                       SupportTicket ticket,
                                                       boolean isAdminMode,
                                                       Runnable onActionSuccess) {
        container.getChildren().clear();

        HBox topHdr = new HBox(8);
        topHdr.setAlignment(Pos.CENTER_LEFT);
        Label idBadge = new Label(ticket.getTicketId());
        idBadge.getStyleClass().add("badge-info");
        Label prioBadge = new Label(ticket.getPriority() + " Priority");
        prioBadge.getStyleClass().add(priorityBadgeClass(ticket.getPriority()));
        Label statusBadge = new Label(ticket.getStatus());
        statusBadge.getStyleClass().add(statusBadgeClass(ticket.getStatus()));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        topHdr.getChildren().addAll(idBadge, prioBadge, statusBadge, sp);

        Label subjLbl = new Label(nonEmpty(ticket.getSubject()));
        subjLbl.getStyleClass().add("section-title");
        subjLbl.setWrapText(true);

        GridPane meta = new GridPane();
        meta.setHgap(14);
        meta.setVgap(4);
        addMetaRow(meta, 0, "Submitted By:", nonEmpty(ticket.getSenderName()) + " ("
                + nonEmpty(ticket.getSenderRole()) + " • " + nonEmpty(ticket.getSenderDisplayId()) + ")");
        addMetaRow(meta, 1, "Category / Dept:", nonEmpty(ticket.getCategory()) + "  •  Dept: " + nonEmpty(ticket.getSenderDepartment()));
        addMetaRow(meta, 2, "Submitted / Updated:", NotificationDetailHelper.formatDisplayDateTime(ticket.getCreatedAt())
                + "  •  Updated: " + NotificationDetailHelper.formatDisplayDateTime(ticket.getUpdatedAt()));
        if (ticket.getAttachmentName() != null && !ticket.getAttachmentName().isEmpty()) {
            Button openAttBtn = new Button("Attachment: " + ticket.getAttachmentName());
            openAttBtn.getStyleClass().add("tbl-btn-view");
            openAttBtn.setOnAction(e -> openStoredAttachment(ticket.getAttachmentPath()));
            Label k = new Label("Attachment:");
            k.getStyleClass().add("cr-meta-key");
            meta.add(k, 0, 3);
            meta.add(openAttBtn, 1, 3);
        }

        VBox descBox = new VBox(4);
        descBox.getStyleClass().add("info-strip");
        Label descHdr = new Label("Initial Issue Description");
        descHdr.getStyleClass().add("field-label");
        Label descTxt = new Label(nonEmpty(ticket.getDescription()));
        descTxt.setWrapText(true);
        descBox.getChildren().addAll(descHdr, descTxt);

        Label actionMsg = new Label();
        actionMsg.setVisible(false);
        actionMsg.setManaged(false);
        actionMsg.setWrapText(true);

        // Admin status bar
        HBox adminStatusBar = null;
        if (isAdminMode) {
            ComboBox<String> statusSelect = new ComboBox<>(FXCollections.observableArrayList(SupportTicket.STATUSES));
            statusSelect.setValue(ticket.getStatus());
            Button updateStatusBtn = new Button("Update Status");
            updateStatusBtn.getStyleClass().add("btn-primary");
            updateStatusBtn.setOnAction(e -> {
                try {
                    fm.updateTicketStatus(viewer.getUserId(), ticket.getTicketId(), statusSelect.getValue());
                    if (onActionSuccess != null) onActionSuccess.run();
                } catch (Exception ex) {
                    setBanner(actionMsg, false, ex.getMessage());
                }
            });
            adminStatusBar = new HBox(10, reqLabel("Change Ticket Status:"), statusSelect, updateStatusBtn);
            adminStatusBar.setAlignment(Pos.CENTER_LEFT);
            adminStatusBar.getStyleClass().add("info-strip");
        }

        // Chronological replies list
        VBox repliesBox = new VBox(8);
        repliesBox.setPadding(new Insets(4, 2, 4, 2));
        List<TicketReply> replies = fm.getTicketRepliesAuthorized(viewer.getUserId(), ticket.getTicketId());
        if (replies.isEmpty()) {
            Label noRep = new Label("No replies yet. Start or continue the conversation below.");
            noRep.getStyleClass().add("muted-label");
            repliesBox.getChildren().add(noRep);
        } else {
            for (TicketReply r : replies) {
                boolean byAdmin = "Admin".equalsIgnoreCase(r.getSenderRole());
                VBox bubble = new VBox(4);
                bubble.getStyleClass().add(byAdmin ? "ticket-reply-admin" : "ticket-reply-owner");
                HBox rHdr = new HBox(8);
                rHdr.setAlignment(Pos.CENTER_LEFT);
                Label rAuthor = new Label(nonEmpty(r.getSenderName()) + " [" + nonEmpty(r.getSenderRole()) + "]");
                rAuthor.getStyleClass().add("field-label");
                Region rSp = new Region();
                HBox.setHgrow(rSp, Priority.ALWAYS);
                Label rTime = new Label(NotificationDetailHelper.formatDisplayDateTime(r.getCreatedAt()));
                rTime.getStyleClass().add("muted-label");
                rHdr.getChildren().addAll(rAuthor, rSp, rTime);

                Label rBody = new Label(nonEmpty(r.getMessage()));
                rBody.setWrapText(true);
                bubble.getChildren().addAll(rHdr, rBody);
                if (r.getAttachmentName() != null && !r.getAttachmentName().isEmpty()) {
                    Button rAtt = new Button("Attachment: " + r.getAttachmentName());
                    rAtt.getStyleClass().add("tbl-btn-view");
                    rAtt.setOnAction(ev -> openStoredAttachment(r.getAttachmentPath()));
                    bubble.getChildren().add(rAtt);
                }
                repliesBox.getChildren().add(bubble);
            }
        }
        ScrollPane replyScroll = new ScrollPane(repliesBox);
        replyScroll.setFitToWidth(true);
        replyScroll.getStyleClass().add("edge-to-edge");
        VBox.setVgrow(replyScroll, Priority.ALWAYS);

        // Reply composer
        VBox composer = new VBox(8);
        TextArea replyInput = new TextArea();
        replyInput.setPromptText("Write a reply to " + (isAdminMode ? ticket.getSenderName() : "University Administration") + "...");
        replyInput.setPrefRowCount(3);
        replyInput.setWrapText(true);

        File[] replyAttach = {null};
        Label replyAttachLbl = new Label();
        replyAttachLbl.getStyleClass().add("muted-label");
        Button pickReplyAttBtn = new Button("Attach");
        pickReplyAttBtn.getStyleClass().add("btn-secondary");
        Button sendReplyBtn = new Button("Send Reply");
        sendReplyBtn.getStyleClass().add("btn-success");
        Region compSp = new Region();
        HBox.setHgrow(compSp, Priority.ALWAYS);
        HBox compBtns = new HBox(8, pickReplyAttBtn, replyAttachLbl, compSp, sendReplyBtn);
        compBtns.setAlignment(Pos.CENTER_LEFT);
        composer.getChildren().addAll(replyInput, compBtns);

        pickReplyAttBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Select Reply Attachment");
            File f = fc.showOpenDialog(container.getScene() != null ? container.getScene().getWindow() : null);
            if (f != null) {
                replyAttach[0] = f;
                replyAttachLbl.setText(f.getName());
            }
        });
        sendReplyBtn.setOnAction(e -> {
            try {
                fm.addTicketReply(viewer.getUserId(), ticket.getTicketId(), replyInput.getText(), replyAttach[0]);
                if (onActionSuccess != null) onActionSuccess.run();
            } catch (Exception ex) {
                setBanner(actionMsg, false, ex.getMessage());
            }
        });

        container.getChildren().addAll(topHdr, subjLbl, meta, descBox, actionMsg);
        if (adminStatusBar != null) container.getChildren().add(adminStatusBar);
        container.getChildren().addAll(new Separator(), replyScroll, composer);
    }

    private static void openStoredAttachment(String path) {
        if (path == null || path.trim().isEmpty()) return;
        File f = new File(path);
        if (!f.exists()) return;
        try {
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(f);
        } catch (Exception ignored) {
        }
    }

    private static VBox buildKpiCard(String title, Label valueLbl, String subText, String accentClass) {
        VBox card = new VBox(4);
        card.getStyleClass().addAll("stat-card", accentClass);
        HBox.setHgrow(card, Priority.ALWAYS);
        Label t = new Label(title);
        t.getStyleClass().add("stat-label");
        Label s = new Label(subText);
        s.getStyleClass().add("stat-sub");
        card.getChildren().addAll(t, valueLbl, s);
        return card;
    }

    private static TableCell<SupportTicket, String> badgeCell(java.util.function.Function<String, String> classResolver) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    setGraphic(UiComponentHelper.createStatusBadge(item, classResolver.apply(item)));
                }
            }
        };
    }

    private static String priorityBadgeClass(String p) {
        if (SupportTicket.PRIORITY_HIGH.equalsIgnoreCase(p)) return "badge-danger";
        if (SupportTicket.PRIORITY_LOW.equalsIgnoreCase(p)) return "badge-neutral";
        return "badge-warning";
    }

    private static String statusBadgeClass(String st) {
        if (SupportTicket.STATUS_OPEN.equalsIgnoreCase(st)) return "badge-warning";
        if (SupportTicket.STATUS_IN_PROGRESS.equalsIgnoreCase(st)) return "badge-info";
        if (SupportTicket.STATUS_WAITING.equalsIgnoreCase(st)) return "badge-cocr";
        if (SupportTicket.STATUS_RESOLVED.equalsIgnoreCase(st)) return "badge-success";
        return "badge-neutral";
    }

    private static void setBanner(Label lbl, boolean ok, String text) {
        lbl.getStyleClass().setAll(ok ? "hint-banner" : "error-banner");
        lbl.setText(nonEmpty(text));
        lbl.setVisible(true);
        lbl.setManaged(true);
    }

    private static Label reqLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    private static void addMetaRow(GridPane g, int r, String key, String val) {
        Label k = new Label(key);
        k.getStyleClass().add("cr-meta-key");
        Label v = new Label(val);
        v.getStyleClass().add("cr-meta-val");
        v.setWrapText(true);
        g.add(k, 0, r);
        g.add(v, 1, r);
    }

    private static String nonEmpty(String s) {
        return (s != null && !s.trim().isEmpty()) ? s.trim() : "-";
    }
}
