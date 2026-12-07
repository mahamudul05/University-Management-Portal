package com.diu.portal.controller;

import com.diu.portal.model.Course;
import com.diu.portal.model.Faculty;
import com.diu.portal.model.FacultyRoutine;
import com.diu.portal.model.RoutineClassSlot;
import com.diu.portal.model.Student;
import com.diu.portal.model.User;
import com.diu.portal.repository.FileManager;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;

import java.awt.Desktop;
import java.io.File;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * ProfileManagementHelper — UI builders for:
 *   1. Student Self-Service Profile (Profile Picture upload/preview/replace/remove, Phone/Personal Edit, Read-Only Academic Info)
 *   2. Faculty Self-Service Profile (Profile Picture management, Phone/Office/Bio Edit, Admin-Controlled Courses/Sections, Live Teaching Schedule)
 *   3. Admin Faculty Profile & Centralized Faculty Routine Management (Contact Update, Course/Section Assignment, Routine Upload/Edit/Delete/Replace -> Auto-Synced to Students)
 */
public final class ProfileManagementHelper {

    private static final List<DayOfWeek> WEEK_DAYS = List.of(
            DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    );

    private ProfileManagementHelper() {
    }

    // =========================================================================
    //  1. SHARED PROFILE PICTURE UPLOAD / PREVIEW / REPLACE / REMOVE FLOW
    // =========================================================================

    public static void startProfilePictureUploadFlow(FileManager fm,
                                                     User user,
                                                     boolean greenAccent,
                                                     Node ownerNode,
                                                     Runnable onChanged) {
        if (fm == null || user == null) return;
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Profile Picture (JPG, JPEG, PNG — max 5 MB)");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files (*.jpg, *.jpeg, *.png)", "*.jpg", "*.jpeg", "*.png"));
        File chosen = fc.showOpenDialog(ownerNode != null && ownerNode.getScene() != null
                ? ownerNode.getScene().getWindow() : null);
        if (chosen == null) return;

        showProfilePicturePreviewDialog(fm, user, chosen, greenAccent, onChanged);
    }

    public static void showProfilePicturePreviewDialog(FileManager fm,
                                                       User user,
                                                       File chosenFile,
                                                       boolean greenAccent,
                                                       Runnable onChanged) {
        if (chosenFile == null) return;
        String lower = chosenFile.getName().toLowerCase(Locale.ROOT);
        if (!(lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png"))) {
            showAlert(Alert.AlertType.ERROR, "Invalid Image Format", "Please choose a JPG, JPEG, or PNG file.");
            return;
        }
        if (chosenFile.length() <= 0 || chosenFile.length() > FileManager.MAX_PROFILE_IMAGE_BYTES) {
            showAlert(Alert.AlertType.ERROR, "Invalid Image Size", "Image must be non-empty and at most 5 MB.");
            return;
        }

        Image previewImg = UiComponentHelper.loadValidProfileImage(chosenFile.getAbsolutePath(), 240);
        if (previewImg == null) {
            showAlert(Alert.AlertType.ERROR, "Corrupt Image", "Could not read preview of selected image file.");
            return;
        }

        Dialog<Boolean> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Preview Profile Picture");
        dialog.setHeaderText("Review your profile picture before saving");

        ButtonType saveBtn = new ButtonType("Save Profile Picture", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        VBox content = new VBox(12);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(18));
        content.setPrefWidth(360);

        Label currentLbl = new Label("New Avatar Preview");
        currentLbl.getStyleClass().add("section-title");

        ImageView iv = new ImageView(previewImg);
        double side = Math.min(previewImg.getWidth(), previewImg.getHeight());
        iv.setViewport(new Rectangle2D(
                (previewImg.getWidth() - side) / 2.0,
                (previewImg.getHeight() - side) / 2.0, side, side));
        iv.setFitWidth(120);
        iv.setFitHeight(120);
        iv.setPreserveRatio(false);
        iv.setClip(new Circle(60, 60, 60));

        Label meta = new Label(chosenFile.getName() + " (" + Math.max(1, chosenFile.length() / 1024) + " KB)");
        meta.getStyleClass().add("muted-label");

        Label hint = new Label("This circular avatar will replace your existing icon across your portal.");
        hint.getStyleClass().add("muted-label");
        hint.setWrapText(true);

        content.getChildren().addAll(currentLbl, iv, meta, hint);
        dialog.getDialogPane().setContent(content);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        dialog.setResultConverter(b -> b == saveBtn);

        dialog.showAndWait().ifPresent(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                try {
                    fm.uploadProfilePicture(user.getUserId(), user.getUserId(), chosenFile);
                    if (onChanged != null) onChanged.run();
                    showAlert(Alert.AlertType.INFORMATION, "Profile Picture Updated",
                            "Your profile picture has been saved successfully.");
                } catch (Exception ex) {
                    showAlert(Alert.AlertType.ERROR, "Upload Failed", ex.getMessage());
                }
            }
        });
    }

    // =========================================================================
    //  2. STUDENT SELF-SERVICE PROFILE (ZERO INLINE TEXT-INPUTS ON PANEL)
    // =========================================================================

    public static VBox buildStudentSelfProfilePane(FileManager fm,
                                                   Student student,
                                                   Runnable onProfileChanged,
                                                   Runnable onChangePassword) {
        Student fresh = fm.findStudentById(student.getUserId());
        Student stu = fresh != null ? fresh : student;
        List<Course> enrolled = fm.getCoursesForStudent(stu.getUserId());

        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        // Header card with circular avatar + Upload/Preview/Replace/Remove + Edit Profile
        HBox headerCard = new HBox(16);
        headerCard.getStyleClass().add("card");
        headerCard.setAlignment(Pos.CENTER_LEFT);

        Label avatar = UiComponentHelper.createAvatarLabel(stu.getName(), false, 80);
        UiComponentHelper.applyUserAvatarToLabel(avatar, stu, false, 80);

        VBox titleCol = new VBox(4);
        HBox.setHgrow(titleCol, Priority.ALWAYS);
        Label nameLbl = new Label(nonEmptyOrDash(stu.getName()));
        nameLbl.getStyleClass().add("page-title");
        Label idSubLbl = new Label("Student ID: " + nonEmptyOrDash(stu.getStudentId())
                + "  •  Department: " + nonEmptyOrDash(stu.getDepartment())
                + "  •  Program: " + stu.getResolvedProgram());
        idSubLbl.getStyleClass().add("field-label");

        HBox pills = new HBox(8);
        pills.setAlignment(Pos.CENTER_LEFT);
        pills.getChildren().addAll(
                UiComponentHelper.createStatusBadge("Batch " + nonEmptyOrDash(stu.getResolvedSectionBatch()), "badge-info"),
                UiComponentHelper.createStatusBadge("Section " + nonEmptyOrDash(stu.getSection()), "badge-success"),
                UiComponentHelper.createStatusBadge("Semester " + stu.getSemester(), "badge-neutral")
        );
        titleCol.getChildren().addAll(nameLbl, idSubLbl, pills);

        boolean hasPhoto = !stu.getProfileImagePath().isEmpty()
                && UiComponentHelper.loadValidProfileImage(stu.getProfileImagePath(), 64) != null;

        Button uploadPhotoBtn = new Button(hasPhoto ? "Replace Photo" : "Upload Photo");
        uploadPhotoBtn.getStyleClass().add("btn-secondary");
        uploadPhotoBtn.setOnAction(e -> startProfilePictureUploadFlow(fm, stu, false, root, onProfileChanged));

        Button removePhotoBtn = new Button("Remove Photo");
        removePhotoBtn.getStyleClass().add("tbl-btn-delete");
        removePhotoBtn.setVisible(hasPhoto);
        removePhotoBtn.setManaged(hasPhoto);
        removePhotoBtn.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Remove your profile picture and restore the default avatar?", ButtonType.YES, ButtonType.NO);
            LoginController.applyDialogStyle(confirm);
            confirm.setTitle("Remove Profile Picture");
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.YES) {
                    fm.removeProfilePicture(stu.getUserId(), stu.getUserId());
                    if (onProfileChanged != null) onProfileChanged.run();
                }
            });
        });

        Button editProfileBtn = new Button("Edit Profile");
        editProfileBtn.getStyleClass().add("btn-primary");
        editProfileBtn.setOnAction(e -> showStudentEditProfileDialog(fm, stu, onProfileChanged));

        Button changePwdBtn = new Button("Change Password");
        changePwdBtn.getStyleClass().add("btn-secondary");
        changePwdBtn.setOnAction(e -> {
            if (onChangePassword != null) onChangePassword.run();
        });

        HBox actionBtns = new HBox(8, uploadPhotoBtn, removePhotoBtn, editProfileBtn, changePwdBtn);
        actionBtns.setAlignment(Pos.CENTER_RIGHT);

        headerCard.getChildren().addAll(avatar, titleCol, actionBtns);

        // Two cleanly separated detail cards: Personal/Contact (Editable via Dialog) vs Academic (Read-Only)
        HBox detailsRow = new HBox(16);
        VBox.setVgrow(detailsRow, Priority.ALWAYS);

        VBox personalCard = new VBox(12);
        personalCard.getStyleClass().add("card");
        HBox.setHgrow(personalCard, Priority.ALWAYS);
        HBox pHdr = new HBox(8, new Label("Personal & Contact Information"),
                UiComponentHelper.createStatusBadge("Self-Editable Contact", "badge-success"));
        ((Label) pHdr.getChildren().get(0)).getStyleClass().add("section-title");
        pHdr.setAlignment(Pos.CENTER_LEFT);

        GridPane personalGrid = new GridPane();
        personalGrid.setHgap(24);
        personalGrid.setVgap(12);
        addProfileRow(personalGrid, 0, "Full Name:", nonEmptyOrDash(stu.getName()));
        addProfileRow(personalGrid, 1, "Student Email:", nonEmptyOrDash(stu.getEmail()));
        addProfileRow(personalGrid, 2, "Phone Number:", stu.getPhoneNumber().isEmpty() ? "Not Configured (Click Edit Profile)" : stu.getPhoneNumber());
        addProfileRow(personalGrid, 3, "Personal Note:", stu.getPersonalNotes().isEmpty() ? "-" : stu.getPersonalNotes());
        addProfileRow(personalGrid, 4, "Login Username:", nonEmptyOrDash(stu.getUsername()));
        addProfileRow(personalGrid, 5, "Account Role:", "Student");
        personalCard.getChildren().addAll(pHdr, new Separator(), personalGrid);

        VBox academicCard = new VBox(12);
        academicCard.getStyleClass().add("card");
        HBox.setHgrow(academicCard, Priority.ALWAYS);
        HBox aHdr = new HBox(8, new Label("Academic Information"),
                UiComponentHelper.createStatusBadge("Admin-Controlled", "badge-neutral"));
        ((Label) aHdr.getChildren().get(0)).getStyleClass().add("section-title");
        aHdr.setAlignment(Pos.CENTER_LEFT);

        GridPane academicGrid = new GridPane();
        academicGrid.setHgap(24);
        academicGrid.setVgap(12);
        addProfileRow(academicGrid, 0, "Student ID:", nonEmptyOrDash(stu.getStudentId()), "profileStudentId");
        addProfileRow(academicGrid, 1, "Registration No.:", nonEmptyOrDash(stu.getRegistrationNumber()), "profileRegNumber");
        addProfileRow(academicGrid, 2, "Department:", nonEmptyOrDash(stu.getDepartment()), "profileDept");
        addProfileRow(academicGrid, 3, "Program:", stu.getResolvedProgram(), "profileProgram");
        addProfileRow(academicGrid, 4, "Batch:", nonEmptyOrDash(stu.getResolvedSectionBatch()), "profileBatch");
        addProfileRow(academicGrid, 5, "Section:", nonEmptyOrDash(stu.getSection()), "profileSection");
        addProfileRow(academicGrid, 6, "Current Semester:", "Semester " + stu.getSemester(), "profileSemester");
        addProfileRow(academicGrid, 7, "Academic Session:", stu.getResolvedAcademicSession(), "profileSession");
        addProfileRow(academicGrid, 8, "Enrolled Courses:", enrolled.size() + " course(s)", "profileCourseCount");
        academicCard.getChildren().addAll(aHdr, new Separator(), academicGrid);

        detailsRow.getChildren().addAll(personalCard, academicCard);

        root.getChildren().addAll(headerCard, detailsRow);
        return root;
    }

    private static void showStudentEditProfileDialog(FileManager fm, Student student, Runnable onSaved) {
        Dialog<Boolean> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Edit Personal Profile");
        dialog.setHeaderText("Update your phone number and permitted personal details.\nAcademic fields (Student ID, Department, Batch, Section, Semester, Session) are managed by Admin.");

        ButtonType saveBtn = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField phoneField = new TextField(student.getPhoneNumber());
        phoneField.setPromptText("e.g. +8801712345678");
        phoneField.setPrefWidth(280);
        TextField noteField = new TextField(student.getPersonalNotes());
        noteField.setPromptText("Optional emergency contact or bio note");

        Label roInfo = new Label("Read-Only Academic Record: " + student.getStudentId()
                + " • " + student.getDepartment() + " • Batch " + student.getResolvedSectionBatch()
                + " • Sec " + student.getSection());
        roInfo.getStyleClass().add("muted-label");
        roInfo.setWrapText(true);

        grid.add(new Label("Phone Number:"), 0, 0);     grid.add(phoneField, 1, 0);
        grid.add(new Label("Personal Contact:"), 0, 1); grid.add(noteField, 1, 1);
        grid.add(roInfo, 0, 2, 2, 1);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            if (!User.isValidPhoneNumber(phoneField.getText())) {
                showAlert(Alert.AlertType.ERROR, "Invalid Phone Number",
                        "Enter a valid phone number (7–15 digits, optional +, -, spaces, parentheses).");
                ev.consume();
            }
        });
        dialog.setResultConverter(b -> b == saveBtn);
        dialog.showAndWait().ifPresent(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                try {
                    fm.updateStudentOwnProfile(student.getUserId(), student.getUserId(),
                            phoneField.getText(), noteField.getText());
                    if (onSaved != null) onSaved.run();
                    showAlert(Alert.AlertType.INFORMATION, "Profile Updated",
                            "Your contact information has been saved.");
                } catch (Exception ex) {
                    showAlert(Alert.AlertType.ERROR, "Update Failed", ex.getMessage());
                }
            }
        });
    }

    // =========================================================================
    //  3. FACULTY SELF-SERVICE PROFILE (CONTACT + COURSES + TEACHING SCHEDULE)
    // =========================================================================

    public static VBox buildFacultySelfProfilePane(FileManager fm,
                                                   Faculty faculty,
                                                   Runnable onProfileChanged,
                                                   Runnable onChangePassword) {
        Faculty fresh = fm.findFacultyById(faculty.getUserId());
        Faculty fac = fresh != null ? fresh : faculty;
        List<Course> assignedCourses = fm.getCoursesForFaculty(fac.getUserId());

        Set<String> assignedSections = new LinkedHashSet<>(fac.getAllAssignedSectionTokens());
        for (Course c : assignedCourses) {
            assignedSections.addAll(fm.getAssignedSectionsForFacultyCourse(fac.getUserId(), c));
        }
        List<RoutineClassSlot> teachingSchedule = fm.getRoutineSlotsForFaculty(fac.getUserId(), "All Semesters");

        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        // Header Card
        HBox headerCard = new HBox(16);
        headerCard.getStyleClass().add("card");
        headerCard.setAlignment(Pos.CENTER_LEFT);

        Label avatar = UiComponentHelper.createAvatarLabel(fac.getName(), true, 80);
        UiComponentHelper.applyUserAvatarToLabel(avatar, fac, true, 80);

        VBox titleCol = new VBox(4);
        HBox.setHgrow(titleCol, Priority.ALWAYS);
        Label nameLbl = new Label(nonEmptyOrDash(fac.getName()));
        nameLbl.getStyleClass().add("page-title");
        Label subLbl = new Label("Faculty ID: " + nonEmptyOrDash(fac.getFacultyId())
                + "  •  " + nonEmptyOrDash(fac.getDesignation())
                + "  •  Department: " + nonEmptyOrDash(fac.getDepartment()));
        subLbl.getStyleClass().add("field-label");
        HBox pills = new HBox(8,
                UiComponentHelper.createStatusBadge(assignedCourses.size() + " Assigned Course(s)", "badge-info"),
                UiComponentHelper.createStatusBadge(assignedSections.size() + " Assigned Section(s)", "badge-success"),
                UiComponentHelper.createStatusBadge(teachingSchedule.size() + " Class Slot(s)", "badge-neutral")
        );
        titleCol.getChildren().addAll(nameLbl, subLbl, pills);

        boolean hasPhoto = !fac.getProfileImagePath().isEmpty()
                && UiComponentHelper.loadValidProfileImage(fac.getProfileImagePath(), 64) != null;

        Button uploadPhotoBtn = new Button(hasPhoto ? "Replace Photo" : "Upload Photo");
        uploadPhotoBtn.getStyleClass().add("btn-secondary");
        uploadPhotoBtn.setOnAction(e -> startProfilePictureUploadFlow(fm, fac, true, root, onProfileChanged));

        Button removePhotoBtn = new Button("Remove Photo");
        removePhotoBtn.getStyleClass().add("tbl-btn-delete");
        removePhotoBtn.setVisible(hasPhoto);
        removePhotoBtn.setManaged(hasPhoto);
        removePhotoBtn.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Remove your profile picture and restore the default avatar?", ButtonType.YES, ButtonType.NO);
            LoginController.applyDialogStyle(confirm);
            confirm.setTitle("Remove Profile Picture");
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.YES) {
                    fm.removeProfilePicture(fac.getUserId(), fac.getUserId());
                    if (onProfileChanged != null) onProfileChanged.run();
                }
            });
        });

        Button editProfileBtn = new Button("Edit Profile");
        editProfileBtn.getStyleClass().add("btn-primary");
        editProfileBtn.setOnAction(e -> showFacultyEditProfileDialog(fm, fac, onProfileChanged));

        Button changePwdBtn = new Button("Change Password");
        changePwdBtn.getStyleClass().add("btn-secondary");
        changePwdBtn.setOnAction(e -> {
            if (onChangePassword != null) onChangePassword.run();
        });

        HBox actionBtns = new HBox(8, uploadPhotoBtn, removePhotoBtn, editProfileBtn, changePwdBtn);
        actionBtns.setAlignment(Pos.CENTER_RIGHT);
        headerCard.getChildren().addAll(avatar, titleCol, actionBtns);

        // Two info cards side-by-side
        HBox midRow = new HBox(16);

        VBox contactCard = new VBox(10);
        contactCard.getStyleClass().add("card");
        HBox.setHgrow(contactCard, Priority.ALWAYS);
        HBox cHdr = new HBox(8, new Label("Personal & Contact Information"),
                UiComponentHelper.createStatusBadge("Self-Editable Contact", "badge-success"));
        ((Label) cHdr.getChildren().get(0)).getStyleClass().add("section-title");
        cHdr.setAlignment(Pos.CENTER_LEFT);

        GridPane contactGrid = new GridPane();
        contactGrid.setHgap(20);
        contactGrid.setVgap(10);
        addProfileRow(contactGrid, 0, "Full Name:", nonEmptyOrDash(fac.getName()));
        addProfileRow(contactGrid, 1, "Official Email:", nonEmptyOrDash(fac.getEmail()));
        addProfileRow(contactGrid, 2, "Phone Number:", fac.getPhoneNumber().isEmpty() ? "Not Configured (Click Edit Profile)" : fac.getPhoneNumber());
        addProfileRow(contactGrid, 3, "Office / Room:", fac.getOfficeRoom().isEmpty() ? "-" : fac.getOfficeRoom());
        addProfileRow(contactGrid, 4, "Personal Note:", fac.getPersonalNotes().isEmpty() ? "-" : fac.getPersonalNotes());
        addProfileRow(contactGrid, 5, "Username:", nonEmptyOrDash(fac.getUsername()));
        contactCard.getChildren().addAll(cHdr, new Separator(), contactGrid);

        VBox profCard = new VBox(10);
        profCard.getStyleClass().add("card");
        HBox.setHgrow(profCard, Priority.ALWAYS);
        HBox pHdr = new HBox(8, new Label("Professional & Teaching Load"),
                UiComponentHelper.createStatusBadge("Admin-Controlled", "badge-neutral"));
        ((Label) pHdr.getChildren().get(0)).getStyleClass().add("section-title");
        pHdr.setAlignment(Pos.CENTER_LEFT);

        GridPane profGrid = new GridPane();
        profGrid.setHgap(20);
        profGrid.setVgap(10);
        addProfileRow(profGrid, 0, "Faculty ID:", nonEmptyOrDash(fac.getFacultyId()));
        addProfileRow(profGrid, 1, "Department:", nonEmptyOrDash(fac.getDepartment()));
        addProfileRow(profGrid, 2, "Designation:", nonEmptyOrDash(fac.getDesignation()));

        StringBuilder courseNames = new StringBuilder();
        for (Course c : assignedCourses) {
            if (courseNames.length() > 0) courseNames.append(", ");
            courseNames.append(c.getCourseCode()).append(" (").append(c.getCourseName()).append(")");
        }
        addProfileRow(profGrid, 3, "Assigned Courses:", courseNames.length() > 0 ? courseNames.toString() : "None");
        addProfileRow(profGrid, 4, "Assigned Sections:", assignedSections.isEmpty() ? "None" : String.join(", ", assignedSections));
        profCard.getChildren().addAll(pHdr, new Separator(), profGrid);

        midRow.getChildren().addAll(contactCard, profCard);

        // Live Synchronized Teaching Schedule Card
        VBox schedCard = new VBox(10);
        schedCard.getStyleClass().add("card");
        VBox.setVgrow(schedCard, Priority.ALWAYS);

        HBox sHdr = new HBox(10);
        sHdr.setAlignment(Pos.CENTER_LEFT);
        Label sTitle = new Label("Current Teaching Schedule");
        sTitle.getStyleClass().add("section-title");
        Label sSub = new Label("Automatically synchronized with Admin's Centralized Faculty Routine");
        sSub.getStyleClass().add("section-subtitle");
        VBox sTitleCol = new VBox(2, sTitle, sSub);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        TableView<RoutineClassSlot> schedTable = new TableView<>();
        schedTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        schedTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Teaching Schedule Uploaded Yet",
                "Once Administration uploads or assigns your class routine, your slots appear here automatically."));
        schedTable.setPrefHeight(260);
        VBox.setVgrow(schedTable, Priority.ALWAYS);

        TableColumn<RoutineClassSlot, String> colCode = new TableColumn<>("Code");
        colCode.setPrefWidth(80);
        colCode.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getCourseCode())));
        TableColumn<RoutineClassSlot, String> colTitle = new TableColumn<>("Course Title");
        colTitle.setPrefWidth(190);
        colTitle.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getCourseName())));
        TableColumn<RoutineClassSlot, String> colSec = new TableColumn<>("Section");
        colSec.setPrefWidth(85);
        colSec.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getDisplayBatchSection())));
        TableColumn<RoutineClassSlot, String> colDay = new TableColumn<>("Day / Date");
        colDay.setPrefWidth(95);
        colDay.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getScheduleDisplayLabel()));
        TableColumn<RoutineClassSlot, String> colTime = new TableColumn<>("Time");
        colTime.setPrefWidth(130);
        colTime.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimeRangeDisplay()));
        TableColumn<RoutineClassSlot, String> colRoom = new TableColumn<>("Room");
        colRoom.setPrefWidth(85);
        colRoom.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getRoom())));
        TableColumn<RoutineClassSlot, String> colSem = new TableColumn<>("Semester / Session");
        colSem.setPrefWidth(150);
        colSem.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmptyOrDash(c.getValue().getSemester())
                        + (!c.getValue().getAcademicSession().isEmpty() ? " • " + c.getValue().getAcademicSession() : "")));

        schedTable.getColumns().addAll(List.of(colCode, colTitle, colSec, colDay, colTime, colRoom, colSem));
        schedTable.setItems(FXCollections.observableArrayList(teachingSchedule));

        sHdr.getChildren().addAll(sTitleCol, sp);
        schedCard.getChildren().addAll(sHdr, schedTable);

        root.getChildren().addAll(headerCard, midRow, schedCard);
        return root;
    }

    private static void showFacultyEditProfileDialog(FileManager fm, Faculty faculty, Runnable onSaved) {
        Dialog<Boolean> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Edit Personal Contact Profile");
        dialog.setHeaderText("Update your phone number and office notes.\nFaculty ID, Department, Designation, Courses, and Sections are controlled by Admin.");

        ButtonType saveBtn = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField phoneField = new TextField(faculty.getPhoneNumber());
        phoneField.setPromptText("e.g. +8801712345678");
        phoneField.setPrefWidth(280);
        TextField officeField = new TextField(faculty.getOfficeRoom());
        officeField.setPromptText("e.g. AB4-412, Knowledge Tower");
        TextField bioField = new TextField(faculty.getPersonalNotes());
        bioField.setPromptText("Consultation hours or personal contact note");

        grid.add(new Label("Phone Number:"), 0, 0);    grid.add(phoneField, 1, 0);
        grid.add(new Label("Office Room:"), 0, 1);     grid.add(officeField, 1, 1);
        grid.add(new Label("Personal Note:"), 0, 2);   grid.add(bioField, 1, 2);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            if (!User.isValidPhoneNumber(phoneField.getText())) {
                showAlert(Alert.AlertType.ERROR, "Invalid Phone Number",
                        "Enter a valid phone number (7–15 digits, optional +, -, spaces, parentheses).");
                ev.consume();
            }
        });
        dialog.setResultConverter(b -> b == saveBtn);
        dialog.showAndWait().ifPresent(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                try {
                    fm.updateFacultyOwnProfile(faculty.getUserId(), faculty.getUserId(),
                            phoneField.getText(), officeField.getText(), bioField.getText());
                    if (onSaved != null) onSaved.run();
                    showAlert(Alert.AlertType.INFORMATION, "Profile Updated",
                            "Your personal contact information has been saved.");
                } catch (Exception ex) {
                    showAlert(Alert.AlertType.ERROR, "Update Failed", ex.getMessage());
                }
            }
        });
    }

    // =========================================================================
    //  4. ADMIN FACULTY PROFILE, COURSE/SECTION ASSIGNMENT & ROUTINE WORKSPACE
    // =========================================================================

    @SuppressWarnings("unchecked")
    public static VBox buildAdminFacultyProfileWorkspace(FileManager fm,
                                                         User adminUser,
                                                         Faculty facultyInput,
                                                         Map<String, Object> restoredState,
                                                         Runnable onDataChanged) {
        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        final Faculty[] facHolder = {fm.findFacultyById(facultyInput.getUserId())};
        if (facHolder[0] == null) facHolder[0] = facultyInput;

        // Top Header Card (Avatar + Faculty Details + Phone + KPIs)
        HBox headerCard = new HBox(16);
        headerCard.getStyleClass().add("card");
        headerCard.setAlignment(Pos.CENTER_LEFT);

        Label avatar = UiComponentHelper.createAvatarLabel(facHolder[0].getName(), true, 64);
        VBox infoCol = new VBox(3);
        HBox.setHgrow(infoCol, Priority.ALWAYS);
        Label nameLbl = new Label();
        nameLbl.getStyleClass().add("page-title");
        Label meta1Lbl = new Label();
        meta1Lbl.getStyleClass().add("field-label");
        Label meta2Lbl = new Label();
        meta2Lbl.getStyleClass().add("muted-label");
        Label secSummaryLbl = new Label();
        secSummaryLbl.getStyleClass().add("muted-label");
        infoCol.getChildren().addAll(nameLbl, meta1Lbl, meta2Lbl, secSummaryLbl);

        Label kpiCoursesVal = new Label("0");
        kpiCoursesVal.getStyleClass().add("stat-value");
        Label kpiSlotsVal = new Label("0");
        kpiSlotsVal.getStyleClass().add("stat-value");
        VBox kpiCourses = miniKpi("COURSES", kpiCoursesVal, "stat-card-success");
        VBox kpiSlots = miniKpi("ROUTINE SLOTS", kpiSlotsVal, "stat-card-blue");

        Button editContactBtn = new Button("Edit Contact & Info");
        editContactBtn.getStyleClass().add("btn-primary");

        headerCard.getChildren().addAll(avatar, infoCol, kpiCourses, kpiSlots, editContactBtn);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        // ---- Tab 1: Courses & Sections Assignment ----
        VBox assignTabBox = new VBox(12);
        assignTabBox.setPadding(new Insets(10, 0, 0, 0));

        VBox assignCard = new VBox(10);
        assignCard.getStyleClass().add("card-compact");
        Label assignTitle = new Label("Assign Course & Section(s) to Faculty");
        assignTitle.getStyleClass().add("section-title");
        Label assignFeedback = new Label();
        assignFeedback.setVisible(false);
        assignFeedback.setManaged(false);
        assignFeedback.setWrapText(true);

        ComboBox<Course> allCoursesCombo = new ComboBox<>();
        allCoursesCombo.setPrefWidth(280);
        TextField assignSectionsField = new TextField();
        assignSectionsField.setPromptText("Comma-separated sections (e.g. 61_A, 69_N)");
        HBox.setHgrow(assignSectionsField, Priority.ALWAYS);
        Button assignBtn = new Button("Assign Course & Sections");
        assignBtn.getStyleClass().add("btn-success");

        HBox assignRow = new HBox(10, allCoursesCombo, assignSectionsField, assignBtn);
        assignRow.setAlignment(Pos.CENTER_LEFT);
        assignCard.getChildren().addAll(assignTitle, assignRow, assignFeedback);

        TableView<Course> assignedTable = new TableView<>();
        assignedTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        assignedTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Courses Assigned", "Select a course above to assign it with section(s) to this faculty."));
        VBox.setVgrow(assignedTable, Priority.ALWAYS);

        TableColumn<Course, String> acCode = new TableColumn<>("Code");
        acCode.setPrefWidth(80);
        acCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        TableColumn<Course, String> acTitle = new TableColumn<>("Course Title");
        acTitle.setPrefWidth(210);
        acTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        TableColumn<Course, String> acSec = new TableColumn<>("Assigned Sections");
        acSec.setPrefWidth(155);
        acSec.setCellValueFactory(c -> {
            List<String> list = facHolder[0].getSectionsForCourse(c.getValue().getCourseId());
            if (list.isEmpty()) return new SimpleStringProperty(nonEmptyOrDash(c.getValue().getCourseSection()));
            return new SimpleStringProperty(String.join(", ", list));
        });
        TableColumn<Course, Number> acCred = new TableColumn<>("Credits");
        acCred.setPrefWidth(70);
        acCred.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getCredit()));
        TableColumn<Course, Number> acEnr = new TableColumn<>("Enrolled");
        acEnr.setPrefWidth(80);
        acEnr.setCellValueFactory(c -> new SimpleIntegerProperty(fm.getCourseEnrolledCount(c.getValue().getCourseId())));
        TableColumn<Course, Void> acAct = new TableColumn<>("Actions");
        acAct.setPrefWidth(110);

        assignedTable.getColumns().addAll(List.of(acCode, acTitle, acSec, acCred, acEnr, acAct));
        VBox assignTableWrap = new VBox(8, assignedTable);
        assignTableWrap.getStyleClass().add("card");
        VBox.setVgrow(assignTableWrap, Priority.ALWAYS);
        assignTabBox.getChildren().addAll(assignCard, assignTableWrap);

        // ---- Tab 2: Centralized Faculty Routine Upload & Management ----
        VBox routineTabBox = new VBox(12);
        routineTabBox.setPadding(new Insets(10, 0, 0, 0));

        VBox routineFormCard = new VBox(10);
        routineFormCard.getStyleClass().add("card-compact");
        Label rFormTitle = new Label("Upload or Add Faculty Class Routine (Synchronized Automatically with Students)");
        rFormTitle.getStyleClass().add("section-title");
        Label rFeedback = new Label();
        rFeedback.setVisible(false);
        rFeedback.setManaged(false);
        rFeedback.setWrapText(true);

        ComboBox<String> semCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Spring 2026", "Summer 2026", "Fall 2026", "Spring 2027"));
        semCombo.setEditable(true);
        semCombo.setValue("Spring 2026");
        semCombo.setPrefWidth(135);

        TextField sessionField = new TextField("2026-2027");
        sessionField.setPromptText("e.g. 2026-2027");
        sessionField.setPrefWidth(110);

        ComboBox<Course> rCourseCombo = new ComboBox<>();
        rCourseCombo.setPrefWidth(220);

        ComboBox<String> rSectionCombo = new ComboBox<>();
        rSectionCombo.setEditable(true);
        rSectionCombo.setPrefWidth(120);

        ComboBox<DayOfWeek> dayCombo = new ComboBox<>(FXCollections.observableArrayList(WEEK_DAYS));
        dayCombo.setValue(DayOfWeek.SUNDAY);
        dayCombo.setPrefWidth(125);

        TextField startTimeField = new TextField("10:00 AM");
        startTimeField.setPromptText("Start e.g. 10:00 AM");
        startTimeField.setPrefWidth(100);

        TextField endTimeField = new TextField("11:30 AM");
        endTimeField.setPromptText("End e.g. 11:30 AM");
        endTimeField.setPrefWidth(100);

        TextField roomField = new TextField();
        roomField.setPromptText("Room e.g. AB-302");
        roomField.setPrefWidth(105);

        Button addSlotBtn = new Button("+ Add Slot & Sync Students");
        addSlotBtn.getStyleClass().add("btn-success");

        File[] chosenRoutineFile = {null};
        Label fileLbl = new Label("No routine file chosen");
        fileLbl.getStyleClass().add("muted-label");
        Button chooseFileBtn = new Button("Choose File (PDF / Excel / Image / CSV)");
        chooseFileBtn.getStyleClass().add("btn-secondary");
        Button uploadFileBtn = new Button("Upload File");
        uploadFileBtn.getStyleClass().add("btn-primary");
        Button replaceSemBtn = new Button("Replace Semester Routine");
        replaceSemBtn.getStyleClass().add("btn-secondary");

        HBox row1 = new HBox(10,
                labeled("Semester *", semCombo),
                labeled("Session", sessionField),
                labeled("Assigned Course *", rCourseCombo),
                labeled("Section *", rSectionCombo)
        );
        row1.setAlignment(Pos.BOTTOM_LEFT);

        HBox row2 = new HBox(10,
                labeled("Day *", dayCombo),
                labeled("Start Time *", startTimeField),
                labeled("End Time *", endTimeField),
                labeled("Room *", roomField),
                addSlotBtn
        );
        row2.setAlignment(Pos.BOTTOM_LEFT);

        HBox row3 = new HBox(10, chooseFileBtn, fileLbl, uploadFileBtn, replaceSemBtn);
        row3.setAlignment(Pos.CENTER_LEFT);

        routineFormCard.getChildren().addAll(rFormTitle, rFeedback, row1, row2, row3);

        TableView<RoutineClassSlot> slotTable = new TableView<>();
        slotTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        slotTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Class Routine Slots Configured",
                "Add a schedule slot or upload a routine file above. Enrolled students in matching sections see updates immediately."));
        VBox.setVgrow(slotTable, Priority.ALWAYS);

        TableColumn<RoutineClassSlot, String> sCourse = new TableColumn<>("Course");
        sCourse.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmptyOrDash(c.getValue().getCourseCode()) + " — " + nonEmptyOrDash(c.getValue().getCourseName())));
        sCourse.setPrefWidth(185);
        TableColumn<RoutineClassSlot, String> sSec = new TableColumn<>("Section");
        sSec.setPrefWidth(80);
        sSec.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getDisplayBatchSection())));
        TableColumn<RoutineClassSlot, String> sDay = new TableColumn<>("Day / Date");
        sDay.setPrefWidth(90);
        sDay.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getScheduleDisplayLabel()));
        TableColumn<RoutineClassSlot, String> sTime = new TableColumn<>("Time");
        sTime.setPrefWidth(135);
        sTime.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimeRangeDisplay()));
        TableColumn<RoutineClassSlot, String> sRoom = new TableColumn<>("Room");
        sRoom.setPrefWidth(80);
        sRoom.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getRoom())));
        TableColumn<RoutineClassSlot, String> sSem = new TableColumn<>("Semester / Session");
        sSem.setPrefWidth(130);
        sSem.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmptyOrDash(c.getValue().getSemester())
                        + (!c.getValue().getAcademicSession().isEmpty() ? " • " + c.getValue().getAcademicSession() : "")));
        TableColumn<RoutineClassSlot, Void> sAct = new TableColumn<>("Actions");
        sAct.setPrefWidth(125);

        slotTable.getColumns().addAll(List.of(sCourse, sSec, sDay, sTime, sRoom, sSem, sAct));
        VBox slotTableCard = new VBox(8, slotTable);
        slotTableCard.getStyleClass().add("card");
        VBox.setVgrow(slotTableCard, Priority.ALWAYS);
        routineTabBox.getChildren().addAll(routineFormCard, slotTableCard);

        // ---- Tab 3: Stored Routine Files ----
        VBox filesTabBox = new VBox(10);
        filesTabBox.setPadding(new Insets(10, 0, 0, 0));
        TableView<FacultyRoutine> facRoutineTable = new TableView<>();
        facRoutineTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        facRoutineTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Routine Records Uploaded Yet", "Uploaded PDF, Excel, Image, or structured routine containers appear here."));
        VBox.setVgrow(facRoutineTable, Priority.ALWAYS);

        TableColumn<FacultyRoutine, String> frSem = new TableColumn<>("Semester");
        frSem.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getSemester())));
        TableColumn<FacultyRoutine, String> frCourse = new TableColumn<>("Course");
        frCourse.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getCourseCode())));
        TableColumn<FacultyRoutine, String> frSec = new TableColumn<>("Section");
        frSec.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getSection())));
        TableColumn<FacultyRoutine, String> frFile = new TableColumn<>("File / Type");
        frFile.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmptyOrDash(c.getValue().getSourceFileName()) + " [" + nonEmptyOrDash(c.getValue().getSourceFileType()) + "]"));
        TableColumn<FacultyRoutine, String> frStatus = new TableColumn<>("Status");
        frStatus.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getExtractionStatus())));
        TableColumn<FacultyRoutine, Void> frAct = new TableColumn<>("Actions");
        frAct.setPrefWidth(145);
        facRoutineTable.getColumns().addAll(List.of(frSem, frCourse, frSec, frFile, frStatus, frAct));

        VBox filesCard = new VBox(8, facRoutineTable);
        filesCard.getStyleClass().add("card");
        VBox.setVgrow(filesCard, Priority.ALWAYS);
        filesTabBox.getChildren().add(filesCard);

        Tab tabRoutine = new Tab("Faculty Routine & Schedule Sync", routineTabBox);
        Tab tabAssign = new Tab("Assigned Courses & Sections", assignTabBox);
        Tab tabFiles = new Tab("Uploaded Routine Files", filesTabBox);
        tabs.getTabs().addAll(tabRoutine, tabAssign, tabFiles);

        VBox tabCard = new VBox(tabs);
        tabCard.getStyleClass().add("card");
        VBox.setVgrow(tabCard, Priority.ALWAYS);
        root.getChildren().addAll(headerCard, tabCard);

        final List<Course>[] cachedAssignedRef = new List[]{List.of()};
        final Map<String, Integer>[] cachedEnrRef = new Map[]{Map.of()};

        Runnable syncSectionsForSelectedCourse = () -> {
            Course sel = rCourseCombo.getValue();
            Set<String> secs = new LinkedHashSet<>();
            if (sel != null) {
                secs.addAll(facHolder[0].getSectionsForCourse(sel.getCourseId()));
                if (sel.getCourseSection() != null && !sel.getCourseSection().isEmpty()) secs.add(sel.getCourseSection());
                secs.addAll(fm.getAssignedSectionsForFacultyCourse(facHolder[0].getUserId(), sel));
            }
            secs.addAll(facHolder[0].getAssignedSections());
            String prev = rSectionCombo.getValue();
            rSectionCombo.getItems().setAll(secs);
            if (prev != null && secs.contains(prev)) rSectionCombo.setValue(prev);
            else if (!secs.isEmpty()) rSectionCombo.setValue(secs.iterator().next());
        };

        Runnable refreshWorkspace = () -> {
            Faculty fresh = fm.findFacultyById(facHolder[0].getUserId());
            if (fresh != null) facHolder[0] = fresh;
            Faculty f = facHolder[0];

            UiComponentHelper.applyUserAvatarToLabel(avatar, f, true, 64);
            nameLbl.setText(nonEmptyOrDash(f.getName()));
            meta1Lbl.setText("Faculty ID: " + nonEmptyOrDash(f.getFacultyId())
                    + "  •  " + nonEmptyOrDash(f.getDesignation())
                    + "  •  Dept: " + nonEmptyOrDash(f.getDepartment()));
            meta2Lbl.setText("Email: " + (f.getEmail() != null && !f.getEmail().isEmpty() ? f.getEmail() : "Not Configured")
                    + "  •  Phone: " + (!f.getPhoneNumber().isEmpty() ? f.getPhoneNumber() : "Not Configured")
                    + "  •  Username: " + nonEmptyOrDash(f.getUsername()));

            List<Course> assigned = fm.getCoursesForFaculty(f.getUserId());
            cachedAssignedRef[0] = assigned;
            Map<String, Integer> enrMap = new HashMap<>();
            for (Course c : assigned) enrMap.put(c.getCourseId(), fm.getCourseEnrolledCount(c.getCourseId()));
            cachedEnrRef[0] = enrMap;

            Set<String> secSet = new LinkedHashSet<>(f.getAllAssignedSectionTokens());
            for (Course c : assigned) {
                if (c.getCourseSection() != null && !c.getCourseSection().isEmpty()) secSet.add(c.getCourseSection());
            }
            secSummaryLbl.setText("Assigned Sections: " + (secSet.isEmpty() ? "None" : String.join(", ", secSet)));

            List<RoutineClassSlot> facSlots = fm.getRoutineSlotsForFaculty(f.getUserId(), "All Semesters");
            kpiCoursesVal.setText(String.valueOf(assigned.size()));
            kpiSlotsVal.setText(String.valueOf(facSlots.size()));

            assignedTable.setItems(FXCollections.observableArrayList(assigned));
            allCoursesCombo.getItems().setAll(fm.loadCourses());
            if (allCoursesCombo.getValue() == null && !allCoursesCombo.getItems().isEmpty()) {
                allCoursesCombo.setValue(allCoursesCombo.getItems().get(0));
            }

            Course prevRCourse = rCourseCombo.getValue();
            rCourseCombo.getItems().setAll(assigned);
            if (prevRCourse != null) {
                for (Course c : assigned) {
                    if (Objects.equals(c.getCourseId(), prevRCourse.getCourseId())) {
                        rCourseCombo.setValue(c);
                        break;
                    }
                }
            }
            if (rCourseCombo.getValue() == null && !assigned.isEmpty()) rCourseCombo.setValue(assigned.get(0));
            syncSectionsForSelectedCourse.run();

            slotTable.setItems(FXCollections.observableArrayList(facSlots));
            facRoutineTable.setItems(FXCollections.observableArrayList(fm.getRoutinesForFaculty(f.getUserId())));
        };

        allCoursesCombo.setOnAction(e -> {
            Course sel = allCoursesCombo.getValue();
            if (sel != null) {
                List<String> existingSecs = facHolder[0].getSectionsForCourse(sel.getCourseId());
                if (!existingSecs.isEmpty()) assignSectionsField.setText(String.join(", ", existingSecs));
                else assignSectionsField.setText(sel.getCourseSection() != null ? sel.getCourseSection() : "");
            }
        });
        rCourseCombo.setOnAction(e -> syncSectionsForSelectedCourse.run());

        editContactBtn.setOnAction(e -> showAdminEditFacultyContactDialog(fm, adminUser, facHolder[0], () -> {
            refreshWorkspace.run();
            if (onDataChanged != null) onDataChanged.run();
        }));

        assignBtn.setOnAction(e -> {
            try {
                Course sel = allCoursesCombo.getValue();
                if (sel == null) throw new IllegalArgumentException("Select a course to assign.");
                List<String> secList = new ArrayList<>();
                for (String token : assignSectionsField.getText().split("[,;]")) {
                    if (!token.trim().isEmpty()) secList.add(token.trim());
                }
                fm.adminAssignCourseAndSectionsToFaculty(
                        adminUser.getUserId(), facHolder[0].getUserId(), sel.getCourseId(), secList);
                refreshWorkspace.run();
                if (onDataChanged != null) onDataChanged.run();
                setBanner(assignFeedback, true, "Assigned " + sel.getCourseCode()
                        + " [Sections: " + (secList.isEmpty() ? sel.getCourseSection() : String.join(", ", secList))
                        + "] to " + facHolder[0].getName() + ".");
            } catch (Exception ex) {
                setBanner(assignFeedback, false, ex.getMessage());
            }
        });

        acAct.setCellFactory(col -> new TableCell<>() {
            private final Button unassignBtn = UiComponentHelper.withTooltip(new Button("Unassign"), "Unassign course from faculty");
            {
                unassignBtn.getStyleClass().add("tbl-btn-delete");
                unassignBtn.setOnAction(e -> {
                    Course c = getTableView().getItems().get(getIndex());
                    List<String> keepIds = new ArrayList<>();
                    for (Course item : getTableView().getItems()) {
                        if (!Objects.equals(item.getCourseId(), c.getCourseId())) keepIds.add(item.getCourseId());
                    }
                    Map<String, List<String>> csMap = new LinkedHashMap<>(facHolder[0].getCourseSectionAssignments());
                    csMap.remove(c.getCourseId());
                    fm.adminUpdateFacultyProfileAndAssignments(
                            adminUser.getUserId(), facHolder[0].getUserId(),
                            facHolder[0].getPhoneNumber(), facHolder[0].getEmail(),
                            facHolder[0].getDepartment(), facHolder[0].getDesignation(),
                            keepIds, csMap, facHolder[0].getAssignedSections());
                    refreshWorkspace.run();
                    if (onDataChanged != null) onDataChanged.run();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : unassignBtn);
            }
        });

        chooseFileBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Choose Faculty Routine File (PDF / Excel / Image / CSV)");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "Supported Routine Files", "*.pdf", "*.xlsx", "*.xls", "*.png", "*.jpg", "*.jpeg", "*.csv", "*.txt"));
            File f = fc.showOpenDialog(root.getScene() != null ? root.getScene().getWindow() : null);
            if (f != null) {
                chosenRoutineFile[0] = f;
                fileLbl.setText(f.getName() + " (" + Math.max(1, f.length() / 1024) + " KB)");
            }
        });

        addSlotBtn.setOnAction(e -> {
            try {
                Course c = rCourseCombo.getValue();
                if (c == null) throw new IllegalArgumentException("Assign a course to this faculty first.");
                String sec = rSectionCombo.getEditor().getText() != null && !rSectionCombo.getEditor().getText().trim().isEmpty()
                        ? rSectionCombo.getEditor().getText().trim() : rSectionCombo.getValue();
                RoutineClassSlot saved = fm.adminAddFacultyRoutineSlot(
                        adminUser.getUserId(), facHolder[0].getUserId(), c.getCourseId(), sec,
                        semCombo.getValue(), sessionField.getText(),
                        dayCombo.getValue(), "", startTimeField.getText(), endTimeField.getText(),
                        roomField.getText(), chosenRoutineFile[0]);
                int matchedStudents = fm.getStudentsForCourseAndSection(c.getCourseId(), sec).size();
                chosenRoutineFile[0] = null;
                fileLbl.setText("No routine file chosen");
                roomField.clear();
                refreshWorkspace.run();
                if (onDataChanged != null) onDataChanged.run();
                setBanner(rFeedback, true, "Saved class slot " + saved.getCourseCode() + " [" + saved.getDisplayBatchSection()
                        + "] " + saved.getScheduleDisplayLabel() + " " + saved.getTimeRangeDisplay()
                        + " Room " + saved.getRoom() + " — synchronized automatically to Faculty & "
                        + matchedStudents + " section student(s).");
            } catch (Exception ex) {
                setBanner(rFeedback, false, ex.getMessage());
            }
        });

        uploadFileBtn.setOnAction(e -> {
            try {
                Course c = rCourseCombo.getValue();
                if (c == null) throw new IllegalArgumentException("Assign a course to this faculty first.");
                String sec = rSectionCombo.getEditor().getText() != null && !rSectionCombo.getEditor().getText().trim().isEmpty()
                        ? rSectionCombo.getEditor().getText().trim() : rSectionCombo.getValue();
                List<RoutineClassSlot> extracted = fm.adminUploadFacultyRoutineFile(
                        adminUser.getUserId(), facHolder[0].getUserId(), c.getCourseId(), sec,
                        semCombo.getValue(), sessionField.getText(), chosenRoutineFile[0]);
                chosenRoutineFile[0] = null;
                fileLbl.setText("No routine file chosen");
                refreshWorkspace.run();
                if (onDataChanged != null) onDataChanged.run();
                if (!extracted.isEmpty()) {
                    setBanner(rFeedback, true, "Uploaded routine file & synchronized " + extracted.size()
                            + " verified class slot(s) for " + c.getCourseCode() + " [" + sec + "].");
                } else {
                    setBanner(rFeedback, true, "Routine file archived safely. Add exact weekly class slots above to sync with Faculty and Students.");
                }
            } catch (Exception ex) {
                setBanner(rFeedback, false, ex.getMessage());
            }
        });

        replaceSemBtn.setOnAction(e -> {
            String sem = semCombo.getValue() != null ? semCombo.getValue().trim() : "";
            if (sem.isEmpty()) return;
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Clear all existing routine slots for " + facHolder[0].getName() + " in " + sem
                            + " so you can upload/add a fresh replacement routine?\nCorresponding student routine entries will also be removed.",
                    ButtonType.YES, ButtonType.NO);
            LoginController.applyDialogStyle(confirm);
            confirm.setTitle("Replace Semester Routine");
            confirm.showAndWait().ifPresent(b -> {
                if (b == ButtonType.YES) {
                    fm.adminReplaceFacultyRoutine(adminUser.getUserId(), facHolder[0].getUserId(), sem);
                    refreshWorkspace.run();
                    if (onDataChanged != null) onDataChanged.run();
                    setBanner(rFeedback, true, "Cleared prior " + sem + " routine entries for replacement.");
                }
            });
        });

        sAct.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Edit class slot");
            private final Button delBtn = UiComponentHelper.withTooltip(new Button("Delete"), "Delete slot & remove from student routine");
            private final HBox box = new HBox(5, editBtn, delBtn);
            {
                editBtn.getStyleClass().add("tbl-btn-edit");
                delBtn.getStyleClass().add("tbl-btn-delete");
                editBtn.setOnAction(e -> {
                    RoutineClassSlot sl = getTableView().getItems().get(getIndex());
                    showAdminEditSlotDialog(fm, adminUser, facHolder[0], sl, () -> {
                        refreshWorkspace.run();
                        if (onDataChanged != null) onDataChanged.run();
                    });
                });
                delBtn.setOnAction(e -> {
                    RoutineClassSlot sl = getTableView().getItems().get(getIndex());
                    Alert c = new Alert(Alert.AlertType.CONFIRMATION,
                            "Delete slot " + sl.getCourseCode() + " [" + sl.getDisplayBatchSection() + "] ("
                                    + sl.getScheduleDisplayLabel() + " " + sl.getTimeRangeDisplay()
                                    + ")?\nIt will also be removed from Student Class Routine.", ButtonType.YES, ButtonType.NO);
                    LoginController.applyDialogStyle(c);
                    c.setTitle("Confirm Slot Deletion");
                    c.showAndWait().ifPresent(btn -> {
                        if (btn == ButtonType.YES) {
                            fm.adminDeleteFacultyRoutineSlot(adminUser.getUserId(), sl.getSlotId());
                            refreshWorkspace.run();
                            if (onDataChanged != null) onDataChanged.run();
                            setBanner(rFeedback, true, "Removed class slot " + sl.getSlotId()
                                    + " from Faculty and matching Student routines.");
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

        frAct.setCellFactory(col -> new TableCell<>() {
            private final Button openBtn = new Button("Open");
            private final Button delBtn = new Button("Delete");
            private final HBox box = new HBox(5, openBtn, delBtn);
            {
                openBtn.getStyleClass().add("tbl-btn-view");
                delBtn.getStyleClass().add("tbl-btn-delete");
                openBtn.setOnAction(e -> {
                    FacultyRoutine fr = getTableView().getItems().get(getIndex());
                    if (fr.getStoredFilePath() != null && !fr.getStoredFilePath().isEmpty()) {
                        try {
                            File f = new File(fr.getStoredFilePath());
                            if (f.exists() && Desktop.isDesktopSupported()) Desktop.getDesktop().open(f);
                        } catch (Exception ignored) {
                        }
                    }
                });
                delBtn.setOnAction(e -> {
                    FacultyRoutine fr = getTableView().getItems().get(getIndex());
                    fm.adminDeleteFacultyRoutine(adminUser.getUserId(), fr.getRoutineId());
                    refreshWorkspace.run();
                    if (onDataChanged != null) onDataChanged.run();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        if (restoredState != null && restoredState.get("tabIndex") instanceof Number) {
            tabs.getSelectionModel().select(((Number) restoredState.get("tabIndex")).intValue());
        }

        refreshWorkspace.run();

        long currentVersion = FileManager.getDataVersion();
        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> state = new HashMap<>();
            state.put("dataVersion", currentVersion);
            state.put("facultyUserId", facHolder[0].getUserId());
            state.put("cachedAssigned", cachedAssignedRef[0]);
            state.put("cachedEnrolledMap", cachedEnrRef[0]);
            state.put("tabIndex", tabs.getSelectionModel().getSelectedIndex());
            return state;
        };
        root.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        return root;
    }

    private static void showAdminEditFacultyContactDialog(FileManager fm,
                                                           User adminUser,
                                                           Faculty faculty,
                                                           Runnable onSaved) {
        Dialog<Boolean> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Edit Faculty Details — " + faculty.getFacultyId());
        dialog.setHeaderText("Update Faculty Contact, Email, Department & Designation");

        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField phoneF = new TextField(faculty.getPhoneNumber());
        phoneF.setPromptText("e.g. +8801712345678");
        TextField emailF = new TextField(faculty.getEmail() != null ? faculty.getEmail() : "");
        TextField deptF = new TextField(faculty.getDepartment() != null ? faculty.getDepartment() : "CSE");
        TextField desigF = new TextField(faculty.getDesignation() != null ? faculty.getDesignation() : "");

        grid.add(new Label("Phone Number:"), 0, 0); grid.add(phoneF, 1, 0);
        grid.add(new Label("Email:"), 0, 1);        grid.add(emailF, 1, 1);
        grid.add(new Label("Department *:"), 0, 2); grid.add(deptF, 1, 2);
        grid.add(new Label("Designation *:"), 0, 3);grid.add(desigF, 1, 3);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            if (!User.isValidPhoneNumber(phoneF.getText()) || !User.isValidEmail(emailF.getText())
                    || deptF.getText().trim().isEmpty() || desigF.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Enter valid contact and department details.");
                ev.consume();
            }
        });
        dialog.setResultConverter(b -> b == saveBtn);
        dialog.showAndWait().ifPresent(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                fm.adminUpdateFacultyProfileAndAssignments(
                        adminUser.getUserId(), faculty.getUserId(),
                        phoneF.getText(), emailF.getText(), deptF.getText(), desigF.getText(),
                        null, null, null);
                if (onSaved != null) onSaved.run();
            }
        });
    }

    private static void showAdminEditSlotDialog(FileManager fm,
                                                User adminUser,
                                                Faculty faculty,
                                                RoutineClassSlot sl,
                                                Runnable onSaved) {
        Dialog<Boolean> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Edit Class Routine Slot");
        dialog.setHeaderText("Changes automatically synchronize to Faculty and Matching Student routines");

        ButtonType saveBtn = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField secF = new TextField(sl.getDisplayBatchSection());
        TextField semF = new TextField(sl.getSemester() != null ? sl.getSemester() : "Spring 2026");
        TextField sessF = new TextField(sl.getAcademicSession());
        ComboBox<DayOfWeek> dayCombo = new ComboBox<>(FXCollections.observableArrayList(WEEK_DAYS));
        dayCombo.setValue(sl.getDayOfWeek() != null ? sl.getDayOfWeek() : DayOfWeek.SUNDAY);
        TextField startF = new TextField(sl.getStartTime() != null ? sl.getStartTime() : "");
        TextField endF = new TextField(sl.getEndTime() != null ? sl.getEndTime() : "");
        TextField roomF = new TextField(sl.getRoom() != null ? sl.getRoom() : "");

        grid.add(new Label("Section *:"), 0, 0);          grid.add(secF, 1, 0);
        grid.add(new Label("Semester *:"), 0, 1);         grid.add(semF, 1, 1);
        grid.add(new Label("Academic Session:"), 0, 2);   grid.add(sessF, 1, 2);
        grid.add(new Label("Day *:"), 0, 3);              grid.add(dayCombo, 1, 3);
        grid.add(new Label("Start Time *:"), 0, 4);       grid.add(startF, 1, 4);
        grid.add(new Label("End Time *:"), 0, 5);         grid.add(endF, 1, 5);
        grid.add(new Label("Room *:"), 0, 6);             grid.add(roomF, 1, 6);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                fm.adminUpdateFacultyRoutineSlot(
                        adminUser.getUserId(), sl.getSlotId(), sl.getCourseId(),
                        secF.getText(), semF.getText(), sessF.getText(),
                        dayCombo.getValue(), sl.getSpecificDate(),
                        startF.getText(), endF.getText(), roomF.getText());
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Conflict / Validation Error", ex.getMessage());
                ev.consume();
            }
        });
        dialog.setResultConverter(b -> b == saveBtn);
        dialog.showAndWait().ifPresent(ok -> {
            if (Boolean.TRUE.equals(ok) && onSaved != null) onSaved.run();
        });
    }

    // =========================================================================
    //  UI HELPERS
    // =========================================================================

    private static VBox miniKpi(String title, Label valLbl, String accent) {
        VBox box = new VBox(3);
        box.getStyleClass().addAll("stat-card", accent);
        Label t = new Label(title);
        t.getStyleClass().add("stat-label");
        box.getChildren().addAll(t, valLbl);
        return box;
    }

    private static VBox labeled(String caption, Node control) {
        Label l = new Label(caption);
        l.getStyleClass().add("stat-label");
        return new VBox(3, l, control);
    }

    private static void addProfileRow(GridPane grid, int row, String key, String val) {
        addProfileRow(grid, row, key, val, null);
    }

    private static void addProfileRow(GridPane grid, int row, String key, String val, String valueNodeId) {
        Label k = new Label(key);
        k.getStyleClass().add("profile-key");
        Label v = new Label(val);
        if (valueNodeId != null && !valueNodeId.isEmpty()) v.setId(valueNodeId);
        v.getStyleClass().add("profile-val");
        v.setWrapText(true);
        grid.add(k, 0, row);
        grid.add(v, 1, row);
    }

    private static void setBanner(Label lbl, boolean ok, String text) {
        lbl.getStyleClass().setAll(ok ? "hint-banner" : "error-banner");
        lbl.setText(nonEmptyOrDash(text));
        lbl.setVisible(true);
        lbl.setManaged(true);
    }

    private static void showAlert(Alert.AlertType type, String title, String content) {
        Alert a = new Alert(type);
        LoginController.applyDialogStyle(a);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(content);
        a.showAndWait();
    }

    private static String nonEmptyOrDash(String s) {
        return (s != null && !s.trim().isEmpty()) ? s.trim() : "-";
    }
}
