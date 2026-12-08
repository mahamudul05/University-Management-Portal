package com.diu.portal.controller;

import com.diu.portal.model.*;
import com.diu.portal.repository.FileManager;
import com.diu.portal.repository.RoutineFileParser;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.awt.Desktop;
import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.Supplier;

/**
 * RoutinePanelHelper — builds the Admin Faculty Routine Management workspace,
 * Faculty Class Routine & Monthly Calendar view, and Faculty Smart Quiz/Assignment Scheduling workspace.
 * Uses pure CSS style classes so Light and Dark Mode apply consistently across all controls.
 */
public final class RoutinePanelHelper {

    public static final String PROP_REFRESH_CALLBACK = "erpRoutineRefreshCallback";

    private RoutinePanelHelper() {
    }

    // =========================================================================
    //  ADMIN PORTAL: SEMESTER-WISE FACULTY ROUTINE MANAGEMENT
    // =========================================================================

    public static VBox buildAdminRoutineView(FileManager fm, User adminUser, Map<String, Object> restoredState) {
        VBox masterTabContent = MasterRoutinePanelHelper.buildMasterRoutineWorkspace(fm, adminUser, restoredState);
        VBox legacyTabContent = buildLegacyIndividualRoutineView(fm, adminUser, restoredState);

        TabPane adminTabs = new TabPane();
        adminTabs.getStyleClass().add("erp-tab-pane");
        adminTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(adminTabs, Priority.ALWAYS);

        Tab masterTab = new Tab("Master Routine Upload & Auto-Sections", masterTabContent);
        Tab courseTab = new Tab("Course-Specific Routines & Date Overrides", legacyTabContent);
        adminTabs.getTabs().addAll(masterTab, courseTab);

        if (restoredState != null && restoredState.get("adminRoutineTab") instanceof Number) {
            int idx = ((Number) restoredState.get("adminRoutineTab")).intValue();
            if (idx >= 0 && idx < adminTabs.getTabs().size()) {
                adminTabs.getSelectionModel().select(idx);
            }
        }

        VBox wrapper = new VBox(adminTabs);
        VBox.setVgrow(wrapper, Priority.ALWAYS);

        @SuppressWarnings("unchecked")
        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> st = new HashMap<>();
            st.put("adminRoutineTab", adminTabs.getSelectionModel().getSelectedIndex());
            Object ex1 = masterTabContent.getProperties().get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
            if (ex1 instanceof Supplier<?>) st.putAll(((Supplier<Map<String, Object>>) ex1).get());
            Object ex2 = legacyTabContent.getProperties().get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
            if (ex2 instanceof Supplier<?>) st.putAll(((Supplier<Map<String, Object>>) ex2).get());
            return st;
        };
        Runnable refreshAll = () -> {
            Object r1 = masterTabContent.getProperties().get(PROP_REFRESH_CALLBACK);
            if (r1 instanceof Runnable) ((Runnable) r1).run();
            Object r2 = legacyTabContent.getProperties().get(PROP_REFRESH_CALLBACK);
            if (r2 instanceof Runnable) ((Runnable) r2).run();
        };
        wrapper.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        wrapper.getProperties().put(PROP_REFRESH_CALLBACK, refreshAll);
        return wrapper;
    }

    private static VBox buildLegacyIndividualRoutineView(FileManager fm, User adminUser, Map<String, Object> restoredState) {
        VBox root = new VBox(16);
        VBox.setVgrow(root, Priority.ALWAYS);

        // ---- 1. Upload / Create Routine Card ----
        VBox uploadCard = new VBox(12);
        uploadCard.getStyleClass().add("card");

        HBox uploadHdr = new HBox(10);
        uploadHdr.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(2);
        Label cardTitle = new Label("Upload Semester-Wise Faculty Routine");
        cardTitle.getStyleClass().add("section-title");
        Label cardSub = new Label("Attach PDF, Excel, Image, or CSV/TXT schedules and verify exact class dates/days, times, and rooms.");
        cardSub.getStyleClass().add("section-subtitle");
        titleBox.getChildren().addAll(cardTitle, cardSub);
        uploadHdr.getChildren().add(titleBox);

        List<Course> courses = fm.loadCourses();
        List<Faculty> faculties = fm.loadFaculty();

        ComboBox<Course> courseCombo = new ComboBox<>(FXCollections.observableArrayList(courses));
        courseCombo.setPromptText("Select Course *");
        courseCombo.setPrefWidth(250);
        configureCourseComboCell(courseCombo);

        ComboBox<Faculty> facultyCombo = new ComboBox<>(FXCollections.observableArrayList(faculties));
        facultyCombo.setPromptText("Select Faculty *");
        facultyCombo.setPrefWidth(220);
        configureFacultyComboCell(facultyCombo);

        TextField deptField = new TextField("CSE");
        deptField.setPromptText("Dept (e.g. CSE)");
        deptField.getStyleClass().add("erp-input");
        deptField.setPrefWidth(100);

        TextField semField = new TextField("Spring 2026");
        semField.setPromptText("Semester (e.g. Spring 2026) *");
        semField.getStyleClass().add("erp-input");
        semField.setPrefWidth(145);

        TextField secField = new TextField("69_N");
        secField.setPromptText("Section (e.g. 69_N) *");
        secField.getStyleClass().add("erp-input");
        secField.setPrefWidth(100);

        TextField notesField = new TextField();
        notesField.setPromptText("Notes (optional)");
        notesField.getStyleClass().add("erp-input");
        HBox.setHgrow(notesField, Priority.ALWAYS);

        courseCombo.setOnAction(e -> {
            Course sel = courseCombo.getValue();
            if (sel != null) {
                secField.setText(sel.getCourseSection());
                Faculty assigned = fm.findFacultyForCourse(sel);
                if (assigned != null) {
                    for (Faculty f : facultyCombo.getItems()) {
                        if (Objects.equals(f.getUserId(), assigned.getUserId())) {
                            facultyCombo.setValue(f);
                            break;
                        }
                    }
                    if (assigned.getDepartment() != null && !assigned.getDepartment().isEmpty()) {
                        deptField.setText(assigned.getDepartment());
                    }
                }
            }
        });
        if (!courses.isEmpty()) {
            courseCombo.setValue(courses.get(0));
            courseCombo.fireEvent(new javafx.event.ActionEvent());
        } else if (!faculties.isEmpty()) {
            facultyCombo.setValue(faculties.get(0));
        }

        HBox row1 = new HBox(10,
                labeledField("Course *", courseCombo),
                labeledField("Faculty *", facultyCombo),
                labeledField("Department", deptField),
                labeledField("Semester *", semField),
                labeledField("Section *", secField),
                labeledField("Notes", notesField));
        row1.setAlignment(Pos.BOTTOM_LEFT);

        // Optional file + quick initial schedule slot row
        final File[] chosenFile = {null};
        Button pickFileBtn = new Button("Choose Routine File (PDF / Excel / Image / CSV)");
        pickFileBtn.getStyleClass().add("btn-secondary");
        Label chosenFileLbl = new Label("No file chosen (upload file or verify slots directly)");
        chosenFileLbl.getStyleClass().add("muted-label");

        pickFileBtn.setOnAction(e -> {
            FileChooser fc = createRoutineFileChooser();
            File f = fc.showOpenDialog(root.getScene() != null ? root.getScene().getWindow() : null);
            if (f != null) {
                chosenFile[0] = f;
                String ft = RoutineFileParser.detectFileType(f.getName());
                chosenFileLbl.setText(f.getName() + "  [" + (ft.isEmpty() ? "UNSUPPORTED" : ft) + "]");
            }
        });

        ComboBox<String> initDayCombo = new ComboBox<>(FXCollections.observableArrayList(
                "(Verify Slots Below)", "SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"));
        initDayCombo.setValue("(Verify Slots Below)");
        initDayCombo.setPrefWidth(160);

        TextField initStartField = new TextField("08:30 AM");
        initStartField.setPromptText("Start Time");
        initStartField.getStyleClass().add("erp-input");
        initStartField.setPrefWidth(100);

        TextField initEndField = new TextField("10:00 AM");
        initEndField.setPromptText("End Time");
        initEndField.getStyleClass().add("erp-input");
        initEndField.setPrefWidth(100);

        TextField initRoomField = new TextField();
        initRoomField.setPromptText("Room (e.g. AB4-502)");
        initRoomField.getStyleClass().add("erp-input");
        initRoomField.setPrefWidth(130);

        Button uploadBtn = new Button("Upload & Save Routine");
        uploadBtn.getStyleClass().add("btn-primary");

        HBox row2 = new HBox(10,
                pickFileBtn,
                chosenFileLbl,
                new Region(),
                labeledField("Quick Class Day (Optional)", initDayCombo),
                labeledField("Start", initStartField),
                labeledField("End", initEndField),
                labeledField("Room", initRoomField),
                uploadBtn);
        row2.setAlignment(Pos.BOTTOM_LEFT);
        HBox.setHgrow(row2.getChildren().get(2), Priority.ALWAYS);

        Label feedbackLbl = new Label();
        feedbackLbl.setVisible(false);
        feedbackLbl.setManaged(false);
        feedbackLbl.setWrapText(true);
        feedbackLbl.setMaxWidth(Double.MAX_VALUE);

        uploadCard.getChildren().addAll(uploadHdr, row1, row2, feedbackLbl);

        // ---- 2. Routines List & Selected Routine Slots Verification ----
        VBox routinesCard = new VBox(10);
        routinesCard.getStyleClass().add("card");
        VBox.setVgrow(routinesCard, Priority.ALWAYS);

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        Label listTitle = new Label("Uploaded Faculty Routines");
        listTitle.getStyleClass().add("section-title");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        ComboBox<String> semFilterCombo = new ComboBox<>();
        semFilterCombo.setPrefWidth(160);
        TextField searchField = new TextField();
        searchField.setPromptText("Search course, faculty, section, filename...");
        searchField.getStyleClass().add("erp-input");
        searchField.setPrefWidth(250);
        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");
        filterBar.getChildren().addAll(listTitle, sp, semFilterCombo, searchField, refreshBtn);

        TableView<FacultyRoutine> routineTable = new TableView<>();
        routineTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        routineTable.setPrefHeight(225);
        routineTable.setMinHeight(180);
        routineTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Faculty Routines Uploaded Yet",
                "Upload a semester routine above to manage schedules and enable regular class date checks."));

        TableColumn<FacultyRoutine, String> colSem = new TableColumn<>("Semester");
        colSem.setPrefWidth(105);
        colSem.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getSemester())));

        TableColumn<FacultyRoutine, String> colDeptSec = new TableColumn<>("Dept / Sec");
        colDeptSec.setPrefWidth(95);
        colDeptSec.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmpty(c.getValue().getDepartment()) + " • " + nonEmpty(c.getValue().getSection())));

        TableColumn<FacultyRoutine, String> colCourse = new TableColumn<>("Course");
        colCourse.setPrefWidth(185);
        colCourse.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCourseCode() + " — " + nonEmpty(c.getValue().getCourseName())));

        TableColumn<FacultyRoutine, String> colFaculty = new TableColumn<>("Faculty");
        colFaculty.setPrefWidth(155);
        colFaculty.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getFacultyName())));

        TableColumn<FacultyRoutine, String> colFile = new TableColumn<>("Routine File");
        colFile.setPrefWidth(155);
        colFile.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmpty(c.getValue().getSourceFileName()) + " [" + nonEmpty(c.getValue().getSourceFileType()) + "]"));

        TableColumn<FacultyRoutine, FacultyRoutine> colStatus = new TableColumn<>("Schedule Status");
        colStatus.setPrefWidth(150);
        colStatus.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue()));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(FacultyRoutine item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                int slotCount = fm.getRoutineSlotsForRoutine(item.getRoutineId()).size();
                String st = item.getExtractionStatus();
                String cls = FacultyRoutine.STATUS_VERIFIED.equals(st) ? "badge-success"
                        : (FacultyRoutine.STATUS_EXTRACTED.equals(st) ? "badge-info" : "badge-warning");
                String label = FacultyRoutine.STATUS_NEEDS_VERIFICATION.equals(st) && slotCount == 0
                        ? "NEEDS VERIFICATION"
                        : st + " (" + slotCount + " slot" + (slotCount == 1 ? "" : "s") + ")";
                setGraphic(UiComponentHelper.createStatusBadge(label, cls));
            }
        });

        TableColumn<FacultyRoutine, Void> colActions = new TableColumn<>("Actions");
        colActions.setPrefWidth(215);

        routineTable.getColumns().addAll(List.of(colSem, colDeptSec, colCourse, colFaculty, colFile, colStatus, colActions));

        // ---- 3. Verified Schedule Slots Panel for Selected Routine ----
        VBox slotSection = new VBox(10);
        slotSection.getStyleClass().add("card-compact");

        Label slotTitleLbl = new Label("Class Schedule Verification & Slots (Select a routine above)");
        slotTitleLbl.getStyleClass().add("section-title");
        Label slotHintBanner = new Label("");
        slotHintBanner.setVisible(false);
        slotHintBanner.setManaged(false);
        slotHintBanner.setWrapText(true);
        slotHintBanner.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> slotTypeCombo = new ComboBox<>(FXCollections.observableArrayList("Weekly Day", "Exact Date"));
        slotTypeCombo.setValue("Weekly Day");
        slotTypeCombo.setPrefWidth(120);

        ComboBox<DayOfWeek> dayCombo = new ComboBox<>(FXCollections.observableArrayList(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY));
        dayCombo.setValue(DayOfWeek.SUNDAY);
        dayCombo.setPrefWidth(135);

        DatePicker specificDatePicker = new DatePicker(LocalDate.now());
        specificDatePicker.setPrefWidth(135);
        specificDatePicker.setVisible(false);
        specificDatePicker.setManaged(false);

        slotTypeCombo.setOnAction(e -> {
            boolean exact = "Exact Date".equals(slotTypeCombo.getValue());
            dayCombo.setVisible(!exact);
            dayCombo.setManaged(!exact);
            specificDatePicker.setVisible(exact);
            specificDatePicker.setManaged(exact);
        });

        TextField sStartField = new TextField("08:30 AM");
        sStartField.getStyleClass().add("erp-input");
        sStartField.setPrefWidth(95);
        TextField sEndField = new TextField("10:00 AM");
        sEndField.getStyleClass().add("erp-input");
        sEndField.setPrefWidth(95);
        TextField sRoomField = new TextField();
        sRoomField.setPromptText("Room *");
        sRoomField.getStyleClass().add("erp-input");
        sRoomField.setPrefWidth(115);

        DatePicker effFromPicker = new DatePicker();
        effFromPicker.setPromptText("From (opt)");
        effFromPicker.setPrefWidth(125);
        DatePicker effToPicker = new DatePicker();
        effToPicker.setPromptText("To (opt)");
        effToPicker.setPrefWidth(125);

        Button addSlotBtn = new Button("+ Add Verified Slot");
        addSlotBtn.getStyleClass().add("btn-success");
        addSlotBtn.setDisable(true);

        HBox slotFormRow = new HBox(8,
                labeledField("Pattern", slotTypeCombo),
                labeledField("Day / Date", new StackPane(dayCombo, specificDatePicker)),
                labeledField("Start Time", sStartField),
                labeledField("End Time", sEndField),
                labeledField("Room *", sRoomField),
                labeledField("Effective From", effFromPicker),
                labeledField("Effective To", effToPicker),
                addSlotBtn);
        slotFormRow.setAlignment(Pos.BOTTOM_LEFT);

        TableView<RoutineClassSlot> slotTable = new TableView<>();
        slotTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        slotTable.setPrefHeight(175);
        slotTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Verified Schedule Slots",
                "Select a routine above and add actual weekly or date-specific class schedule slots."));

        TableColumn<RoutineClassSlot, String> scDay = new TableColumn<>("Day / Date");
        scDay.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getScheduleDisplayLabel()));
        TableColumn<RoutineClassSlot, String> scTime = new TableColumn<>("Class Time");
        scTime.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimeRangeDisplay()));
        TableColumn<RoutineClassSlot, String> scRoom = new TableColumn<>("Room");
        scRoom.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getRoom())));
        TableColumn<RoutineClassSlot, String> scRange = new TableColumn<>("Effective Window");
        scRange.setCellValueFactory(c -> {
            String f = nonEmpty(c.getValue().getEffectiveFrom());
            String t = nonEmpty(c.getValue().getEffectiveTo());
            String txt = (f.equals("-") && t.equals("-")) ? "Entire Semester" : (f + " → " + t);
            return new SimpleStringProperty(txt);
        });
        TableColumn<RoutineClassSlot, Void> scActions = new TableColumn<>("Action");
        scActions.setPrefWidth(130);

        slotTable.getColumns().addAll(List.of(scDay, scTime, scRoom, scRange, scActions));
        slotSection.getChildren().addAll(slotTitleLbl, slotHintBanner, slotFormRow, slotTable);

        routinesCard.getChildren().addAll(filterBar, routineTable, slotSection);
        root.getChildren().addAll(uploadCard, routinesCard);

        final boolean[] suppress = {false};

        Runnable refreshSlotsForSelection = () -> {
            FacultyRoutine selected = routineTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                slotTitleLbl.setText("Class Schedule Verification & Slots (Select a routine above)");
                slotHintBanner.setVisible(false);
                slotHintBanner.setManaged(false);
                addSlotBtn.setDisable(true);
                slotTable.setItems(FXCollections.observableArrayList());
                return;
            }
            FacultyRoutine fresh = fm.findRoutineById(selected.getRoutineId());
            if (fresh != null) selected = fresh;
            addSlotBtn.setDisable(false);
            slotTitleLbl.setText("Verified Class Slots — " + selected.getCourseCode()
                    + " [" + selected.getSection() + "] • " + selected.getSemester());
            List<RoutineClassSlot> slots = fm.getRoutineSlotsForRoutine(selected.getRoutineId());
            slotTable.setItems(FXCollections.observableArrayList(slots));

            if (slots.isEmpty() || FacultyRoutine.STATUS_NEEDS_VERIFICATION.equals(selected.getExtractionStatus())) {
                slotHintBanner.getStyleClass().setAll("warning-banner");
                slotHintBanner.setText("Verification Required: File \"" + selected.getSourceFileName()
                        + "\" (" + selected.getSourceFileType() + ") requires admin verification of exact class day(s), times, and rooms. "
                        + "Smart scheduling will NOT assume class dates until verified slots exist.");
                slotHintBanner.setVisible(true);
                slotHintBanner.setManaged(true);
            } else {
                slotHintBanner.getStyleClass().setAll("hint-banner");
                slotHintBanner.setText("Verified Routine Active: " + slots.size()
                        + " confirmed class slot(s) configured for " + selected.getCourseCode() + " [" + selected.getSection() + "].");
                slotHintBanner.setVisible(true);
                slotHintBanner.setManaged(true);
            }
        };

        Runnable reloadRoutines = () -> {
            List<FacultyRoutine> all = fm.loadRoutines();
            Set<String> sems = new TreeSet<>();
            for (FacultyRoutine r : all) {
                if (r.getSemester() != null && !r.getSemester().trim().isEmpty()) {
                    sems.add(r.getSemester().trim());
                }
            }
            String prevSem = semFilterCombo.getValue();
            suppress[0] = true;
            try {
                semFilterCombo.getItems().setAll("All Semesters");
                semFilterCombo.getItems().addAll(sems);
                semFilterCombo.setValue(prevSem != null && semFilterCombo.getItems().contains(prevSem)
                        ? prevSem : "All Semesters");
            } finally {
                suppress[0] = false;
            }

            String semFilter = semFilterCombo.getValue();
            String kw = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
            List<FacultyRoutine> filtered = new ArrayList<>();
            for (FacultyRoutine r : all) {
                if (semFilter != null && !"All Semesters".equals(semFilter)
                        && !semFilter.equalsIgnoreCase(nonEmpty(r.getSemester()))) {
                    continue;
                }
                if (!kw.isEmpty()) {
                    String blob = (r.getCourseCode() + " " + r.getCourseName() + " " + r.getFacultyName()
                            + " " + r.getSection() + " " + r.getSemester() + " " + r.getSourceFileName()).toLowerCase();
                    if (!blob.contains(kw)) continue;
                }
                filtered.add(r);
            }

            String selectedId = routineTable.getSelectionModel().getSelectedItem() != null
                    ? routineTable.getSelectionModel().getSelectedItem().getRoutineId() : null;
            routineTable.setItems(FXCollections.observableArrayList(filtered));
            if (selectedId != null) {
                for (FacultyRoutine r : filtered) {
                    if (Objects.equals(r.getRoutineId(), selectedId)) {
                        routineTable.getSelectionModel().select(r);
                        break;
                    }
                }
            } else if (!filtered.isEmpty()) {
                routineTable.getSelectionModel().select(0);
            }
            refreshSlotsForSelection.run();
        };

        // Configure routine row actions (Open, Replace/Edit, Delete)
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button openBtn = UiComponentHelper.withTooltip(new Button("Open"), "Open uploaded routine file");
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Replace"), "Update routine details or replace uploaded file");
            private final Button delBtn = UiComponentHelper.withTooltip(new Button("Delete"), "Delete outdated routine with confirmation");
            private final HBox box = new HBox(5, openBtn, editBtn, delBtn);
            {
                openBtn.getStyleClass().add("tbl-btn-view");
                editBtn.getStyleClass().add("tbl-btn-edit");
                delBtn.getStyleClass().add("tbl-btn-delete");
                openBtn.setOnAction(e -> {
                    FacultyRoutine r = getTableView().getItems().get(getIndex());
                    openRoutineAttachment(r);
                });
                editBtn.setOnAction(e -> {
                    FacultyRoutine r = getTableView().getItems().get(getIndex());
                    showReplaceRoutineDialog(fm, r, () -> {
                        reloadRoutines.run();
                        setFeedbackBanner(feedbackLbl, true, "Updated routine for " + r.getCourseCode() + " [" + r.getSection() + "].");
                    });
                });
                delBtn.setOnAction(e -> {
                    FacultyRoutine r = getTableView().getItems().get(getIndex());
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                            "Delete routine for " + r.getCourseCode() + " [" + r.getSection() + "] (" + r.getSemester() + ")?\n"
                                    + "All associated schedule slots will also be removed.",
                            ButtonType.YES, ButtonType.NO);
                    LoginController.applyDialogStyle(confirm);
                    confirm.setTitle("Confirm Routine Deletion");
                    confirm.showAndWait().ifPresent(btn -> {
                        if (btn == ButtonType.YES) {
                            fm.deleteRoutineSafely(r.getRoutineId());
                            reloadRoutines.run();
                            setFeedbackBanner(feedbackLbl, true, "Deleted outdated routine " + r.getRoutineId() + ".");
                        }
                    });
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        scActions.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Edit schedule slot");
            private final Button remBtn = UiComponentHelper.withTooltip(new Button("Remove"), "Remove class slot");
            private final HBox box = new HBox(5, editBtn, remBtn);
            {
                editBtn.getStyleClass().add("tbl-btn-edit");
                remBtn.getStyleClass().add("tbl-btn-delete");
                editBtn.setOnAction(e -> {
                    RoutineClassSlot sl = getTableView().getItems().get(getIndex());
                    showEditSlotDialog(fm, sl, reloadRoutines);
                });
                remBtn.setOnAction(e -> {
                    RoutineClassSlot sl = getTableView().getItems().get(getIndex());
                    fm.deleteRoutineSlot(sl.getSlotId());
                    reloadRoutines.run();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        uploadBtn.setOnAction(e -> {
            try {
                Course c = courseCombo.getValue();
                Faculty f = facultyCombo.getValue();
                if (c == null || f == null) {
                    throw new IllegalArgumentException("Please select both a Course and Faculty member.");
                }
                List<RoutineClassSlot> initSlots = new ArrayList<>();
                String dayChoice = initDayCombo.getValue();
                if (dayChoice != null && !dayChoice.startsWith("(")) {
                    DayOfWeek dow = RoutineFileParser.parseDayOfWeek(dayChoice);
                    if (dow != null) {
                        String rm = initRoomField.getText() != null && !initRoomField.getText().trim().isEmpty()
                                ? initRoomField.getText().trim() : "TBD";
                        initSlots.add(new RoutineClassSlot(null, null, c.getCourseId(), c.getCourseCode(),
                                f.getUserId(), semField.getText(), secField.getText(),
                                dow, "", "", "", initStartField.getText(), initEndField.getText(), rm, true));
                    }
                }
                FacultyRoutine created = fm.uploadOrCreateRoutine(
                        adminUser != null ? adminUser.getUserId() : "ADMIN",
                        deptField.getText(), semField.getText(), secField.getText(),
                        c.getCourseId(), f.getUserId(), chosenFile[0], notesField.getText(), initSlots);

                chosenFile[0] = null;
                chosenFileLbl.setText("No file chosen (upload file or verify slots directly)");
                notesField.clear();
                initDayCombo.setValue("(Verify Slots Below)");
                initRoomField.clear();

                reloadRoutines.run();
                for (FacultyRoutine r : routineTable.getItems()) {
                    if (Objects.equals(r.getRoutineId(), created.getRoutineId())) {
                        routineTable.getSelectionModel().select(r);
                        break;
                    }
                }
                refreshSlotsForSelection.run();
                setFeedbackBanner(feedbackLbl, true,
                        "Routine saved (" + created.getRoutineId() + ") — status: " + created.getExtractionStatus() + ".");
            } catch (Exception ex) {
                setFeedbackBanner(feedbackLbl, false, ex.getMessage());
            }
        });

        addSlotBtn.setOnAction(e -> {
            FacultyRoutine selected = routineTable.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            try {
                boolean exact = "Exact Date".equals(slotTypeCombo.getValue());
                DayOfWeek dow = exact ? null : dayCombo.getValue();
                String specDate = exact && specificDatePicker.getValue() != null
                        ? specificDatePicker.getValue().toString() : "";
                String effFrom = effFromPicker.getValue() != null ? effFromPicker.getValue().toString() : "";
                String effTo = effToPicker.getValue() != null ? effToPicker.getValue().toString() : "";
                fm.addVerifiedRoutineSlot(selected.getRoutineId(), dow, specDate, effFrom, effTo,
                        sStartField.getText(), sEndField.getText(), sRoomField.getText());
                sRoomField.clear();
                reloadRoutines.run();
                setFeedbackBanner(feedbackLbl, true, "Verified class schedule slot added to " + selected.getCourseCode() + ".");
            } catch (Exception ex) {
                setFeedbackBanner(feedbackLbl, false, ex.getMessage());
            }
        });

        routineTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> refreshSlotsForSelection.run());
        semFilterCombo.setOnAction(e -> { if (!suppress[0]) reloadRoutines.run(); });
        searchField.textProperty().addListener((obs, o, n) -> { if (!suppress[0]) reloadRoutines.run(); });
        refreshBtn.setOnAction(e -> reloadRoutines.run());

        // Restore saved NavigationManager state if returning via Back
        if (restoredState != null) {
            suppress[0] = true;
            try {
                if (restoredState.get("search") instanceof String) {
                    searchField.setText((String) restoredState.get("search"));
                }
            } finally {
                suppress[0] = false;
            }
        }
        reloadRoutines.run();
        if (restoredState != null) {
            if (restoredState.get("semFilter") instanceof String) {
                String sf = (String) restoredState.get("semFilter");
                if (semFilterCombo.getItems().contains(sf)) {
                    semFilterCombo.setValue(sf);
                }
            }
            if (restoredState.get("selectedRoutineId") instanceof String) {
                String rid = (String) restoredState.get("selectedRoutineId");
                for (FacultyRoutine r : routineTable.getItems()) {
                    if (Objects.equals(r.getRoutineId(), rid)) {
                        routineTable.getSelectionModel().select(r);
                        break;
                    }
                }
            }
        }

        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> st = new HashMap<>();
            st.put("search", searchField.getText());
            st.put("semFilter", semFilterCombo.getValue());
            FacultyRoutine sel = routineTable.getSelectionModel().getSelectedItem();
            if (sel != null) st.put("selectedRoutineId", sel.getRoutineId());
            return st;
        };
        root.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        root.getProperties().put(PROP_REFRESH_CALLBACK, reloadRoutines);
        return root;
    }

    // =========================================================================
    //  FACULTY PORTAL: ASSIGNED ROUTINE, WEEKLY SLOTS & MONTHLY CALENDAR
    // =========================================================================

    public static VBox buildFacultyRoutineView(FileManager fm, Faculty faculty, Map<String, Object> restoredState) {
        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        // Top Filter & Mode Controls
        HBox controlBar = new HBox(10);
        controlBar.setAlignment(Pos.CENTER_LEFT);
        controlBar.getStyleClass().add("card-compact");

        Label semLbl = new Label("Semester:");
        semLbl.getStyleClass().add("field-label");
        ComboBox<String> semCombo = new ComboBox<>();
        semCombo.setPrefWidth(165);

        ToggleGroup modeGroup = new ToggleGroup();
        Button btnWeekly = new Button("Weekly & Routines");
        Button btnCalendar = new Button("Monthly Calendar");
        btnWeekly.getStyleClass().add("filter-pill-active");
        btnCalendar.getStyleClass().add("filter-pill");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Label kpiSummary = new Label();
        kpiSummary.getStyleClass().add("badge-info");

        Label upcomingStrip = new Label("Loading assigned courses & upcoming teaching classes...");
        upcomingStrip.getStyleClass().add("info-strip");
        upcomingStrip.setWrapText(true);
        upcomingStrip.setMaxWidth(Double.MAX_VALUE);

        controlBar.getChildren().addAll(semLbl, semCombo, btnWeekly, btnCalendar, sp, kpiSummary);

        StackPane viewStack = new StackPane();
        VBox.setVgrow(viewStack, Priority.ALWAYS);

        // ---- Mode A: Weekly Slots & Uploaded Routine Files ----
        VBox weeklyPane = new VBox(12);
        weeklyPane.getChildren().add(upcomingStrip);
        VBox routinesCard = new VBox(8);
        routinesCard.getStyleClass().add("card-compact");
        Label rTitle = new Label("My Assigned Semester Routines");
        rTitle.getStyleClass().add("section-title");
        TableView<FacultyRoutine> routineTable = new TableView<>();
        routineTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        routineTable.setPrefHeight(165);
        routineTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Routines Uploaded Yet",
                "Ask the Administrator to upload and verify your semester class routine."));

        TableColumn<FacultyRoutine, String> rSem = new TableColumn<>("Semester");
        rSem.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getSemester())));
        TableColumn<FacultyRoutine, String> rCourse = new TableColumn<>("Course");
        rCourse.setPrefWidth(210);
        rCourse.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode() + " — " + nonEmpty(c.getValue().getCourseName())));
        TableColumn<FacultyRoutine, String> rSec = new TableColumn<>("Section");
        rSec.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getSection())));
        TableColumn<FacultyRoutine, String> rFile = new TableColumn<>("Routine File");
        rFile.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getSourceFileName()) + " [" + nonEmpty(c.getValue().getSourceFileType()) + "]"));
        TableColumn<FacultyRoutine, String> rStat = new TableColumn<>("Status");
        rStat.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getExtractionStatus())));
        TableColumn<FacultyRoutine, Void> rAct = new TableColumn<>("File");
        rAct.setPrefWidth(80);
        rAct.setCellFactory(col -> new TableCell<>() {
            private final Button openBtn = new Button("Open");
            {
                openBtn.getStyleClass().add("tbl-btn-view");
                openBtn.setOnAction(e -> openRoutineAttachment(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : openBtn);
            }
        });
        routineTable.getColumns().addAll(List.of(rSem, rCourse, rSec, rFile, rStat, rAct));
        routinesCard.getChildren().addAll(rTitle, routineTable);

        VBox slotsCard = new VBox(8);
        slotsCard.getStyleClass().add("card");
        VBox.setVgrow(slotsCard, Priority.ALWAYS);
        Label sTitle = new Label("Weekly & Date-Specific Class Schedule");
        sTitle.getStyleClass().add("section-title");
        TableView<RoutineClassSlot> slotTable = new TableView<>();
        slotTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(slotTable, Priority.ALWAYS);
        slotTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Verified Class Slots Found",
                "Verified weekly schedule entries from your uploaded routines will appear here."));

        TableColumn<RoutineClassSlot, String> sDay = new TableColumn<>("Day / Date");
        sDay.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getScheduleDisplayLabel()));
        TableColumn<RoutineClassSlot, String> sCourse = new TableColumn<>("Course");
        sCourse.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getCourseCode())));
        TableColumn<RoutineClassSlot, String> sSec = new TableColumn<>("Batch / Section");
        sSec.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getDisplayBatchSection())));
        TableColumn<RoutineClassSlot, String> sSem = new TableColumn<>("Semester");
        sSem.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getSemester())));
        TableColumn<RoutineClassSlot, String> sTime = new TableColumn<>("Class Time");
        sTime.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimeRangeDisplay()));
        TableColumn<RoutineClassSlot, String> sRoom = new TableColumn<>("Room");
        sRoom.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getRoom())));
        slotTable.getColumns().addAll(List.of(sDay, sCourse, sSec, sSem, sTime, sRoom));
        slotsCard.getChildren().addAll(sTitle, slotTable);

        weeklyPane.getChildren().addAll(routinesCard, slotsCard);

        // ---- Mode B: Interactive Monthly Calendar ----
        HBox calendarPane = new HBox(14);
        calendarPane.setVisible(false);
        calendarPane.setManaged(false);

        VBox monthBox = new VBox(10);
        monthBox.getStyleClass().add("card");
        HBox.setHgrow(monthBox, Priority.ALWAYS);

        Button prevMonthBtn = new Button("< Prev");
        prevMonthBtn.getStyleClass().add("btn-secondary");
        Button todayBtn = new Button("Today");
        todayBtn.getStyleClass().add("btn-secondary");
        Button nextMonthBtn = new Button("Next >");
        nextMonthBtn.getStyleClass().add("btn-secondary");
        Label monthTitleLbl = new Label();
        monthTitleLbl.getStyleClass().add("section-title");
        Region mSp1 = new Region();
        HBox.setHgrow(mSp1, Priority.ALWAYS);
        Region mSp2 = new Region();
        HBox.setHgrow(mSp2, Priority.ALWAYS);
        HBox monthNav = new HBox(8, prevMonthBtn, todayBtn, mSp1, monthTitleLbl, mSp2, nextMonthBtn);
        monthNav.setAlignment(Pos.CENTER_LEFT);

        GridPane calendarGrid = new GridPane();
        calendarGrid.setHgap(6);
        calendarGrid.setVgap(6);
        VBox.setVgrow(calendarGrid, Priority.ALWAYS);
        for (int c = 0; c < 7; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 7.0);
            calendarGrid.getColumnConstraints().add(cc);
        }

        monthBox.getChildren().addAll(monthNav, calendarGrid);

        VBox dayInspector = new VBox(10);
        dayInspector.getStyleClass().add("card");
        dayInspector.setPrefWidth(320);
        dayInspector.setMinWidth(285);
        Label dayInspectorTitle = new Label("Selected Date Schedule");
        dayInspectorTitle.getStyleClass().add("section-title");
        Label dayInspectorSub = new Label("Click any date cell to inspect classes & assessments.");
        dayInspectorSub.getStyleClass().add("muted-label");
        dayInspectorSub.setWrapText(true);
        VBox dayItemsBox = new VBox(8);
        ScrollPane dayScroll = new ScrollPane(dayItemsBox);
        dayScroll.setFitToWidth(true);
        dayScroll.getStyleClass().add("erp-scroll");
        VBox.setVgrow(dayScroll, Priority.ALWAYS);
        dayInspector.getChildren().addAll(dayInspectorTitle, dayInspectorSub, new Separator(), dayScroll);

        calendarPane.getChildren().addAll(monthBox, dayInspector);
        viewStack.getChildren().addAll(weeklyPane, calendarPane);
        root.getChildren().addAll(controlBar, viewStack);

        final YearMonth[] activeMonth = {YearMonth.now()};
        final LocalDate[] selectedDate = {LocalDate.now()};
        final String[] viewMode = {"WEEKLY"};
        final boolean[] suppress = {false};

        Runnable renderDayDetails = () -> {
            LocalDate d = selectedDate[0];
            dayInspectorTitle.setText(d.format(DateTimeFormatter.ofPattern("EEE, MMM dd, yyyy")));
            dayItemsBox.getChildren().clear();

            String semFilter = semCombo.getValue();
            List<RoutineClassSlot> slots = fm.getRoutineSlotsForFaculty(faculty.getUserId(), semFilter);
            List<RoutineClassSlot> matchingClasses = new ArrayList<>();
            for (RoutineClassSlot s : slots) {
                if (s.matchesDate(d)) matchingClasses.add(s);
            }

            List<AcademicAnnouncement> dayAnns = new ArrayList<>();
            for (AcademicAnnouncement ann : fm.getAnnouncementsForFaculty(faculty.getUserId())) {
                if (Objects.equals(d.toString(), ann.getScheduledDate())) {
                    dayAnns.add(ann);
                }
            }

            if (matchingClasses.isEmpty() && dayAnns.isEmpty()) {
                Label empty = new Label("No regular class or published quiz/assignment scheduled on this date in uploaded routines.");
                empty.getStyleClass().add("muted-label");
                empty.setWrapText(true);
                dayItemsBox.getChildren().add(empty);
                dayInspectorSub.setText("Non-class date — Quizzes/Assignments here require CR room availability confirmation.");
                return;
            }

            dayInspectorSub.setText(matchingClasses.size() + " regular class(es)  •  " + dayAnns.size() + " published event(s)");

            for (RoutineClassSlot s : matchingClasses) {
                VBox card = new VBox(3);
                card.getStyleClass().add("card-compact");
                Label t = new Label(s.getCourseCode() + " [" + s.getSection() + "] — Regular Class");
                t.getStyleClass().add("field-label");
                Label m = new Label("Semester: " + nonEmpty(s.getSemester())
                        + "\nTime: " + s.getTimeRangeDisplay()
                        + "\nRoom: " + nonEmpty(s.getRoom()));
                m.getStyleClass().add("muted-label");
                m.setWrapText(true);
                card.getChildren().addAll(t, m);
                dayItemsBox.getChildren().add(card);
            }
            for (AcademicAnnouncement ann : dayAnns) {
                VBox card = new VBox(3);
                card.getStyleClass().add("announcement-card");
                Label t = new Label(ann.getPurpose() + ": " + ann.getTitle());
                t.getStyleClass().add("announcement-title");
                Label m = new Label(ann.getCourseCode() + " [" + ann.getSection() + "] • "
                        + ann.getStartTime() + " (" + ann.getDuration() + ") • Room: " + ann.getRoomInfo());
                m.getStyleClass().add("muted-label");
                m.setWrapText(true);
                card.getChildren().addAll(t, m);
                dayItemsBox.getChildren().add(card);
            }
        };

        Runnable renderCalendar = () -> {
            YearMonth ym = activeMonth[0];
            monthTitleLbl.setText(ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + ym.getYear());
            calendarGrid.getChildren().clear();
            calendarGrid.getRowConstraints().clear();

            String[] headers = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            for (int col = 0; col < 7; col++) {
                Label hdr = new Label(headers[col]);
                hdr.getStyleClass().add("calendar-header-cell");
                hdr.setMaxWidth(Double.MAX_VALUE);
                calendarGrid.add(hdr, col, 0);
            }

            List<RoutineClassSlot> slots = fm.getRoutineSlotsForFaculty(faculty.getUserId(), semCombo.getValue());
            List<AcademicAnnouncement> anns = fm.getAnnouncementsForFaculty(faculty.getUserId());

            LocalDate firstOfMonth = ym.atDay(1);
            int offset = firstOfMonth.getDayOfWeek().getValue() % 7; // Sunday = 0
            LocalDate gridStart = firstOfMonth.minusDays(offset);

            for (int row = 1; row <= 6; row++) {
                RowConstraints rc = new RowConstraints();
                rc.setVgrow(Priority.ALWAYS);
                rc.setMinHeight(72);
                calendarGrid.getRowConstraints().add(rc);
                for (int col = 0; col < 7; col++) {
                    LocalDate cellDate = gridStart.plusDays((row - 1) * 7L + col);
                    boolean inMonth = cellDate.getMonth() == ym.getMonth();

                    List<RoutineClassSlot> dayClasses = new ArrayList<>();
                    for (RoutineClassSlot s : slots) {
                        if (s.matchesDate(cellDate)) dayClasses.add(s);
                    }
                    long dayEvents = anns.stream().filter(a -> Objects.equals(cellDate.toString(), a.getScheduledDate())).count();

                    VBox cell = new VBox(3);
                    cell.getStyleClass().add("calendar-day-cell");
                    if (!inMonth) cell.getStyleClass().add("calendar-day-muted");
                    else if (!dayClasses.isEmpty()) cell.getStyleClass().add("calendar-day-regular");
                    if (cellDate.equals(selectedDate[0])) cell.getStyleClass().add("calendar-day-selected");
                    cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

                    Label dayNum = new Label(String.valueOf(cellDate.getDayOfMonth()));
                    dayNum.getStyleClass().add("calendar-day-num");
                    cell.getChildren().add(dayNum);

                    for (int i = 0; i < Math.min(2, dayClasses.size()); i++) {
                        RoutineClassSlot sc = dayClasses.get(i);
                        Label pill = new Label(sc.getCourseCode() + " [" + sc.getSection() + "]");
                        pill.getStyleClass().add("calendar-pill-class");
                        pill.setMaxWidth(Double.MAX_VALUE);
                        cell.getChildren().add(pill);
                    }
                    if (dayClasses.size() > 2) {
                        Label more = new Label("+" + (dayClasses.size() - 2) + " class");
                        more.getStyleClass().add("muted-label");
                        cell.getChildren().add(more);
                    }
                    if (dayEvents > 0) {
                        Label qPill = new Label(dayEvents + " Scheduled");
                        qPill.getStyleClass().add("calendar-pill-quiz");
                        qPill.setMaxWidth(Double.MAX_VALUE);
                        cell.getChildren().add(qPill);
                    }

                    final LocalDate clickedDate = cellDate;
                    cell.setOnMouseClicked(e -> {
                        selectedDate[0] = clickedDate;
                        if (clickedDate.getMonth() != ym.getMonth()) {
                            activeMonth[0] = YearMonth.from(clickedDate);
                        }
                        renderDayDetails.run();
                        // Re-highlight cleanly without infinite recursion
                        for (Node node : calendarGrid.getChildren()) {
                            if (node instanceof VBox) node.getStyleClass().remove("calendar-day-selected");
                        }
                        cell.getStyleClass().add("calendar-day-selected");
                    });
                    calendarGrid.add(cell, col, row);
                }
            }
            renderDayDetails.run();
        };

        Runnable refreshData = () -> {
            List<FacultyRoutine> myRoutines = fm.getRoutinesForFaculty(faculty.getUserId());
            Set<String> sems = new TreeSet<>();
            for (FacultyRoutine r : myRoutines) {
                if (r.getSemester() != null && !r.getSemester().trim().isEmpty()) {
                    sems.add(r.getSemester().trim());
                }
            }
            String prev = semCombo.getValue();
            suppress[0] = true;
            try {
                semCombo.getItems().setAll("All Semesters");
                semCombo.getItems().addAll(sems);
                semCombo.setValue(prev != null && semCombo.getItems().contains(prev) ? prev : "All Semesters");
            } finally {
                suppress[0] = false;
            }

            String semFilter = semCombo.getValue();
            List<FacultyRoutine> filteredRoutines = new ArrayList<>();
            for (FacultyRoutine r : myRoutines) {
                if ("All Semesters".equals(semFilter) || semFilter.equalsIgnoreCase(nonEmpty(r.getSemester()))) {
                    filteredRoutines.add(r);
                }
            }
            routineTable.setItems(FXCollections.observableArrayList(filteredRoutines));

            List<RoutineClassSlot> mySlots = fm.getPublishedRoutineSlotsForFaculty(
                    faculty.getUserId(), faculty.getUserId(), semFilter);
            mySlots.sort(Comparator.comparing(RoutineClassSlot::getScheduleDisplayLabel)
                    .thenComparing(RoutineClassSlot::getTimeRangeDisplay));
            slotTable.setItems(FXCollections.observableArrayList(mySlots));

            Set<String> facCourses = new LinkedHashSet<>();
            Set<String> facSections = new LinkedHashSet<>();
            for (RoutineClassSlot sl : mySlots) {
                if (sl.getCourseCode() != null && !sl.getCourseCode().isEmpty()) facCourses.add(sl.getCourseCode());
                if (!sl.getDisplayBatchSection().isEmpty()) facSections.add(sl.getDisplayBatchSection());
            }
            List<MasterRoutinePanelHelper.UpcomingClassItem> nextClasses =
                    MasterRoutinePanelHelper.collectUpcomingClasses(mySlots, LocalDate.now(), java.time.LocalTime.now(), 3);
            if (mySlots.isEmpty()) {
                upcomingStrip.setText("No published Master or Course routine classes assigned to your account yet.");
            } else {
                StringBuilder ub = new StringBuilder();
                ub.append("Assigned Courses: ").append(String.join(", ", facCourses))
                        .append("   |   Sections: ").append(String.join(", ", facSections));
                if (!nextClasses.isEmpty()) {
                    ub.append("\nNext Upcoming: ");
                    List<String> upParts = new ArrayList<>();
                    for (MasterRoutinePanelHelper.UpcomingClassItem it : nextClasses) {
                        String st = MasterRoutinePanelHelper.classifySlotLiveStatus(it.slot, LocalDate.now(), java.time.LocalTime.now());
                        String tag = "ONGOING".equals(st) ? "[ONGOING NOW] " : "";
                        upParts.add(tag + it.slot.getCourseCode() + " [" + it.slot.getDisplayBatchSection() + "] on "
                                + it.date.getDayOfWeek().name().substring(0, 3) + " " + it.slot.getTimeRangeDisplay()
                                + " (Room " + nonEmpty(it.slot.getRoom()) + ")");
                    }
                    ub.append(String.join("  •  ", upParts));
                }
                upcomingStrip.setText(ub.toString());
            }

            kpiSummary.setText(filteredRoutines.size() + " Routine(s)  •  " + mySlots.size() + " Teaching Slot(s)");
            renderCalendar.run();
        };

        Runnable switchMode = () -> {
            boolean cal = "CALENDAR".equals(viewMode[0]);
            weeklyPane.setVisible(!cal);
            weeklyPane.setManaged(!cal);
            calendarPane.setVisible(cal);
            calendarPane.setManaged(cal);
            btnWeekly.getStyleClass().setAll(cal ? "filter-pill" : "filter-pill-active");
            btnCalendar.getStyleClass().setAll(cal ? "filter-pill-active" : "filter-pill");
        };

        btnWeekly.setOnAction(e -> { viewMode[0] = "WEEKLY"; switchMode.run(); });
        btnCalendar.setOnAction(e -> { viewMode[0] = "CALENDAR"; switchMode.run(); renderCalendar.run(); });
        prevMonthBtn.setOnAction(e -> { activeMonth[0] = activeMonth[0].minusMonths(1); renderCalendar.run(); });
        nextMonthBtn.setOnAction(e -> { activeMonth[0] = activeMonth[0].plusMonths(1); renderCalendar.run(); });
        todayBtn.setOnAction(e -> {
            LocalDate now = LocalDate.now();
            activeMonth[0] = YearMonth.from(now);
            selectedDate[0] = now;
            renderCalendar.run();
        });
        semCombo.setOnAction(e -> { if (!suppress[0]) refreshData.run(); });

        if (restoredState != null) {
            if (restoredState.get("viewMode") instanceof String) {
                viewMode[0] = (String) restoredState.get("viewMode");
            }
            if (restoredState.get("yearMonth") instanceof YearMonth) {
                activeMonth[0] = (YearMonth) restoredState.get("yearMonth");
            }
            if (restoredState.get("selectedDate") instanceof LocalDate) {
                selectedDate[0] = (LocalDate) restoredState.get("selectedDate");
            }
        }
        refreshData.run();
        if (restoredState != null && restoredState.get("semFilter") instanceof String) {
            String sf = (String) restoredState.get("semFilter");
            if (semCombo.getItems().contains(sf)) semCombo.setValue(sf);
        }
        switchMode.run();

        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> st = new HashMap<>();
            st.put("semFilter", semCombo.getValue());
            st.put("viewMode", viewMode[0]);
            st.put("yearMonth", activeMonth[0]);
            st.put("selectedDate", selectedDate[0]);
            return st;
        };
        root.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        root.getProperties().put(PROP_REFRESH_CALLBACK, refreshData);
        return root;
    }

    // =========================================================================
    //  FACULTY PORTAL: MODULE 2 SMART QUIZ & ASSIGNMENT SCHEDULING
    // =========================================================================

    public static VBox buildFacultySchedulingView(FileManager fm, Faculty faculty, Map<String, Object> restoredState) {
        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        // ---- 1. Smart Scheduler Composer Card ----
        VBox composerCard = new VBox(12);
        composerCard.getStyleClass().add("card");

        Label cTitle = new Label("Smart Quiz, Assignment & Academic Announcement Scheduler");
        cTitle.getStyleClass().add("section-title");
        Label cSub = new Label("Automatically checks semester routines: Regular class dates publish to students immediately; other dates route to the Section CR for classroom verification.");
        cSub.getStyleClass().add("section-subtitle");
        cSub.setWrapText(true);

        List<Course> assignedCourses = fm.getCoursesForFaculty(faculty.getUserId());
        ComboBox<Course> courseCombo = new ComboBox<>(FXCollections.observableArrayList(assignedCourses));
        courseCombo.setPrefWidth(260);
        configureCourseComboCell(courseCombo);

        ComboBox<String> sectionCombo = new ComboBox<>();
        sectionCombo.setPrefWidth(115);

        TextField semField = new TextField("Spring 2026");
        semField.getStyleClass().add("erp-input");
        semField.setPrefWidth(135);

        ComboBox<String> purposeCombo = new ComboBox<>(FXCollections.observableArrayList(
                AcademicSchedulingRequest.PURPOSE_QUIZ,
                AcademicSchedulingRequest.PURPOSE_ASSIGNMENT,
                AcademicSchedulingRequest.PURPOSE_ANNOUNCEMENT));
        purposeCombo.setValue(AcademicSchedulingRequest.PURPOSE_QUIZ);
        purposeCombo.setPrefWidth(155);

        TextField titleField = new TextField();
        titleField.setPromptText("e.g. Quiz 1 — OOP Inheritance & Polymorphism *");
        titleField.getStyleClass().add("erp-input");
        HBox.setHgrow(titleField, Priority.ALWAYS);

        DatePicker datePicker = new DatePicker(LocalDate.now());
        datePicker.setPrefWidth(140);

        TextField startTimeField = new TextField("10:00 AM");
        startTimeField.getStyleClass().add("erp-input");
        startTimeField.setPrefWidth(105);

        TextField durationField = new TextField("45 minutes");
        durationField.getStyleClass().add("erp-input");
        durationField.setPrefWidth(115);

        TextField roomReqField = new TextField("Standard classroom (50 seats)");
        roomReqField.getStyleClass().add("erp-input");
        HBox.setHgrow(roomReqField, Priority.ALWAYS);

        TextArea descArea = new TextArea();
        descArea.setPromptText("Full instructions, syllabus chapters, submission guidelines, etc. *");
        descArea.setPrefRowCount(3);
        descArea.setWrapText(true);

        HBox row1 = new HBox(10,
                labeledField("Course *", courseCombo),
                labeledField("Section *", sectionCombo),
                labeledField("Semester *", semField),
                labeledField("Type *", purposeCombo),
                labeledField("Title *", titleField));
        row1.setAlignment(Pos.BOTTOM_LEFT);

        HBox row2 = new HBox(10,
                labeledField("Target Date *", datePicker),
                labeledField("Start Time *", startTimeField),
                labeledField("Duration *", durationField),
                labeledField("Room Requirement", roomReqField));
        row2.setAlignment(Pos.BOTTOM_LEFT);

        // Live routine status indicator + submit action
        Label routineCheckBanner = new Label();
        routineCheckBanner.setWrapText(true);
        routineCheckBanner.setMaxWidth(Double.MAX_VALUE);

        Button submitBtn = new Button("Check Routine & Submit");
        submitBtn.getStyleClass().add("btn-primary");
        Button clearBtn = new Button("Clear Form");
        clearBtn.getStyleClass().add("btn-secondary");

        HBox submitRow = new HBox(10, routineCheckBanner, clearBtn, submitBtn);
        submitRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(routineCheckBanner, Priority.ALWAYS);

        Label actionStatusLbl = new Label();
        actionStatusLbl.setVisible(false);
        actionStatusLbl.setManaged(false);
        actionStatusLbl.setWrapText(true);
        actionStatusLbl.setMaxWidth(Double.MAX_VALUE);

        composerCard.getChildren().addAll(
                new VBox(2, cTitle, cSub), row1, row2,
                labeledField("Full Description & Instructions *", descArea),
                submitRow, actionStatusLbl);

        // ---- 2. TabPane: Requests History & Published Announcements ----
        TabPane tabs = new TabPane();
        tabs.getStyleClass().add("erp-tab-pane");
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        // Tab 1: Scheduling Requests Table
        TableView<AcademicSchedulingRequest> reqTable = new TableView<>();
        reqTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        reqTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Scheduling Requests Yet",
                "Use the form above to schedule a Quiz, Assignment, or Announcement."));

        TableColumn<AcademicSchedulingRequest, String> rqIdCol = new TableColumn<>("Req ID");
        rqIdCol.setPrefWidth(105);
        rqIdCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getRequestId())));

        TableColumn<AcademicSchedulingRequest, String> rqTitleCol = new TableColumn<>("Purpose & Title");
        rqTitleCol.setPrefWidth(210);
        rqTitleCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPurpose() + ": " + nonEmpty(c.getValue().getTitle())));

        TableColumn<AcademicSchedulingRequest, String> rqCourseSecCol = new TableColumn<>("Course / Sec");
        rqCourseSecCol.setPrefWidth(120);
        rqCourseSecCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCourseCode() + " [" + c.getValue().getSection() + "]"));

        TableColumn<AcademicSchedulingRequest, String> rqWhenCol = new TableColumn<>("Date & Time");
        rqWhenCol.setPrefWidth(155);
        rqWhenCol.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmpty(c.getValue().getRequestedDate()) + " • " + nonEmpty(c.getValue().getRequestedTime())));

        TableColumn<AcademicSchedulingRequest, String> rqCrCol = new TableColumn<>("CR / Room");
        rqCrCol.setPrefWidth(155);
        rqCrCol.setCellValueFactory(c -> {
            AcademicSchedulingRequest r = c.getValue();
            if (r.isRegularClassDate()) {
                return new SimpleStringProperty("Regular Class (" + nonEmpty(r.getRoomAllocated()) + ")");
            }
            return new SimpleStringProperty(nonEmpty(r.getDesignatedCrName())
                    + (r.getRoomAllocated() != null && !r.getRoomAllocated().isEmpty() ? " • " + r.getRoomAllocated() : ""));
        });

        TableColumn<AcademicSchedulingRequest, AcademicSchedulingRequest> rqStatusCol = new TableColumn<>("Status");
        rqStatusCol.setPrefWidth(175);
        rqStatusCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue()));
        rqStatusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(AcademicSchedulingRequest r, boolean empty) {
                super.updateItem(r, empty);
                if (empty || r == null) {
                    setGraphic(null);
                    return;
                }
                String st = nonEmpty(r.getStatus());
                String cls = switch (st) {
                    case AcademicSchedulingRequest.STATUS_PUBLISHED,
                         AcademicSchedulingRequest.STATUS_ROOM_CONFIRMED -> "badge-success";
                    case AcademicSchedulingRequest.STATUS_PENDING_ROOM_CONFIRMATION -> "badge-warning";
                    case AcademicSchedulingRequest.STATUS_ROOM_UNAVAILABLE -> "badge-error";
                    default -> "badge-neutral";
                };
                setGraphic(UiComponentHelper.createStatusBadge(st, cls));
            }
        });

        TableColumn<AcademicSchedulingRequest, Void> rqActCol = new TableColumn<>("Actions");
        rqActCol.setPrefWidth(175);

        reqTable.getColumns().addAll(List.of(rqIdCol, rqTitleCol, rqCourseSecCol, rqWhenCol, rqCrCol, rqStatusCol, rqActCol));
        VBox reqTabBox = new VBox(8, reqTable);
        reqTabBox.setPadding(new Insets(10, 0, 0, 0));
        VBox.setVgrow(reqTable, Priority.ALWAYS);
        Tab reqTab = new Tab("Scheduling Requests & CR Room Status", reqTabBox);

        // Tab 2: Published Announcements Table
        TableView<AcademicAnnouncement> annTable = new TableView<>();
        annTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        annTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Published Announcements Yet",
                "Published Quizzes and Assignments appear here once confirmed and sent to students."));

        TableColumn<AcademicAnnouncement, String> anType = new TableColumn<>("Type");
        anType.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getPurpose())));
        TableColumn<AcademicAnnouncement, String> anTitle = new TableColumn<>("Title");
        anTitle.setPrefWidth(210);
        anTitle.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getTitle())));
        TableColumn<AcademicAnnouncement, String> anCourse = new TableColumn<>("Course / Section");
        anCourse.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCourseCode() + " [" + c.getValue().getSection() + "]"));
        TableColumn<AcademicAnnouncement, String> anSem = new TableColumn<>("Semester");
        anSem.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getSemester())));
        TableColumn<AcademicAnnouncement, String> anWhen = new TableColumn<>("Date & Time");
        anWhen.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getScheduledDate() + " • " + c.getValue().getStartTime() + " (" + c.getValue().getDuration() + ")"));
        TableColumn<AcademicAnnouncement, String> anRoom = new TableColumn<>("Room");
        anRoom.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getRoomInfo())));

        annTable.getColumns().addAll(List.of(anType, anTitle, anCourse, anSem, anWhen, anRoom));
        VBox annTabBox = new VBox(8, annTable);
        annTabBox.setPadding(new Insets(10, 0, 0, 0));
        VBox.setVgrow(annTable, Priority.ALWAYS);
        Tab annTab = new Tab("Published Announcements", annTabBox);

        tabs.getTabs().addAll(reqTab, annTab);
        VBox tabCard = new VBox(tabs);
        tabCard.getStyleClass().add("card");
        VBox.setVgrow(tabCard, Priority.ALWAYS);

        root.getChildren().addAll(composerCard, tabCard);

        final boolean[] suppress = {false};

        Runnable evaluateRoutineStatus = () -> {
            Course selCourse = courseCombo.getValue();
            String sec = sectionCombo.getValue();
            String sem = semField.getText();
            LocalDate d = datePicker.getValue();
            if (selCourse == null || sec == null || sec.isEmpty() || d == null) {
                routineCheckBanner.getStyleClass().setAll("info-strip");
                routineCheckBanner.setText("Select Course, Section, and Date to check the uploaded semester routine.");
                submitBtn.setText("Check Routine & Submit");
                submitBtn.getStyleClass().setAll("btn-primary");
                return;
            }
            List<RoutineClassSlot> matches = fm.findRegularClassSlots(
                    selCourse.getCourseId(), faculty.getUserId(), sec, sem, d);
            int secCount = fm.getStudentsForCourseAndSection(selCourse.getCourseId(), sec).size();

            if (!matches.isEmpty()) {
                RoutineClassSlot match = matches.get(0);
                routineCheckBanner.getStyleClass().setAll("hint-banner");
                routineCheckBanner.setText("REGULAR CLASS DATE (" + d + "): Matches uploaded routine slot "
                        + match.getScheduleDisplayLabel() + " " + match.getTimeRangeDisplay()
                        + " in Room " + nonEmpty(match.getRoom()) + ". Publishing immediately notifies "
                        + secCount + " enrolled student(s) in section " + sec + " (no CR approval required).");
                submitBtn.setText("Publish Directly & Notify Students");
                submitBtn.getStyleClass().setAll("btn-success");
            } else {
                Student cr = fm.getDesignatedCrStudent(sec, selCourse.getCourseId());
                if (cr != null) {
                    routineCheckBanner.getStyleClass().setAll("warning-banner");
                    routineCheckBanner.setText("NON-CLASS DATE (" + d + "): Not a regular class in uploaded routine. "
                            + "Will save PENDING_ROOM_CONFIRMATION and notify ONLY Section CR "
                            + cr.getName() + " (" + cr.getStudentId() + "). General students will NOT be notified.");
                    submitBtn.setText("Send Room Request to CR");
                    submitBtn.getStyleClass().setAll("btn-primary");
                } else {
                    routineCheckBanner.getStyleClass().setAll("error-banner");
                    routineCheckBanner.setText("NON-CLASS DATE (" + d + ") & NO CR DESIGNATED: Assign a Section CR for section "
                            + sec + " in Enrolled Students before requesting an extra classroom.");
                    submitBtn.setText("Send Room Request to CR");
                    submitBtn.getStyleClass().setAll("btn-primary");
                }
            }
        };

        Runnable populateSectionsForCourse = () -> {
            Course sel = courseCombo.getValue();
            if (sel == null) {
                sectionCombo.getItems().clear();
                return;
            }
            Set<String> secs = fm.getAssignedSectionsForFacultyCourse(faculty.getUserId(), sel);
            String prevSec = sectionCombo.getValue();
            suppress[0] = true;
            try {
                sectionCombo.getItems().setAll(secs);
                if (prevSec != null && secs.contains(prevSec)) {
                    sectionCombo.setValue(prevSec);
                } else if (!secs.isEmpty()) {
                    sectionCombo.setValue(secs.iterator().next());
                }
                for (RoutineClassSlot sl : fm.getPublishedRoutineSlotsForFaculty(faculty.getUserId(), faculty.getUserId(), "All Semesters")) {
                    if ((Objects.equals(sel.getCourseId(), sl.getCourseId()) || sel.getCourseCode().equalsIgnoreCase(sl.getCourseCode()))
                            && sl.getSemester() != null && !sl.getSemester().trim().isEmpty()) {
                        semField.setText(sl.getSemester().trim());
                        break;
                    }
                }
            } finally {
                suppress[0] = false;
            }
            evaluateRoutineStatus.run();
        };

        Runnable refreshTables = () -> {
            reqTable.setItems(FXCollections.observableArrayList(fm.getSchedulingRequestsForFaculty(faculty.getUserId())));
            annTable.setItems(FXCollections.observableArrayList(fm.getAnnouncementsForFaculty(faculty.getUserId())));
            evaluateRoutineStatus.run();
        };

        rqActCol.setCellFactory(col -> new TableCell<>() {
            private final Button reschedBtn = UiComponentHelper.withTooltip(new Button("New Date"), "Select another date/time and submit a new room request");
            private final Button histBtn = UiComponentHelper.withTooltip(new Button("Audit"), "View complete request status and CR response audit trail");
            private final Button cancelBtn = UiComponentHelper.withTooltip(new Button("Cancel"), "Cancel pending CR room request");
            private final HBox box = new HBox(4);
            {
                reschedBtn.getStyleClass().add("tbl-btn-edit");
                histBtn.getStyleClass().add("tbl-btn-view");
                cancelBtn.getStyleClass().add("tbl-btn-delete");

                reschedBtn.setOnAction(e -> {
                    AcademicSchedulingRequest r = getTableView().getItems().get(getIndex());
                    for (Course c : courseCombo.getItems()) {
                        if (Objects.equals(c.getCourseId(), r.getCourseId())) {
                            courseCombo.setValue(c);
                            populateSectionsForCourse.run();
                            break;
                        }
                    }
                    if (sectionCombo.getItems().contains(r.getSection())) sectionCombo.setValue(r.getSection());
                    semField.setText(r.getSemester());
                    purposeCombo.setValue(r.getPurpose());
                    titleField.setText(r.getTitle());
                    descArea.setText(r.getDescription());
                    durationField.setText(r.getDuration());
                    roomReqField.setText(r.getRoomRequirement());
                    try {
                        datePicker.setValue(LocalDate.parse(r.getRequestedDate()).plusDays(1));
                    } catch (Exception ignored) {
                    }
                    datePicker.requestFocus();
                    setFeedbackBanner(actionStatusLbl, true,
                            "Loaded request " + r.getRequestId() + " details for rescheduling. Choose a new date/time and click Submit.");
                });

                histBtn.setOnAction(e -> showRequestAuditDialog(getTableView().getItems().get(getIndex())));

                cancelBtn.setOnAction(e -> {
                    AcademicSchedulingRequest r = getTableView().getItems().get(getIndex());
                    try {
                        fm.cancelSchedulingRequest(faculty.getUserId(), r.getRequestId());
                        refreshTables.run();
                        setFeedbackBanner(actionStatusLbl, true, "Request " + r.getRequestId() + " cancelled.");
                    } catch (Exception ex) {
                        setFeedbackBanner(actionStatusLbl, false, ex.getMessage());
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                AcademicSchedulingRequest r = getTableView().getItems().get(getIndex());
                box.getChildren().setAll(histBtn);
                if (AcademicSchedulingRequest.STATUS_ROOM_UNAVAILABLE.equals(r.getStatus())) {
                    box.getChildren().add(0, reschedBtn);
                } else if (AcademicSchedulingRequest.STATUS_PENDING_ROOM_CONFIRMATION.equals(r.getStatus())) {
                    box.getChildren().add(cancelBtn);
                }
                setGraphic(box);
            }
        });

        submitBtn.setOnAction(e -> {
            try {
                Course selCourse = courseCombo.getValue();
                if (selCourse == null) throw new IllegalArgumentException("Please select an assigned course.");
                AcademicSchedulingRequest res = fm.submitAcademicSchedule(
                        faculty.getUserId(),
                        selCourse.getCourseId(),
                        sectionCombo.getValue(),
                        semField.getText(),
                        purposeCombo.getValue(),
                        titleField.getText(),
                        descArea.getText(),
                        datePicker.getValue(),
                        startTimeField.getText(),
                        durationField.getText(),
                        roomReqField.getText()
                );

                titleField.clear();
                descArea.clear();
                refreshTables.run();

                if (res.isPublished()) {
                    tabs.getSelectionModel().select(annTab);
                    setFeedbackBanner(actionStatusLbl, true,
                            "Published directly on regular class date! All enrolled students of "
                                    + res.getCourseCode() + " [" + res.getSection() + "] received detailed notifications.");
                } else {
                    tabs.getSelectionModel().select(reqTab);
                    setFeedbackBanner(actionStatusLbl, true,
                            "Request " + res.getRequestId() + " saved as PENDING_ROOM_CONFIRMATION. "
                                    + "Automated interactive room check sent privately ONLY to CR " + res.getDesignatedCrName() + ".");
                }
            } catch (Exception ex) {
                setFeedbackBanner(actionStatusLbl, false, ex.getMessage());
            }
        });

        clearBtn.setOnAction(e -> {
            titleField.clear();
            descArea.clear();
            actionStatusLbl.setVisible(false);
            actionStatusLbl.setManaged(false);
        });

        courseCombo.setOnAction(e -> { if (!suppress[0]) populateSectionsForCourse.run(); });
        sectionCombo.setOnAction(e -> { if (!suppress[0]) evaluateRoutineStatus.run(); });
        semField.textProperty().addListener((o, ov, nv) -> { if (!suppress[0]) evaluateRoutineStatus.run(); });
        datePicker.setOnAction(e -> { if (!suppress[0]) evaluateRoutineStatus.run(); });

        if (!assignedCourses.isEmpty()) {
            courseCombo.setValue(assignedCourses.get(0));
            populateSectionsForCourse.run();
        }
        if (restoredState != null) {
            suppress[0] = true;
            try {
                if (restoredState.get("courseId") instanceof String) {
                    String cid = (String) restoredState.get("courseId");
                    for (Course c : courseCombo.getItems()) {
                        if (Objects.equals(c.getCourseId(), cid)) {
                            courseCombo.setValue(c);
                            populateSectionsForCourse.run();
                            break;
                        }
                    }
                }
                if (restoredState.get("section") instanceof String && sectionCombo.getItems().contains(restoredState.get("section"))) {
                    sectionCombo.setValue((String) restoredState.get("section"));
                }
                if (restoredState.get("semester") instanceof String) semField.setText((String) restoredState.get("semester"));
                if (restoredState.get("purpose") instanceof String) purposeCombo.setValue((String) restoredState.get("purpose"));
                if (restoredState.get("title") instanceof String) titleField.setText((String) restoredState.get("title"));
                if (restoredState.get("description") instanceof String) descArea.setText((String) restoredState.get("description"));
                if (restoredState.get("date") instanceof LocalDate) datePicker.setValue((LocalDate) restoredState.get("date"));
                if (restoredState.get("tabIndex") instanceof Number) {
                    tabs.getSelectionModel().select(((Number) restoredState.get("tabIndex")).intValue());
                }
            } finally {
                suppress[0] = false;
            }
        }

        refreshTables.run();

        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> st = new HashMap<>();
            if (courseCombo.getValue() != null) st.put("courseId", courseCombo.getValue().getCourseId());
            st.put("section", sectionCombo.getValue());
            st.put("semester", semField.getText());
            st.put("purpose", purposeCombo.getValue());
            st.put("title", titleField.getText());
            st.put("description", descArea.getText());
            st.put("date", datePicker.getValue());
            st.put("tabIndex", tabs.getSelectionModel().getSelectedIndex());
            return st;
        };
        root.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        root.getProperties().put(PROP_REFRESH_CALLBACK, refreshTables);
        return root;
    }

    // =========================================================================
    //  SHARED DIALOGS & UI HELPERS
    // =========================================================================

    private static void showReplaceRoutineDialog(FileManager fm, FacultyRoutine existing, Runnable onSaved) {
        Dialog<Boolean> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Edit / Replace Routine — " + existing.getRoutineId());
        dialog.setHeaderText("Update routine metadata or attach a replacement PDF / Excel / Image / CSV file");

        ButtonType saveBtn = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        ComboBox<Course> courseCombo = new ComboBox<>(FXCollections.observableArrayList(fm.loadCourses()));
        configureCourseComboCell(courseCombo);
        for (Course c : courseCombo.getItems()) {
            if (Objects.equals(c.getCourseId(), existing.getCourseId())) {
                courseCombo.setValue(c);
                break;
            }
        }
        ComboBox<Faculty> facCombo = new ComboBox<>(FXCollections.observableArrayList(fm.loadFaculty()));
        configureFacultyComboCell(facCombo);
        for (Faculty f : facCombo.getItems()) {
            if (Objects.equals(f.getUserId(), existing.getFacultyUserId())) {
                facCombo.setValue(f);
                break;
            }
        }
        TextField deptField = new TextField(existing.getDepartment());
        TextField semField = new TextField(existing.getSemester());
        TextField secField = new TextField(existing.getSection());
        TextField notesField = new TextField(existing.getNotes() != null ? existing.getNotes() : "");

        final File[] newFile = {null};
        Button fileBtn = new Button("Choose Replacement File (Optional)");
        fileBtn.getStyleClass().add("btn-secondary");
        Label fileLbl = new Label("Current: " + existing.getSourceFileName() + " [" + existing.getSourceFileType() + "]");
        fileLbl.getStyleClass().add("muted-label");
        fileBtn.setOnAction(e -> {
            FileChooser fc = createRoutineFileChooser();
            File f = fc.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
            if (f != null) {
                newFile[0] = f;
                fileLbl.setText("Replacement: " + f.getName() + " [" + RoutineFileParser.detectFileType(f.getName()) + "]");
            }
        });

        grid.add(new Label("Course *:"), 0, 0);     grid.add(courseCombo, 1, 0);
        grid.add(new Label("Faculty *:"), 0, 1);    grid.add(facCombo, 1, 1);
        grid.add(new Label("Department:"), 0, 2);   grid.add(deptField, 1, 2);
        grid.add(new Label("Semester *:"), 0, 3);   grid.add(semField, 1, 3);
        grid.add(new Label("Section *:"), 0, 4);    grid.add(secField, 1, 4);
        grid.add(new Label("Notes:"), 0, 5);        grid.add(notesField, 1, 5);
        grid.add(fileBtn, 0, 6);                    grid.add(fileLbl, 1, 6);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        dialog.setResultConverter(b -> b == saveBtn);

        dialog.showAndWait().ifPresent(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                try {
                    Course c = courseCombo.getValue();
                    Faculty f = facCombo.getValue();
                    fm.replaceOrUpdateRoutine(existing.getRoutineId(), deptField.getText(),
                            semField.getText(), secField.getText(),
                            c != null ? c.getCourseId() : existing.getCourseId(),
                            f != null ? f.getUserId() : existing.getFacultyUserId(),
                            newFile[0], notesField.getText());
                    onSaved.run();
                } catch (Exception ex) {
                    Alert err = new Alert(Alert.AlertType.ERROR, ex.getMessage());
                    LoginController.applyDialogStyle(err);
                    err.showAndWait();
                }
            }
        });
    }

    private static void showEditSlotDialog(FileManager fm, RoutineClassSlot slot, Runnable onSaved) {
        Dialog<Boolean> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Edit Schedule Slot");
        dialog.setHeaderText("Modify verified class schedule timing or room");

        ButtonType saveBtn = new ButtonType("Save Slot", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        ComboBox<DayOfWeek> dayCombo = new ComboBox<>(FXCollections.observableArrayList(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY));
        dayCombo.setValue(slot.getDayOfWeek() != null ? slot.getDayOfWeek() : DayOfWeek.SUNDAY);
        TextField specDateField = new TextField(slot.getSpecificDate() != null ? slot.getSpecificDate() : "");
        specDateField.setPromptText("YYYY-MM-DD (blank = weekly day)");
        TextField startF = new TextField(slot.getStartTime());
        TextField endF = new TextField(slot.getEndTime());
        TextField roomF = new TextField(slot.getRoom());

        grid.add(new Label("Weekly Day:"), 0, 0);         grid.add(dayCombo, 1, 0);
        grid.add(new Label("Or Specific Date:"), 0, 1);   grid.add(specDateField, 1, 1);
        grid.add(new Label("Start Time:"), 0, 2);         grid.add(startF, 1, 2);
        grid.add(new Label("End Time:"), 0, 3);           grid.add(endF, 1, 3);
        grid.add(new Label("Room:"), 0, 4);               grid.add(roomF, 1, 4);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        dialog.setResultConverter(b -> b == saveBtn);
        dialog.showAndWait().ifPresent(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                String sd = specDateField.getText() != null ? specDateField.getText().trim() : "";
                slot.setSpecificDate(sd);
                slot.setDayOfWeek(sd.isEmpty() ? dayCombo.getValue() : null);
                slot.setStartTime(startF.getText().trim());
                slot.setEndTime(endF.getText().trim());
                slot.setRoom(roomF.getText().trim());
                slot.setVerifiedByAdmin(true);
                fm.updateRoutineSlot(slot);
                onSaved.run();
            }
        });
    }

    private static void showRequestAuditDialog(AcademicSchedulingRequest r) {
        Dialog<Void> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Scheduling Request Audit — " + r.getRequestId());
        dialog.setHeaderText(r.getPurpose() + ": " + r.getTitle() + " (" + r.getCourseCode() + " [" + r.getSection() + "])");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox box = new VBox(8);
        box.setPadding(new Insets(14));
        box.setPrefWidth(540);
        Label meta = new Label(
                "Status: " + r.getStatus()
                        + "\nRequested Date & Time: " + r.getRequestedDate() + " at " + r.getRequestedTime() + " (" + r.getDuration() + ")"
                        + "\nRegular Class Date: " + (r.isRegularClassDate() ? "Yes (Verified from routine)" : "No (Non-class date)")
                        + "\nDesignated CR: " + nonEmpty(r.getDesignatedCrName())
                        + "\nResponder: " + nonEmpty(r.getRespondedByName()) + (r.getRespondedAt() != null ? " at " + r.getRespondedAt() : "")
                        + "\nRoom Info: " + nonEmpty(r.getRoomAllocated())
                        + (r.getCrNotes() != null && !r.getCrNotes().isEmpty() ? "\nCR Notes: " + r.getCrNotes() : ""));
        meta.setWrapText(true);
        TextArea historyArea = new TextArea(String.join("\n", r.getStatusHistory()));
        historyArea.setEditable(false);
        historyArea.setPrefRowCount(6);
        box.getChildren().addAll(meta, new Label("Status Transition Audit Trail:"), historyArea);
        dialog.getDialogPane().setContent(box);
        dialog.showAndWait();
    }

    private static void openRoutineAttachment(FacultyRoutine r) {
        if (r == null) return;
        File f = r.getStoredFilePath() != null && !r.getStoredFilePath().isEmpty()
                ? new File(r.getStoredFilePath()) : null;
        if (f != null && f.exists() && Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().open(f);
                return;
            } catch (Exception ignored) {
            }
        }
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        LoginController.applyDialogStyle(info);
        info.setTitle("Routine File Details");
        info.setHeaderText(r.getCourseCode() + " [" + r.getSection() + "] — " + r.getSemester());
        info.setContentText("File: " + nonEmpty(r.getSourceFileName())
                + "\nFormat: " + nonEmpty(r.getSourceFileType())
                + "\nStatus: " + nonEmpty(r.getExtractionStatus())
                + "\nStorage Path: " + (f != null && f.exists() ? f.getAbsolutePath() : "Manual Schedule Entry"));
        info.showAndWait();
    }

    private static FileChooser createRoutineFileChooser() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Semester Routine File");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Supported Routines (PDF, Excel, Image, CSV, TXT)",
                        "*.pdf", "*.xlsx", "*.xls", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.csv", "*.txt"),
                new FileChooser.ExtensionFilter("PDF Documents", "*.pdf"),
                new FileChooser.ExtensionFilter("Excel Workbooks", "*.xlsx", "*.xls"),
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.webp"),
                new FileChooser.ExtensionFilter("CSV / Text", "*.csv", "*.txt")
        );
        File init = com.diu.portal.repository.FileManager.getDataDirectory();
        if (init.exists()) fc.setInitialDirectory(init);
        return fc;
    }

    private static VBox labeledField(String label, Node control) {
        Label lbl = new Label(label);
        lbl.getStyleClass().add("field-label");
        VBox box = new VBox(4, lbl, control);
        return box;
    }

    private static void setFeedbackBanner(Label banner, boolean success, String msg) {
        banner.getStyleClass().setAll(success ? "hint-banner" : "error-banner");
        banner.setText(msg != null ? msg : "");
        banner.setVisible(true);
        banner.setManaged(true);
    }

    private static void configureCourseComboCell(ComboBox<Course> combo) {
        combo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Course item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getCourseCode() + " [" + item.getCourseSection() + "] — " + item.getCourseName());
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Course item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getCourseCode() + " [" + item.getCourseSection() + "] — " + item.getCourseName());
            }
        });
    }

    private static void configureFacultyComboCell(ComboBox<Faculty> combo) {
        combo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Faculty item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getFacultyId() + " — " + item.getName() + " (" + item.getDepartment() + ")");
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Faculty item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getFacultyId() + " — " + item.getName());
            }
        });
    }

    private static String nonEmpty(String s) {
        return (s != null && !s.trim().isEmpty()) ? s : "-";
    }
}
