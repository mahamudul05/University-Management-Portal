package com.diu.portal.controller;

import com.diu.portal.model.*;
import com.diu.portal.repository.FileManager;
import com.diu.portal.repository.MasterRoutineExtractor;
import javafx.beans.property.SimpleObjectProperty;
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
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Supplier;

/**
 * MasterRoutinePanelHelper — UI builder for:
 *   1. Admin Centralized CSE Department Master Routine Upload, Grouping/Conflict Review,
 *      Draft Saving, and Transactional Batch/Section Routine Publishing.
 *   2. Student Personalized Section Routine (DB-enforced zero-cross-section access,
 *      Weekly Calendar Grid, Today's Schedule & Live Ongoing/Upcoming indicators).
 */
public final class MasterRoutinePanelHelper {

    private static final DayOfWeek[] DISPLAY_DAYS = {
            DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    };

    private MasterRoutinePanelHelper() {
    }

    // =========================================================================
    //  ADMIN PORTAL: CENTRALIZED MASTER ROUTINE UPLOAD, REVIEW & PUBLISH
    // =========================================================================

    public static VBox buildMasterRoutineWorkspace(FileManager fm, User adminUser, Map<String, Object> restoredState) {
        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        // ---- 1. Centralized Upload Card (One Upload -> All Batches & Sections) ----
        VBox uploadCard = new VBox(10);
        uploadCard.getStyleClass().add("card-compact");

        Label upTitle = new Label("Upload Complete Department Master Routine (Single Upload -> Auto Section Generation)");
        upTitle.getStyleClass().add("section-title");
        Label upSub = new Label("Upload ONE complete semester routine (.xlsx, .xls, .pdf, Image OCR, or .csv/.txt). The system extracts all batches, sections, courses, faculty, times & rooms automatically.");
        upSub.getStyleClass().add("section-subtitle");
        upSub.setWrapText(true);

        ComboBox<String> deptCombo = new ComboBox<>(FXCollections.observableArrayList("CSE", "SWE", "EEE", "GED"));
        deptCombo.setEditable(true);
        deptCombo.setValue("CSE");
        deptCombo.setPrefWidth(100);

        ComboBox<String> semCombo = new ComboBox<>(FXCollections.observableArrayList("Spring", "Summer", "Fall"));
        semCombo.setEditable(true);
        semCombo.setValue("Spring");
        semCombo.setPrefWidth(115);

        ComboBox<String> yearCombo = new ComboBox<>(FXCollections.observableArrayList("2025", "2026", "2027", "2028"));
        yearCombo.setEditable(true);
        yearCombo.setValue(String.valueOf(Math.max(2026, LocalDate.now().getYear())));
        yearCombo.setPrefWidth(95);

        TextField notesField = new TextField();
        notesField.setPromptText("Optional notes (e.g. Version 1.0 Revised CSE Timetable)");
        notesField.getStyleClass().add("erp-input");
        HBox.setHgrow(notesField, Priority.ALWAYS);

        final File[] chosenFile = {null};
        Button pickFileBtn = new Button("Choose Master Routine File (Excel / PDF / Image / CSV)");
        pickFileBtn.getStyleClass().add("btn-secondary");
        Label chosenFileLbl = new Label("No file chosen");
        chosenFileLbl.getStyleClass().add("muted-label");

        pickFileBtn.setOnAction(e -> {
            FileChooser fc = createMasterFileChooser();
            File f = fc.showOpenDialog(root.getScene() != null ? root.getScene().getWindow() : null);
            if (f != null) {
                chosenFile[0] = f;
                chosenFileLbl.setText(f.getName() + " (" + Math.max(1, f.length() / 1024) + " KB)");
            }
        });

        Button uploadExtractBtn = new Button("Upload & Auto-Extract");
        uploadExtractBtn.getStyleClass().add("btn-primary");

        HBox row1 = new HBox(10,
                labeled("Department *", deptCombo),
                labeled("Academic Semester *", semCombo),
                labeled("Academic Year *", yearCombo),
                labeled("Notes", notesField),
                pickFileBtn,
                chosenFileLbl,
                uploadExtractBtn);
        row1.setAlignment(Pos.BOTTOM_LEFT);

        Label feedbackBanner = new Label();
        feedbackBanner.setVisible(false);
        feedbackBanner.setManaged(false);
        feedbackBanner.setWrapText(true);
        feedbackBanner.setMaxWidth(Double.MAX_VALUE);

        uploadCard.getChildren().addAll(upTitle, upSub, row1, feedbackBanner);

        // ---- 2. Uploaded Master Routines Selector Strip ----
        VBox mastersCard = new VBox(8);
        mastersCard.getStyleClass().add("card-compact");

        HBox mastersHdr = new HBox(10);
        mastersHdr.setAlignment(Pos.CENTER_LEFT);
        Label mTitle = new Label("Master Routine History & Processing Status");
        mTitle.getStyleClass().add("section-title");
        Region mSp = new Region();
        HBox.setHgrow(mSp, Priority.ALWAYS);
        Button refreshAllBtn = new Button("Refresh");
        refreshAllBtn.getStyleClass().add("btn-secondary");
        mastersHdr.getChildren().addAll(mTitle, mSp, refreshAllBtn);

        TableView<MasterRoutine> masterTable = new TableView<>();
        masterTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        masterTable.setPrefHeight(165);
        masterTable.setMinHeight(140);
        masterTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Master Routine Uploaded Yet",
                "Upload a department semester routine above to auto-generate batch & section timetables."));

        TableColumn<MasterRoutine, String> mcId = new TableColumn<>("Master ID");
        mcId.setPrefWidth(105);
        mcId.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getMasterRoutineId())));

        TableColumn<MasterRoutine, String> mcSem = new TableColumn<>("Dept • Semester");
        mcSem.setPrefWidth(135);
        mcSem.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmpty(c.getValue().getDepartment()) + " • " + c.getValue().getSemesterLabel()));

        TableColumn<MasterRoutine, String> mcFile = new TableColumn<>("Source File & Extractor");
        mcFile.setPrefWidth(220);
        mcFile.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmpty(c.getValue().getSourceFileName()) + " — " + nonEmpty(c.getValue().getExtractionMethod())));

        TableColumn<MasterRoutine, String> mcDetected = new TableColumn<>("Detected Batches & Sections");
        mcDetected.setPrefWidth(185);
        mcDetected.setCellValueFactory(c -> {
            MasterRoutine m = c.getValue();
            return new SimpleStringProperty(m.getDetectedBatches().size() + " Batch(es): "
                    + (m.getDetectedBatches().isEmpty() ? "-" : String.join(", ", m.getDetectedBatches()))
                    + " | " + m.getDetectedSectionKeys().size() + " Sec");
        });

        TableColumn<MasterRoutine, MasterRoutine> mcStatus = new TableColumn<>("Status");
        mcStatus.setPrefWidth(145);
        mcStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        mcStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(MasterRoutine m, boolean empty) {
                super.updateItem(m, empty);
                if (empty || m == null) { setGraphic(null); return; }
                String st = nonEmpty(m.getProcessingStatus());
                String cls = switch (st) {
                    case MasterRoutine.STATUS_PUBLISHED -> "badge-success";
                    case MasterRoutine.STATUS_EXTRACTED_DRAFT -> "badge-info";
                    case MasterRoutine.STATUS_NEEDS_VERIFICATION -> "badge-warning";
                    default -> "badge-neutral";
                };
                setGraphic(UiComponentHelper.createStatusBadge(st, cls));
            }
        });

        TableColumn<MasterRoutine, Void> mcActions = new TableColumn<>("Actions");
        mcActions.setPrefWidth(145);
        masterTable.getColumns().addAll(List.of(mcId, mcSem, mcFile, mcDetected, mcStatus, mcActions));
        mastersCard.getChildren().addAll(mastersHdr, masterTable);

        // ---- 3. Review Before Publishing & Section Preview Workspace ----
        VBox reviewCard = new VBox(10);
        reviewCard.getStyleClass().add("card");
        VBox.setVgrow(reviewCard, Priority.ALWAYS);

        HBox reviewTopBar = new HBox(10);
        reviewTopBar.setAlignment(Pos.CENTER_LEFT);
        Label reviewTitle = new Label("Review Extracted Section Routines & Diagnostics Before Publishing");
        reviewTitle.getStyleClass().add("section-title");
        Region rSp = new Region();
        HBox.setHgrow(rSp, Priority.ALWAYS);

        Button addEntryBtn = new Button("+ Add Entry");
        addEntryBtn.getStyleClass().add("btn-secondary");
        Button confirmAllBtn = new Button("Confirm Non-Blocking");
        confirmAllBtn.getStyleClass().add("btn-secondary");
        Button saveDraftBtn = new Button("Save as Draft");
        saveDraftBtn.getStyleClass().add("btn-navy");
        Button publishAllBtn = new Button("Publish All Verified Routines");
        publishAllBtn.getStyleClass().add("btn-success");

        reviewTopBar.getChildren().addAll(reviewTitle, rSp, addEntryBtn, confirmAllBtn, saveDraftBtn, publishAllBtn);

        Label diagBanner = new Label("Select or upload a Master Routine to inspect generated section previews, warnings & conflicts.");
        diagBanner.getStyleClass().add("info-strip");
        diagBanner.setWrapText(true);
        diagBanner.setMaxWidth(Double.MAX_VALUE);

        // Auto-Generated Section Preview Cards Strip
        HBox sectionCardsStrip = new HBox(8);
        sectionCardsStrip.setAlignment(Pos.CENTER_LEFT);
        ScrollPane sectionCardsScroll = new ScrollPane(sectionCardsStrip);
        sectionCardsScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sectionCardsScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sectionCardsScroll.setFitToHeight(true);
        sectionCardsScroll.setPrefHeight(78);
        sectionCardsScroll.setMinHeight(74);
        sectionCardsScroll.getStyleClass().add("erp-scroll");

        // Grouping & Filtering Bar (Batch / Section / Faculty / Course)
        HBox groupBar = new HBox(10);
        groupBar.setAlignment(Pos.CENTER_LEFT);

        ComboBox<String> groupModeCombo = new ComboBox<>(FXCollections.observableArrayList(
                "All Entries",
                "Section-wise Grouping",
                "Batch-wise Grouping",
                "Faculty-wise Grouping",
                "Course-wise Grouping"));
        groupModeCombo.setValue("Section-wise Grouping");
        groupModeCombo.setPrefWidth(185);

        ComboBox<String> groupValueCombo = new ComboBox<>();
        groupValueCombo.setPrefWidth(210);

        CheckBox warnOnlyCheck = new CheckBox("Warnings / Conflicts Only");
        TextField entrySearchField = new TextField();
        entrySearchField.setPromptText("Search batch, section, course, faculty, room...");
        entrySearchField.getStyleClass().add("erp-input");
        HBox.setHgrow(entrySearchField, Priority.ALWAYS);

        Label entryCountLbl = new Label("0 entries");
        entryCountLbl.getStyleClass().add("muted-label");

        groupBar.getChildren().addAll(
                new Label("Group By:"), groupModeCombo,
                new Label("Filter:"), groupValueCombo,
                warnOnlyCheck, entrySearchField, entryCountLbl);

        TableView<MasterRoutineEntry> entriesTable = new TableView<>();
        entriesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(entriesTable, Priority.ALWAYS);
        entriesTable.setPrefHeight(270);
        entriesTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Extracted Schedule Entries",
                "Select a Master Routine above or upload a routine file to inspect entries."));

        TableColumn<MasterRoutineEntry, String> ecBatch = new TableColumn<>("Batch");
        ecBatch.setPrefWidth(65);
        ecBatch.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getBatch())));

        TableColumn<MasterRoutineEntry, String> ecSec = new TableColumn<>("Section");
        ecSec.setPrefWidth(72);
        ecSec.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getSection())));

        TableColumn<MasterRoutineEntry, String> ecCourse = new TableColumn<>("Course Code & Title");
        ecCourse.setPrefWidth(195);
        ecCourse.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmpty(c.getValue().getCourseCode()) + (c.getValue().getCourseName().isEmpty() ? "" : " — " + c.getValue().getCourseName())));

        TableColumn<MasterRoutineEntry, String> ecFac = new TableColumn<>("Faculty (Name / ID)");
        ecFac.setPrefWidth(175);
        ecFac.setCellValueFactory(c -> {
            MasterRoutineEntry e = c.getValue();
            String id = e.getFacultyId().isEmpty() ? "" : " [" + e.getFacultyId() + "]";
            return new SimpleStringProperty(nonEmpty(e.getFacultyName()) + id);
        });

        TableColumn<MasterRoutineEntry, String> ecDay = new TableColumn<>("Day / Date");
        ecDay.setPrefWidth(95);
        ecDay.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDayOrDateDisplay()));

        TableColumn<MasterRoutineEntry, String> ecTime = new TableColumn<>("Time Slot");
        ecTime.setPrefWidth(135);
        ecTime.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimeRangeDisplay()));

        TableColumn<MasterRoutineEntry, String> ecRoom = new TableColumn<>("Room");
        ecRoom.setPrefWidth(85);
        ecRoom.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getRoom())));

        TableColumn<MasterRoutineEntry, MasterRoutineEntry> ecWarn = new TableColumn<>("Verification / Warnings");
        ecWarn.setPrefWidth(205);
        ecWarn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        ecWarn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(MasterRoutineEntry e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) { setGraphic(null); return; }
                String conf = nonEmpty(e.getConfidenceStatus());
                String txt = e.getWarnings().isEmpty()
                        ? conf
                        : conf + ": " + String.join(", ", e.getWarnings());
                String cls = switch (conf) {
                    case MasterRoutineEntry.CONF_VERIFIED, MasterRoutineEntry.CONF_AUTO_EXTRACTED ->
                            e.getWarnings().isEmpty() ? "badge-success" : "badge-info";
                    case MasterRoutineEntry.CONF_NEEDS_VERIFICATION -> "badge-warning";
                    default -> "badge-error";
                };
                Label badge = UiComponentHelper.createStatusBadge(txt, cls);
                badge.setWrapText(true);
                setGraphic(badge);
            }
        });

        TableColumn<MasterRoutineEntry, Void> ecAct = new TableColumn<>("Actions");
        ecAct.setPrefWidth(175);

        entriesTable.getColumns().addAll(List.of(ecBatch, ecSec, ecCourse, ecFac, ecDay, ecTime, ecRoom, ecWarn, ecAct));
        reviewCard.getChildren().addAll(reviewTopBar, diagBanner, sectionCardsScroll, groupBar, entriesTable);
        root.getChildren().addAll(uploadCard, mastersCard, reviewCard);

        final boolean[] suppress = {false};
        final String[] selectedSectionKey = {null};
        final Runnable[] refreshReviewRef = {null};

        Runnable applyEntryFilter = () -> {
            MasterRoutine selMaster = masterTable.getSelectionModel().getSelectedItem();
            if (selMaster == null) {
                entriesTable.setItems(FXCollections.observableArrayList());
                entryCountLbl.setText("0 entries");
                return;
            }
            List<MasterRoutineEntry> all = fm.getMasterEntriesForAdmin(adminUser.getUserId(), selMaster.getMasterRoutineId());
            String mode = groupModeCombo.getValue();
            String val = groupValueCombo.getValue();
            boolean onlyWarn = warnOnlyCheck.isSelected();
            String kw = entrySearchField.getText() != null ? entrySearchField.getText().trim().toLowerCase(Locale.ROOT) : "";

            List<MasterRoutineEntry> filtered = new ArrayList<>();
            for (MasterRoutineEntry e : all) {
                if (selectedSectionKey[0] != null && !selectedSectionKey[0].equalsIgnoreCase(e.getCanonicalSectionKey())) {
                    continue;
                }
                if (val != null && !val.startsWith("All ") && !matchesGroupFilter(e, mode, val)) {
                    continue;
                }
                if (onlyWarn && e.getWarnings().isEmpty() && !e.hasBlockingIssues()) {
                    continue;
                }
                if (!kw.isEmpty()) {
                    String blob = (e.getBatch() + " " + e.getSection() + " " + e.getCourseCode() + " "
                            + e.getCourseName() + " " + e.getFacultyName() + " " + e.getFacultyId() + " "
                            + e.getRoom() + " " + e.getDayOrDateDisplay() + " "
                            + String.join(" ", e.getWarnings())).toLowerCase(Locale.ROOT);
                    if (!blob.contains(kw)) continue;
                }
                filtered.add(e);
            }
            entriesTable.setItems(FXCollections.observableArrayList(filtered));
            entryCountLbl.setText("Showing " + filtered.size() + " of " + all.size());
        };

        Runnable populateGroupValues = () -> {
            MasterRoutine selMaster = masterTable.getSelectionModel().getSelectedItem();
            String mode = groupModeCombo.getValue();
            List<String> items = new ArrayList<>();
            if ("Batch-wise Grouping".equals(mode)) items.add("All Batches");
            else if ("Faculty-wise Grouping".equals(mode)) items.add("All Faculty");
            else if ("Course-wise Grouping".equals(mode)) items.add("All Courses");
            else items.add("All Sections");

            if (selMaster != null) {
                List<MasterRoutineEntry> all = fm.getMasterEntriesForAdmin(adminUser.getUserId(), selMaster.getMasterRoutineId());
                Set<String> uniq = new TreeSet<>();
                for (MasterRoutineEntry e : all) {
                    if ("Batch-wise Grouping".equals(mode) && !e.getBatch().isEmpty()) {
                        uniq.add("Batch " + e.getBatch());
                    } else if ("Faculty-wise Grouping".equals(mode)) {
                        String fn = e.getFacultyName().isEmpty() ? "(Unassigned Faculty)" : e.getFacultyName();
                        uniq.add(fn);
                    } else if ("Course-wise Grouping".equals(mode) && !e.getCourseCode().isEmpty()) {
                        uniq.add(e.getCourseCode() + (e.getCourseName().isEmpty() ? "" : " — " + e.getCourseName()));
                    } else {
                        uniq.add(e.getDisplayBatchSection());
                    }
                }
                items.addAll(uniq);
            }
            String prev = groupValueCombo.getValue();
            suppress[0] = true;
            try {
                groupValueCombo.getItems().setAll(items);
                groupValueCombo.setValue(prev != null && items.contains(prev) ? prev : items.get(0));
            } finally {
                suppress[0] = false;
            }
            applyEntryFilter.run();
        };

        Runnable refreshReview = () -> {
            MasterRoutine selMaster = masterTable.getSelectionModel().getSelectedItem();
            sectionCardsStrip.getChildren().clear();

            if (selMaster == null) {
                diagBanner.getStyleClass().setAll("info-strip");
                diagBanner.setText("Select or upload a Master Routine above to review generated section routines, warnings, and conflicts.");
                addEntryBtn.setDisable(true);
                confirmAllBtn.setDisable(true);
                saveDraftBtn.setDisable(true);
                publishAllBtn.setDisable(true);
                populateGroupValues.run();
                return;
            }
            MasterRoutine fresh = fm.findMasterRoutineById(selMaster.getMasterRoutineId());
            if (fresh != null) selMaster = fresh;

            addEntryBtn.setDisable(false);
            confirmAllBtn.setDisable(false);
            saveDraftBtn.setDisable(false);
            publishAllBtn.setDisable(false);

            List<MasterRoutineEntry> allEntries = fm.getMasterEntriesForAdmin(adminUser.getUserId(), selMaster.getMasterRoutineId());
            List<SectionRoutine> sections = fm.getSectionRoutinesForMaster(adminUser.getUserId(), selMaster.getMasterRoutineId());

            int blocking = 0, warnOnly = 0, duplicates = 0, conflicts = 0, ready = 0;
            for (MasterRoutineEntry e : allEntries) {
                if (e.hasBlockingIssues()) blocking++;
                if (e.isReadyForPublish()) ready++;
                if (!e.getWarnings().isEmpty()) warnOnly++;
                if (e.getWarnings().contains("DUPLICATE_CLASS")) duplicates++;
                if (e.getWarnings().stream().anyMatch(w -> w.startsWith("TIME_CONFLICT_"))) conflicts++;
            }

            if (blocking > 0 || conflicts > 0 || duplicates > 0) {
                diagBanner.getStyleClass().setAll("warning-banner");
                diagBanner.setText(String.format(
                        "%s (%s): %d Entries across %d Sections | %d Ready, %d Blocking Issues, %d Duplicates, %d Time Conflicts — Fix or confirm warnings before publishing.",
                        selMaster.getSemesterLabel(), selMaster.getProcessingStatus(),
                        allEntries.size(), sections.size(), ready, blocking, duplicates, conflicts));
            } else if (warnOnly > 0) {
                diagBanner.getStyleClass().setAll("hint-banner");
                diagBanner.setText(String.format(
                        "%s (%s): %d Entries across %d Sections | %d Ready, %d Soft Warnings (review or click Confirm Non-Blocking).",
                        selMaster.getSemesterLabel(), selMaster.getProcessingStatus(),
                        allEntries.size(), sections.size(), ready, warnOnly));
            } else {
                diagBanner.getStyleClass().setAll("hint-banner");
                diagBanner.setText(String.format(
                        "%s (%s): All %d entries across %d auto-generated section(s) verified clean and ready for Publishing.",
                        selMaster.getSemesterLabel(), selMaster.getProcessingStatus(), allEntries.size(), sections.size()));
            }

            // "All Sections" reset preview card
            VBox allCard = buildSectionPreviewCard("All Sections", allEntries.size() + " classes • " + sections.size() + " sections",
                    selMaster.getProcessingStatus(), selectedSectionKey[0] == null, () -> {
                        selectedSectionKey[0] = null;
                        refreshReviewRef[0].run();
                    });
            sectionCardsStrip.getChildren().add(allCard);

            for (SectionRoutine sr : sections) {
                String cKey = sr.getCanonicalSectionKey();
                boolean active = cKey.equalsIgnoreCase(nonEmptyOrEmpty(selectedSectionKey[0]));
                String subTxt = sr.getEntryCount() + " slot(s) • " + sr.getWarningCount() + " warn";
                VBox card = buildSectionPreviewCard(sr.getDisplayTitle(), subTxt, sr.getPublicationStatus(), active, () -> {
                    selectedSectionKey[0] = active ? null : cKey;
                    refreshReviewRef[0].run();
                });
                sectionCardsStrip.getChildren().add(card);
            }

            populateGroupValues.run();
        };
        refreshReviewRef[0] = refreshReview;

        Runnable reloadMasters = () -> {
            List<MasterRoutine> all = fm.getMasterRoutinesForAdmin(adminUser.getUserId());
            MasterRoutine prevSel = masterTable.getSelectionModel().getSelectedItem();
            String prevId = prevSel != null ? prevSel.getMasterRoutineId() : null;
            masterTable.setItems(FXCollections.observableArrayList(all));
            if (prevId != null) {
                for (MasterRoutine m : all) {
                    if (Objects.equals(prevId, m.getMasterRoutineId())) {
                        masterTable.getSelectionModel().select(m);
                        break;
                    }
                }
            }
            if (masterTable.getSelectionModel().getSelectedItem() == null && !all.isEmpty()) {
                masterTable.getSelectionModel().select(0);
            }
            refreshReview.run();
        };

        // Master row actions (Open, Delete)
        mcActions.setCellFactory(col -> new TableCell<>() {
            private final Button openBtn = UiComponentHelper.withTooltip(new Button("Open"), "Open uploaded master routine file");
            private final Button delBtn = UiComponentHelper.withTooltip(new Button("Delete"), "Delete master routine & generated schedules");
            private final HBox box = new HBox(5, openBtn, delBtn);
            {
                openBtn.getStyleClass().add("tbl-btn-view");
                delBtn.getStyleClass().add("tbl-btn-delete");
                openBtn.setOnAction(e -> {
                    MasterRoutine m = getTableView().getItems().get(getIndex());
                    File f = m.getStoredFilePath() != null ? new File(m.getStoredFilePath()) : null;
                    if (f != null && f.exists() && Desktop.isDesktopSupported()) {
                        try { Desktop.getDesktop().open(f); return; } catch (Exception ignored) {}
                    }
                    Alert info = new Alert(Alert.AlertType.INFORMATION,
                            "Master File: " + m.getSourceFileName() + "\nExtractor: " + m.getExtractionMethod() + "\nLog: " + m.getExtractionLog());
                    LoginController.applyDialogStyle(info);
                    info.showAndWait();
                });
                delBtn.setOnAction(e -> {
                    MasterRoutine m = getTableView().getItems().get(getIndex());
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                            "Delete Master Routine " + m.getMasterRoutineId() + " (" + m.getSemesterLabel() + ") and all generated section schedules?",
                            ButtonType.YES, ButtonType.NO);
                    LoginController.applyDialogStyle(confirm);
                    confirm.setTitle("Confirm Delete Master Routine");
                    confirm.showAndWait().ifPresent(btn -> {
                        if (btn == ButtonType.YES) {
                            fm.deleteMasterRoutineSafely(adminUser.getUserId(), m.getMasterRoutineId());
                            selectedSectionKey[0] = null;
                            reloadMasters.run();
                            setBanner(feedbackBanner, true, "Deleted Master Routine " + m.getMasterRoutineId() + ".");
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

        // Entry row actions (Edit / Fix, Confirm OK, Delete Row)
        ecAct.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Fix batch, section, course, faculty, day, time, or room");
            private final Button okBtn = UiComponentHelper.withTooltip(new Button("Verify"), "Confirm entry accurate");
            private final Button delBtn = UiComponentHelper.withTooltip(new Button("Del"), "Remove duplicate/invalid entry");
            private final HBox box = new HBox(4, editBtn, okBtn, delBtn);
            {
                editBtn.getStyleClass().add("tbl-btn-edit");
                okBtn.getStyleClass().add("tbl-btn-view");
                delBtn.getStyleClass().add("tbl-btn-delete");
                editBtn.setOnAction(e -> {
                    MasterRoutineEntry row = getTableView().getItems().get(getIndex());
                    MasterRoutine selMaster = masterTable.getSelectionModel().getSelectedItem();
                    if (selMaster == null) return;
                    showEditMasterEntryDialog(fm, adminUser, selMaster.getMasterRoutineId(), row, reloadMasters);
                });
                okBtn.setOnAction(e -> {
                    MasterRoutineEntry row = getTableView().getItems().get(getIndex());
                    if (row.hasBlockingIssues()) {
                        setBanner(feedbackBanner, false, "Fix missing fields, duplicates, or invalid time range before confirming.");
                        return;
                    }
                    fm.confirmMasterEntriesVerified(adminUser.getUserId(), row.getMasterRoutineId(), List.of(row.getEntryId()));
                    reloadMasters.run();
                });
                delBtn.setOnAction(e -> {
                    MasterRoutineEntry row = getTableView().getItems().get(getIndex());
                    fm.deleteMasterEntry(adminUser.getUserId(), row.getMasterRoutineId(), row.getEntryId());
                    reloadMasters.run();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        // Wire Button Actions
        uploadExtractBtn.setOnAction(e -> {
            try {
                if (chosenFile[0] == null) {
                    throw new IllegalArgumentException("Choose a routine file (.xlsx, .xls, .pdf, Image, or .csv/.txt) first.");
                }
                MasterRoutine mr = fm.uploadOrReplaceMasterRoutine(
                        adminUser != null ? adminUser.getUserId() : "U001",
                        deptCombo.getValue(),
                        semCombo.getValue(),
                        yearCombo.getValue(),
                        chosenFile[0],
                        notesField.getText());

                chosenFile[0] = null;
                chosenFileLbl.setText("No file chosen");
                notesField.clear();
                selectedSectionKey[0] = null;

                reloadMasters.run();
                for (MasterRoutine m : masterTable.getItems()) {
                    if (Objects.equals(m.getMasterRoutineId(), mr.getMasterRoutineId())) {
                        masterTable.getSelectionModel().select(m);
                        break;
                    }
                }
                refreshReview.run();
                setBanner(feedbackBanner, true,
                        "Extracted " + mr.getDetectedBatches().size() + " batch(es) and "
                                + mr.getDetectedSectionKeys().size() + " section(s) via " + mr.getExtractionMethod()
                                + " — Review previews below, then Save Draft or Publish All Verified Routines.");
            } catch (Exception ex) {
                setBanner(feedbackBanner, false, ex.getMessage());
            }
        });

        addEntryBtn.setOnAction(e -> {
            MasterRoutine sel = masterTable.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            MasterRoutineEntry blank = new MasterRoutineEntry();
            blank.setMasterRoutineId(sel.getMasterRoutineId());
            blank.setDepartment(sel.getDepartment());
            blank.setSemester(sel.getSemester());
            blank.setAcademicYear(sel.getAcademicYear());
            showEditMasterEntryDialog(fm, adminUser, sel.getMasterRoutineId(), blank, reloadMasters);
        });

        confirmAllBtn.setOnAction(e -> {
            MasterRoutine sel = masterTable.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            fm.confirmMasterEntriesVerified(adminUser.getUserId(), sel.getMasterRoutineId(), List.of());
            reloadMasters.run();
            setBanner(feedbackBanner, true, "Confirmed all non-blocking extracted entries for Admin verification.");
        });

        saveDraftBtn.setOnAction(e -> {
            MasterRoutine sel = masterTable.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            MasterRoutine updated = fm.saveMasterRoutineAsDraft(adminUser.getUserId(), sel.getMasterRoutineId());
            reloadMasters.run();
            setBanner(feedbackBanner, true,
                    "Saved draft (" + updated.getMasterRoutineId() + " • Status: " + updated.getProcessingStatus()
                            + "). Students will NOT see unpublished draft routines.");
        });

        publishAllBtn.setOnAction(e -> {
            MasterRoutine sel = masterTable.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            List<SectionRoutine> drafts = fm.getSectionRoutinesForMaster(adminUser.getUserId(), sel.getMasterRoutineId());
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Publish ALL verified section routines (" + drafts.size() + " section(s)) for "
                            + sel.getDepartment() + " " + sel.getSemesterLabel() + "?\n\n"
                            + "Students & Faculty will immediately see their authorized timetables and Smart Quiz Scheduling will enforce these class dates.",
                    ButtonType.YES, ButtonType.NO);
            LoginController.applyDialogStyle(confirm);
            confirm.setTitle("Transactional Routine Publication");
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.YES) {
                    try {
                        MasterRoutine pub = fm.publishMasterRoutineTransactionally(adminUser.getUserId(), sel.getMasterRoutineId());
                        reloadMasters.run();
                        setBanner(feedbackBanner, true,
                                "PUBLISHED transactionally (" + pub.getMasterRoutineId() + "): "
                                        + drafts.size() + " section routine(s) now active across Student Portal, Faculty Portal, and Smart Scheduling!");
                    } catch (Exception ex) {
                        setBanner(feedbackBanner, false, ex.getMessage());
                    }
                }
            });
        });

        masterTable.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> {
            selectedSectionKey[0] = null;
            refreshReview.run();
        });
        groupModeCombo.setOnAction(e -> { if (!suppress[0]) populateGroupValues.run(); });
        groupValueCombo.setOnAction(e -> { if (!suppress[0]) applyEntryFilter.run(); });
        warnOnlyCheck.setOnAction(e -> applyEntryFilter.run());
        entrySearchField.textProperty().addListener((o, ov, nv) -> applyEntryFilter.run());
        refreshAllBtn.setOnAction(e -> reloadMasters.run());

        // Restore saved NavigationManager state
        if (restoredState != null) {
            if (restoredState.get("groupMode") instanceof String && groupModeCombo.getItems().contains(restoredState.get("groupMode"))) {
                groupModeCombo.setValue((String) restoredState.get("groupMode"));
            }
            if (restoredState.get("entrySearch") instanceof String) {
                entrySearchField.setText((String) restoredState.get("entrySearch"));
            }
            if (restoredState.get("selectedMasterSectionKey") instanceof String) {
                selectedSectionKey[0] = (String) restoredState.get("selectedMasterSectionKey");
            }
        }
        reloadMasters.run();
        if (restoredState != null && restoredState.get("selectedMasterId") instanceof String) {
            String mid = (String) restoredState.get("selectedMasterId");
            for (MasterRoutine m : masterTable.getItems()) {
                if (Objects.equals(mid, m.getMasterRoutineId())) {
                    masterTable.getSelectionModel().select(m);
                    break;
                }
            }
        }

        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> st = new HashMap<>();
            MasterRoutine sel = masterTable.getSelectionModel().getSelectedItem();
            if (sel != null) st.put("selectedMasterId", sel.getMasterRoutineId());
            st.put("groupMode", groupModeCombo.getValue());
            st.put("entrySearch", entrySearchField.getText());
            if (selectedSectionKey[0] != null) st.put("selectedMasterSectionKey", selectedSectionKey[0]);
            return st;
        };
        root.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        root.getProperties().put(RoutinePanelHelper.PROP_REFRESH_CALLBACK, reloadMasters);
        return root;
    }

    // =========================================================================
    //  STUDENT PORTAL: STRICT SECTION-LOCKED PERSONALIZED CLASS ROUTINE
    // =========================================================================

    public static VBox buildStudentRoutineView(FileManager fm, Student student, Map<String, Object> restoredState) {
        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        FileManager.StudentRoutineResult data = fm.getAuthorizedStudentRoutine(
                student.getUserId(), student.getUserId());

        // ---- 1. Read-Only Student Section & Semester Identity Banner (NO Section Switcher!) ----
        HBox identityCard = new HBox(12);
        identityCard.setAlignment(Pos.CENTER_LEFT);
        identityCard.getStyleClass().add("card-compact");

        VBox idLeft = new VBox(3);
        Label idTitle = new Label("My Assigned Section Routine");
        idTitle.getStyleClass().add("section-title");
        Label idSub = new Label(data.statusMessage);
        idSub.getStyleClass().add("section-subtitle");
        idSub.setWrapText(true);
        idLeft.getChildren().addAll(idTitle, idSub);
        HBox.setHgrow(idLeft, Priority.ALWAYS);

        String batchBadgeTxt = data.batch.isEmpty() ? "Batch -" : "Batch " + data.batch;
        Label stuIdPill = UiComponentHelper.createStatusBadge("ID: " + nonEmpty(data.student.getStudentId()), "user-pill");
        Label deptPill = UiComponentHelper.createStatusBadge("Dept: " + nonEmpty(data.department), "badge-neutral");
        Label batchSecPill = UiComponentHelper.createStatusBadge(batchBadgeTxt + " • Sec " + nonEmpty(data.section), "badge-cr");
        Label semPill = UiComponentHelper.createStatusBadge("Semester: " + nonEmpty(data.activeSemester), "badge-info");

        identityCard.getChildren().addAll(idLeft, stuIdPill, deptPill, batchSecPill, semPill);
        root.getChildren().add(identityCard);

        // ---- Empty State when no published routine exists for student's section ----
        if (data.slots.isEmpty()) {
            VBox emptyCard = new VBox(14);
            emptyCard.getStyleClass().add("card");
            VBox.setVgrow(emptyCard, Priority.ALWAYS);
            emptyCard.setAlignment(Pos.CENTER);
            emptyCard.getChildren().add(UiComponentHelper.createEmptyPlaceholder(
                    "No Published Class Routine Found",
                    "Your assigned timetable (" + batchBadgeTxt + " – Section " + nonEmpty(data.section)
                            + ", " + data.activeSemester + ") has not been published by Administration yet."));
            root.getChildren().add(emptyCard);
            return root;
        }

        LocalDate today = LocalDate.now();
        LocalTime nowTime = LocalTime.now();

        // ---- 2. Today's Schedule & Upcoming Classes Split Row ----
        HBox topRow = new HBox(14);

        VBox todayCard = new VBox(8);
        todayCard.getStyleClass().add("card-compact");
        HBox.setHgrow(todayCard, Priority.ALWAYS);
        todayCard.setPrefWidth(480);

        HBox todayHdr = new HBox(8);
        todayHdr.setAlignment(Pos.CENTER_LEFT);
        Label todayLbl = new Label("Today's Classes (" + today.format(DateTimeFormatter.ofPattern("EEEE, MMM dd")) + ")");
        todayLbl.getStyleClass().add("section-title");
        Region tSp = new Region();
        HBox.setHgrow(tSp, Priority.ALWAYS);
        todayHdr.getChildren().addAll(todayLbl, tSp);
        todayCard.getChildren().add(todayHdr);

        List<RoutineClassSlot> todaySlots = new ArrayList<>();
        for (RoutineClassSlot s : data.slots) {
            if (s.matchesDate(today)) todaySlots.add(s);
        }
        sortSlotsByTime(todaySlots);

        if (todaySlots.isEmpty()) {
            Label noToday = new Label("No regular classes scheduled for today (" + today.getDayOfWeek() + ").");
            noToday.getStyleClass().add("muted-label");
            noToday.setWrapText(true);
            todayCard.getChildren().add(noToday);
        } else {
            VBox todayList = new VBox(6);
            for (RoutineClassSlot sl : todaySlots) {
                todayList.getChildren().add(buildTodaySlotBanner(sl, today, nowTime));
            }
            ScrollPane spToday = new ScrollPane(todayList);
            spToday.setFitToWidth(true);
            spToday.setPrefHeight(130);
            spToday.setMaxHeight(145);
            spToday.getStyleClass().add("erp-scroll");
            todayCard.getChildren().add(spToday);
        }

        VBox upcomingCard = new VBox(8);
        upcomingCard.getStyleClass().add("card-compact");
        HBox.setHgrow(upcomingCard, Priority.ALWAYS);
        upcomingCard.setPrefWidth(480);

        Label upLbl = new Label("Upcoming Classes (Next Scheduled)");
        upLbl.getStyleClass().add("section-title");
        upcomingCard.getChildren().add(upLbl);

        List<UpcomingClassItem> upcoming = collectUpcomingClasses(data.slots, today, nowTime, 6);
        if (upcoming.isEmpty()) {
            Label noUp = new Label("No upcoming classes found within the next 7 days.");
            noUp.getStyleClass().add("muted-label");
            upcomingCard.getChildren().add(noUp);
        } else {
            VBox upList = new VBox(6);
            for (UpcomingClassItem item : upcoming) {
                upList.getChildren().add(buildUpcomingCard(item));
            }
            ScrollPane spUp = new ScrollPane(upList);
            spUp.setFitToWidth(true);
            spUp.setPrefHeight(130);
            spUp.setMaxHeight(145);
            spUp.getStyleClass().add("erp-scroll");
            upcomingCard.getChildren().add(spUp);
        }

        topRow.getChildren().addAll(todayCard, upcomingCard);
        root.getChildren().add(topRow);

        // ---- 3. Responsive Weekly Timetable Grid & Day-Wise Class Table ----
        VBox timetableCard = new VBox(10);
        timetableCard.getStyleClass().add("card");
        VBox.setVgrow(timetableCard, Priority.ALWAYS);

        HBox modeBar = new HBox(8);
        modeBar.setAlignment(Pos.CENTER_LEFT);
        Button btnGrid = new Button("Weekly Timetable Grid");
        Button btnTable = new Button("Day-Wise Schedule List");
        btnGrid.getStyleClass().add("filter-pill-active");
        btnTable.getStyleClass().add("filter-pill");

        Region mSp = new Region();
        HBox.setHgrow(mSp, Priority.ALWAYS);

        ComboBox<String> dayFilterCombo = new ComboBox<>(FXCollections.observableArrayList(
                "All Days", "Today", "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"));
        dayFilterCombo.setValue("All Days");
        dayFilterCombo.setPrefWidth(135);

        modeBar.getChildren().addAll(btnGrid, btnTable, mSp, new Label("Filter Day:"), dayFilterCombo);

        StackPane viewStack = new StackPane();
        VBox.setVgrow(viewStack, Priority.ALWAYS);

        // Weekly Grid Layout (Responsive columns, highlights Today + Ongoing classes)
        GridPane weekGrid = new GridPane();
        weekGrid.setHgap(8);
        weekGrid.setVgap(8);
        List<DayOfWeek> activeDays = new ArrayList<>();
        for (DayOfWeek dow : DISPLAY_DAYS) {
            boolean hasAny = data.slots.stream().anyMatch(sl -> sl.getDayOfWeek() == dow);
            if (dow != DayOfWeek.FRIDAY || hasAny) activeDays.add(dow);
        }
        for (int i = 0; i < activeDays.size(); i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / activeDays.size());
            cc.setHgrow(Priority.ALWAYS);
            weekGrid.getColumnConstraints().add(cc);
        }
        RowConstraints rc = new RowConstraints();
        rc.setVgrow(Priority.ALWAYS);
        weekGrid.getRowConstraints().add(rc);

        for (int col = 0; col < activeDays.size(); col++) {
            DayOfWeek dow = activeDays.get(col);
            boolean isTodayCol = (dow == today.getDayOfWeek());

            VBox dayCol = new VBox(8);
            dayCol.getStyleClass().add(isTodayCol ? "timetable-day-col-today" : "timetable-day-col");
            dayCol.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

            HBox dayColHdr = new HBox(6);
            dayColHdr.setAlignment(Pos.CENTER_LEFT);
            Label dh = new Label(dow.name().charAt(0) + dow.name().substring(1).toLowerCase(Locale.ROOT));
            dh.getStyleClass().add("timetable-day-header");
            dayColHdr.getChildren().add(dh);
            if (isTodayCol) {
                Label tPill = UiComponentHelper.createStatusBadge("TODAY", "badge-info");
                dayColHdr.getChildren().add(tPill);
            }
            dayCol.getChildren().add(dayColHdr);

            List<RoutineClassSlot> daySlots = new ArrayList<>();
            for (RoutineClassSlot s : data.slots) {
                if (s.getDayOfWeek() == dow || (isTodayCol && s.matchesDate(today) && !daySlots.contains(s))) {
                    daySlots.add(s);
                }
            }
            sortSlotsByTime(daySlots);

            if (daySlots.isEmpty()) {
                Label offLbl = new Label("No Classes");
                offLbl.getStyleClass().add("muted-label");
                dayCol.getChildren().add(offLbl);
            } else {
                for (RoutineClassSlot sl : daySlots) {
                    dayCol.getChildren().add(buildWeeklyClassBlock(sl, today, nowTime));
                }
            }
            weekGrid.add(dayCol, col, 0);
        }

        ScrollPane weekScroll = new ScrollPane(weekGrid);
        weekScroll.setFitToWidth(true);
        weekScroll.setFitToHeight(true);
        weekScroll.getStyleClass().add("erp-scroll");

        // Structured Day-wise Schedule Table
        TableView<RoutineClassSlot> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Classes Match Day Filter",
                "Try selecting 'All Days' above."));

        TableColumn<RoutineClassSlot, String> tcDay = new TableColumn<>("Day / Date");
        tcDay.setPrefWidth(95);
        tcDay.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getScheduleDisplayLabel()));

        TableColumn<RoutineClassSlot, String> tcTime = new TableColumn<>("Time");
        tcTime.setPrefWidth(135);
        tcTime.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimeRangeDisplay()));

        TableColumn<RoutineClassSlot, String> tcCode = new TableColumn<>("Course Code");
        tcCode.setPrefWidth(95);
        tcCode.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getCourseCode())));

        TableColumn<RoutineClassSlot, String> tcName = new TableColumn<>("Course Name");
        tcName.setPrefWidth(195);
        tcName.setCellValueFactory(c -> {
            RoutineClassSlot sl = c.getValue();
            String cn = sl.getCourseName();
            if (cn.isEmpty() && sl.getCourseId() != null) {
                Course mc = fm.findCourseById(sl.getCourseId());
                if (mc != null) cn = mc.getCourseName();
            }
            return new SimpleStringProperty(nonEmpty(cn));
        });

        TableColumn<RoutineClassSlot, String> tcFac = new TableColumn<>("Faculty");
        tcFac.setPrefWidth(160);
        tcFac.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getFacultyName())));

        TableColumn<RoutineClassSlot, String> tcRoom = new TableColumn<>("Room");
        tcRoom.setPrefWidth(90);
        tcRoom.setCellValueFactory(c -> new SimpleStringProperty(nonEmpty(c.getValue().getRoom())));

        TableColumn<RoutineClassSlot, RoutineClassSlot> tcState = new TableColumn<>("Live Status");
        tcState.setPrefWidth(115);
        tcState.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        tcState.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(RoutineClassSlot sl, boolean empty) {
                super.updateItem(sl, empty);
                if (empty || sl == null) { setGraphic(null); return; }
                String st = classifySlotLiveStatus(sl, today, nowTime);
                String cls = switch (st) {
                    case "ONGOING" -> "ongoing-pill";
                    case "UPCOMING" -> "badge-info";
                    case "COMPLETED" -> "badge-neutral";
                    default -> "badge-success";
                };
                String lbl = switch (st) {
                    case "ONGOING" -> "ONGOING NOW";
                    case "UPCOMING" -> "UPCOMING TODAY";
                    case "COMPLETED" -> "COMPLETED";
                    default -> "SCHEDULED";
                };
                setGraphic(UiComponentHelper.createStatusBadge(lbl, cls));
            }
        });
        table.getColumns().addAll(List.of(tcDay, tcTime, tcCode, tcName, tcFac, tcRoom, tcState));

        Runnable refreshDayTable = () -> {
            String f = dayFilterCombo.getValue();
            List<RoutineClassSlot> rows = new ArrayList<>();
            for (RoutineClassSlot s : data.slots) {
                if ("All Days".equals(f)) {
                    rows.add(s);
                } else if ("Today".equals(f)) {
                    if (s.matchesDate(today)) rows.add(s);
                } else {
                    DayOfWeek target = com.diu.portal.repository.RoutineFileParser.parseDayOfWeek(f);
                    if (target != null && s.getDayOfWeek() == target) rows.add(s);
                }
            }
            rows.sort(Comparator.comparingInt((RoutineClassSlot s) -> daySortOrder(s.getDayOfWeek()))
                    .thenComparingInt(s -> safeStartMins(s.getStartTime())));
            table.setItems(FXCollections.observableArrayList(rows));
        };

        final String[] mode = {"GRID"};
        Runnable switchViewMode = () -> {
            boolean isTable = "TABLE".equals(mode[0]);
            weekScroll.setVisible(!isTable);
            weekScroll.setManaged(!isTable);
            table.setVisible(isTable);
            table.setManaged(isTable);
            dayFilterCombo.setDisable(!isTable);
            btnGrid.getStyleClass().setAll(isTable ? "filter-pill" : "filter-pill-active");
            btnTable.getStyleClass().setAll(isTable ? "filter-pill-active" : "filter-pill");
        };

        btnGrid.setOnAction(e -> { mode[0] = "GRID"; switchViewMode.run(); });
        btnTable.setOnAction(e -> { mode[0] = "TABLE"; switchViewMode.run(); refreshDayTable.run(); });
        dayFilterCombo.setOnAction(e -> refreshDayTable.run());

        viewStack.getChildren().addAll(weekScroll, table);
        timetableCard.getChildren().addAll(modeBar, viewStack);
        root.getChildren().add(timetableCard);

        if (restoredState != null) {
            if (restoredState.get("stuViewMode") instanceof String) {
                mode[0] = (String) restoredState.get("stuViewMode");
            }
            if (restoredState.get("stuDayFilter") instanceof String
                    && dayFilterCombo.getItems().contains(restoredState.get("stuDayFilter"))) {
                dayFilterCombo.setValue((String) restoredState.get("stuDayFilter"));
            }
        }
        refreshDayTable.run();
        switchViewMode.run();

        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> st = new HashMap<>();
            st.put("stuViewMode", mode[0]);
            st.put("stuDayFilter", dayFilterCombo.getValue());
            return st;
        };
        root.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        return root;
    }

    // =========================================================================
    //  SHARED LIVE CLASSIFICATION & COMPACT SUBCOMPONENTS
    // =========================================================================

    public static final class UpcomingClassItem {
        public final LocalDate date;
        public final RoutineClassSlot slot;
        public UpcomingClassItem(LocalDate date, RoutineClassSlot slot) {
            this.date = date;
            this.slot = slot;
        }
    }

    public static String classifySlotLiveStatus(RoutineClassSlot sl, LocalDate today, LocalTime nowTime) {
        if (sl == null || today == null || nowTime == null || !sl.matchesDate(today)) {
            return "SCHEDULED";
        }
        int[] range = MasterRoutineExtractor.parseTimeRangeMinutes(sl.getStartTime(), sl.getEndTime());
        if (range == null) return "UPCOMING";
        int nowMins = nowTime.getHour() * 60 + nowTime.getMinute();
        if (nowMins >= range[0] && nowMins <= range[1]) return "ONGOING";
        if (nowMins < range[0]) return "UPCOMING";
        return "COMPLETED";
    }

    public static List<UpcomingClassItem> collectUpcomingClasses(List<RoutineClassSlot> slots,
                                                                 LocalDate today,
                                                                 LocalTime nowTime,
                                                                 int limit) {
        List<UpcomingClassItem> result = new ArrayList<>();
        if (slots == null || slots.isEmpty()) return result;
        int nowMins = nowTime.getHour() * 60 + nowTime.getMinute();

        for (int offset = 0; offset <= 7; offset++) {
            LocalDate d = today.plusDays(offset);
            List<RoutineClassSlot> matches = new ArrayList<>();
            for (RoutineClassSlot s : slots) {
                if (!s.matchesDate(d)) continue;
                if (offset == 0) {
                    int[] r = MasterRoutineExtractor.parseTimeRangeMinutes(s.getStartTime(), s.getEndTime());
                    if (r != null && nowMins > r[1]) continue; // Already finished today
                }
                matches.add(s);
            }
            sortSlotsByTime(matches);
            for (RoutineClassSlot s : matches) {
                result.add(new UpcomingClassItem(d, s));
                if (result.size() >= limit) return result;
            }
        }
        return result;
    }

    public static void sortSlotsByTime(List<RoutineClassSlot> list) {
        list.sort(Comparator.comparingInt(s -> safeStartMins(s.getStartTime())));
    }

    private static int safeStartMins(String t) {
        int m = MasterRoutineExtractor.parseTimeToMinutes(t);
        return m >= 0 ? m : 9999;
    }

    private static int daySortOrder(DayOfWeek d) {
        if (d == null) return 99;
        for (int i = 0; i < DISPLAY_DAYS.length; i++) {
            if (DISPLAY_DAYS[i] == d) return i;
        }
        return 99;
    }

    private static HBox buildTodaySlotBanner(RoutineClassSlot sl, LocalDate today, LocalTime nowTime) {
        String st = classifySlotLiveStatus(sl, today, nowTime);
        boolean live = "ONGOING".equals(st);
        VBox box = new VBox(2);
        HBox.setHgrow(box, Priority.ALWAYS);

        Label title = new Label(nonEmpty(sl.getCourseCode())
                + (sl.getCourseName().isEmpty() ? "" : " — " + sl.getCourseName()));
        title.getStyleClass().add("field-label");
        Label meta = new Label(sl.getTimeRangeDisplay() + "  •  Room: " + nonEmpty(sl.getRoom())
                + (sl.getFacultyName().isEmpty() ? "" : "  •  " + sl.getFacultyName()));
        meta.getStyleClass().add("muted-label");
        box.getChildren().addAll(title, meta);

        String pillCls = live ? "ongoing-pill" : ("UPCOMING".equals(st) ? "badge-info" : "badge-neutral");
        String pillTxt = live ? "ONGOING NOW" : ("UPCOMING".equals(st) ? "UPCOMING" : "DONE");
        Label statusLbl = UiComponentHelper.createStatusBadge(pillTxt, pillCls);

        HBox row = new HBox(10, box, statusLbl);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add(live ? "timetable-class-live" : "timetable-class-block");
        return row;
    }

    private static HBox buildUpcomingCard(UpcomingClassItem item) {
        RoutineClassSlot sl = item.slot;
        String dayTag = item.date.equals(LocalDate.now()) ? "Today"
                : (item.date.equals(LocalDate.now().plusDays(1)) ? "Tomorrow"
                : item.date.format(DateTimeFormatter.ofPattern("EEE, MMM dd")));

        VBox box = new VBox(2);
        HBox.setHgrow(box, Priority.ALWAYS);
        Label t = new Label(nonEmpty(sl.getCourseCode()) + " [" + dayTag + " • " + sl.getTimeRangeDisplay() + "]");
        t.getStyleClass().add("field-label");
        Label m = new Label((sl.getCourseName().isEmpty() ? "" : sl.getCourseName() + "  •  ")
                + "Room: " + nonEmpty(sl.getRoom())
                + (sl.getFacultyName().isEmpty() ? "" : "  •  " + sl.getFacultyName()));
        m.getStyleClass().add("muted-label");
        box.getChildren().addAll(t, m);

        HBox row = new HBox(8, box, UiComponentHelper.createStatusBadge(nonEmpty(sl.getRoom()), "badge-neutral"));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("timetable-class-block");
        return row;
    }

    private static VBox buildWeeklyClassBlock(RoutineClassSlot sl, LocalDate today, LocalTime nowTime) {
        boolean live = "ONGOING".equals(classifySlotLiveStatus(sl, today, nowTime));
        VBox card = new VBox(3);
        card.getStyleClass().add(live ? "timetable-class-live" : "timetable-class-block");

        HBox top = new HBox(6);
        top.setAlignment(Pos.CENTER_LEFT);
        Label code = new Label(nonEmpty(sl.getCourseCode()));
        code.getStyleClass().add("field-label");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        top.getChildren().addAll(code, sp);
        if (live) {
            top.getChildren().add(UiComponentHelper.createStatusBadge("LIVE", "ongoing-pill"));
        } else {
            top.getChildren().add(UiComponentHelper.createStatusBadge(nonEmpty(sl.getRoom()), "badge-info"));
        }

        card.getChildren().add(top);
        if (!sl.getCourseName().isEmpty()) {
            Label cn = new Label(sl.getCourseName());
            cn.getStyleClass().add("muted-label");
            cn.setWrapText(true);
            card.getChildren().add(cn);
        }
        Label timeLbl = new Label(sl.getTimeRangeDisplay());
        timeLbl.getStyleClass().add("muted-label");
        card.getChildren().add(timeLbl);
        if (!sl.getFacultyName().isEmpty()) {
            Label facLbl = new Label(sl.getFacultyName());
            facLbl.getStyleClass().add("muted-label");
            facLbl.setWrapText(true);
            card.getChildren().add(facLbl);
        }
        return card;
    }

    private static VBox buildSectionPreviewCard(String title, String sub, String status, boolean active, Runnable onClick) {
        VBox card = new VBox(3);
        card.getStyleClass().add(active ? "section-preview-card-active" : "section-preview-card");
        card.setMinWidth(175);

        HBox top = new HBox(6);
        top.setAlignment(Pos.CENTER_LEFT);
        Label tLbl = new Label(title);
        tLbl.getStyleClass().add("field-label");
        String cls = SectionRoutine.PUB_PUBLISHED.equalsIgnoreCase(status)
                ? "badge-success" : "badge-warning";
        top.getChildren().addAll(tLbl, UiComponentHelper.createStatusBadge(status, cls));

        Label sLbl = new Label(sub);
        sLbl.getStyleClass().add("muted-label");
        card.getChildren().addAll(top, sLbl);
        card.setOnMouseClicked(e -> onClick.run());
        return card;
    }

    private static void showEditMasterEntryDialog(FileManager fm,
                                                  User adminUser,
                                                  String masterRoutineId,
                                                  MasterRoutineEntry existing,
                                                  Runnable onSaved) {
        Dialog<Boolean> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle(existing.getEntryId() == null ? "Add Routine Entry" : "Review / Fix Routine Entry");
        dialog.setHeaderText("Verify Batch, Section, Course, Faculty, Day/Date, Time & Room");

        ButtonType saveBtn = new ButtonType("Save & Verify", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(16));

        TextField batchF = new TextField(existing.getBatch());
        batchF.setPromptText("e.g. 252");
        TextField secF = new TextField(existing.getSection());
        secF.setPromptText("e.g. A or 69_N");

        ComboBox<Course> dbCourseCombo = new ComboBox<>(FXCollections.observableArrayList(fm.loadCourses()));
        dbCourseCombo.setPromptText("Optional link to DB course");
        for (Course c : dbCourseCombo.getItems()) {
            if (Objects.equals(c.getCourseId(), existing.getCourseId())) {
                dbCourseCombo.setValue(c);
                break;
            }
        }
        TextField codeF = new TextField(existing.getCourseCode());
        codeF.setPromptText("e.g. CSE221");
        TextField cnameF = new TextField(existing.getCourseName());
        cnameF.setPromptText("e.g. Object Oriented Programming");

        ComboBox<Faculty> dbFacCombo = new ComboBox<>(FXCollections.observableArrayList(fm.loadFaculty()));
        dbFacCombo.setPromptText("Optional link to DB faculty");
        for (Faculty f : dbFacCombo.getItems()) {
            if (Objects.equals(f.getUserId(), existing.getFacultyUserId())) {
                dbFacCombo.setValue(f);
                break;
            }
        }
        TextField facIdF = new TextField(existing.getFacultyId());
        TextField facNameF = new TextField(existing.getFacultyName());

        dbCourseCombo.setOnAction(e -> {
            Course c = dbCourseCombo.getValue();
            if (c != null) {
                codeF.setText(c.getCourseCode());
                cnameF.setText(c.getCourseName());
            }
        });
        dbFacCombo.setOnAction(e -> {
            Faculty f = dbFacCombo.getValue();
            if (f != null) {
                facIdF.setText(f.getFacultyId());
                facNameF.setText(f.getName());
            }
        });

        ComboBox<DayOfWeek> dayCombo = new ComboBox<>(FXCollections.observableArrayList(
                DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY));
        dayCombo.setValue(existing.getDayOfWeek() != null ? existing.getDayOfWeek() : DayOfWeek.SUNDAY);
        TextField dateF = new TextField(existing.getSpecificDate());
        dateF.setPromptText("Optional YYYY-MM-DD");
        TextField startF = new TextField(existing.getStartTime().isEmpty() ? "08:30 AM" : existing.getStartTime());
        TextField endF = new TextField(existing.getEndTime().isEmpty() ? "10:00 AM" : existing.getEndTime());
        TextField roomF = new TextField(existing.getRoom());
        CheckBox confirmCheck = new CheckBox("Confirm entry accurate (Admin Verified)");
        confirmCheck.setSelected(true);

        grid.add(new Label("Batch *:"), 0, 0);          grid.add(batchF, 1, 0);
        grid.add(new Label("Section *:"), 0, 1);        grid.add(secF, 1, 1);
        grid.add(new Label("Link DB Course:"), 0, 2);   grid.add(dbCourseCombo, 1, 2);
        grid.add(new Label("Course Code *:"), 0, 3);    grid.add(codeF, 1, 3);
        grid.add(new Label("Course Name:"), 0, 4);      grid.add(cnameF, 1, 4);
        grid.add(new Label("Link DB Faculty:"), 0, 5);  grid.add(dbFacCombo, 1, 5);
        grid.add(new Label("Faculty ID:"), 0, 6);       grid.add(facIdF, 1, 6);
        grid.add(new Label("Faculty Name:"), 0, 7);     grid.add(facNameF, 1, 7);
        grid.add(new Label("Weekly Day:"), 0, 8);       grid.add(dayCombo, 1, 8);
        grid.add(new Label("Exact Date:"), 0, 9);       grid.add(dateF, 1, 9);
        grid.add(new Label("Start Time *:"), 0, 10);    grid.add(startF, 1, 10);
        grid.add(new Label("End Time:"), 0, 11);        grid.add(endF, 1, 11);
        grid.add(new Label("Room *:"), 0, 12);          grid.add(roomF, 1, 12);
        grid.add(confirmCheck, 0, 13, 2, 1);
        dialog.getDialogPane().setContent(grid);

        Button okNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        okNode.getStyleClass().add("btn-primary");
        dialog.setResultConverter(b -> b == saveBtn);

        dialog.showAndWait().ifPresent(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                existing.setMasterRoutineId(masterRoutineId);
                existing.setBatch(MasterRoutineEntry.normalizeBatch(batchF.getText()));
                existing.setSection(MasterRoutineEntry.normalizeSection(secF.getText()));
                Course c = dbCourseCombo.getValue();
                existing.setCourseId(c != null ? c.getCourseId() : null);
                existing.setCourseCode(codeF.getText().trim().toUpperCase(Locale.ROOT));
                existing.setCourseName(cnameF.getText().trim());
                Faculty f = dbFacCombo.getValue();
                existing.setFacultyUserId(f != null ? f.getUserId() : null);
                existing.setFacultyId(facIdF.getText().trim());
                existing.setFacultyName(facNameF.getText().trim());
                String specDate = dateF.getText().trim();
                existing.setSpecificDate(specDate);
                existing.setDayOfWeek(specDate.isEmpty() ? dayCombo.getValue() : null);
                existing.setStartTime(startF.getText().trim());
                existing.setEndTime(endF.getText().trim());
                existing.setRoom(roomF.getText().trim());
                existing.setAdminConfirmed(confirmCheck.isSelected());
                fm.addOrUpdateMasterEntry(adminUser.getUserId(), existing);
                onSaved.run();
            }
        });
    }

    private static boolean matchesGroupFilter(MasterRoutineEntry e, String mode, String val) {
        if ("Batch-wise Grouping".equals(mode)) return ("Batch " + e.getBatch()).equalsIgnoreCase(val);
        if ("Faculty-wise Grouping".equals(mode)) {
            String fn = e.getFacultyName().isEmpty() ? "(Unassigned Faculty)" : e.getFacultyName();
            return fn.equalsIgnoreCase(val);
        }
        if ("Course-wise Grouping".equals(mode)) {
            return (e.getCourseCode() + (e.getCourseName().isEmpty() ? "" : " — " + e.getCourseName())).equalsIgnoreCase(val);
        }
        return e.getDisplayBatchSection().equalsIgnoreCase(val);
    }

    private static FileChooser createMasterFileChooser() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Complete Department Semester Master Routine");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Supported Routine Files (Excel, PDF, Images, CSV/TXT)",
                        "*.xlsx", "*.xls", "*.xml", "*.pdf", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.bmp", "*.csv", "*.tsv", "*.txt"),
                new FileChooser.ExtensionFilter("Excel Workbooks", "*.xlsx", "*.xls"),
                new FileChooser.ExtensionFilter("PDF Documents", "*.pdf"),
                new FileChooser.ExtensionFilter("Images (OCR)", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.bmp"),
                new FileChooser.ExtensionFilter("CSV / Text", "*.csv", "*.tsv", "*.txt")
        );
        File init = com.diu.portal.repository.FileManager.getDataDirectory();
        if (init.exists()) fc.setInitialDirectory(init);
        return fc;
    }

    private static VBox labeled(String title, Node control) {
        Label l = new Label(title);
        l.getStyleClass().add("field-label");
        return new VBox(4, l, control);
    }

    private static void setBanner(Label banner, boolean ok, String msg) {
        banner.getStyleClass().setAll(ok ? "hint-banner" : "error-banner");
        banner.setText(msg != null ? msg : "");
        banner.setVisible(true);
        banner.setManaged(true);
    }

    private static String nonEmpty(String s) {
        return (s != null && !s.trim().isEmpty()) ? s : "-";
    }

    private static String nonEmptyOrEmpty(String s) {
        return s != null ? s : "";
    }
}
