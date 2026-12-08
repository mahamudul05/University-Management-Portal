package com.diu.portal.controller;

import com.diu.portal.model.Attendance;
import com.diu.portal.model.Course;
import com.diu.portal.model.ExamResult;
import com.diu.portal.model.Faculty;
import com.diu.portal.model.Student;
import com.diu.portal.model.User;
import com.diu.portal.repository.FileManager;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * UiComponentHelper — shared reusable JavaFX UI builders for consistent DIU ERP styling,
 * avatars, empty states, pagination, tooltips, and structured student/course profile views.
 */
public final class UiComponentHelper {

    public static final String PROP_DETAIL_STATE_EXTRACTOR = "erpDetailStateExtractor";

    private UiComponentHelper() {
    }

    public static String extractInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String p : parts) {
            for (int i = 0; i < p.length(); i++) {
                char ch = p.charAt(i);
                if (Character.isLetterOrDigit(ch)) {
                    initials.append(Character.toUpperCase(ch));
                    break;
                }
            }
            if (initials.length() == 2) break;
        }
        return initials.length() > 0 ? initials.toString() : "?";
    }

    public static Image loadValidProfileImage(String imagePath, double requestedSize) {
        if (imagePath == null || imagePath.trim().isEmpty()) return null;
        File f = new File(imagePath.trim());
        if (!f.exists() || !f.isFile() || f.length() == 0) return null;
        try {
            // Decode via javax.imageio first so JPEG/PNG never depends on external native javafx_iio.dll path
            BufferedImage raw = ImageIO.read(f);
            if (raw != null && raw.getWidth() > 0 && raw.getHeight() > 0) {
                int target = Math.max(48, (int) Math.round(requestedSize));
                int w = raw.getWidth();
                int h = raw.getHeight();
                int side = Math.min(w, h);
                int sx = (w - side) / 2;
                int sy = (h - side) / 2;
                BufferedImage scaled = new BufferedImage(target, target, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = scaled.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(raw, 0, 0, target, target, sx, sy, sx + side, sy + side, null);
                g2.dispose();

                WritableImage wi = new WritableImage(target, target);
                PixelWriter pw = wi.getPixelWriter();
                for (int y = 0; y < target; y++) {
                    for (int x = 0; x < target; x++) {
                        pw.setArgb(x, y, scaled.getRGB(x, y));
                    }
                }
                return wi;
            }
        } catch (Throwable ignored) {
        }
        try (FileInputStream fis = new FileInputStream(f)) {
            Image img = new Image(fis, requestedSize, requestedSize, true, true);
            return img.isError() || img.getWidth() <= 0 || img.getHeight() <= 0 ? null : img;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void applyUserAvatarToLabel(Label target, User user, boolean greenAccent, double diameter) {
        if (target == null) return;
        String imagePath = user != null ? user.getProfileImagePath() : "";
        Image img = loadValidProfileImage(imagePath, Math.max(64, diameter * 2));
        if (img != null) {
            ImageView iv = new ImageView(img);
            double w = img.getWidth();
            double h = img.getHeight();
            double side = Math.min(w, h);
            if (side > 0) {
                iv.setViewport(new Rectangle2D((w - side) / 2.0, (h - side) / 2.0, side, side));
            }
            iv.setFitWidth(diameter);
            iv.setFitHeight(diameter);
            iv.setPreserveRatio(false);
            iv.setSmooth(true);
            double radius = diameter / 2.0;
            iv.setClip(new Circle(radius, radius, radius));
            target.setText("");
            target.setGraphic(iv);
            target.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            target.setMinSize(diameter, diameter);
            target.setPrefSize(diameter, diameter);
            target.setMaxSize(diameter, diameter);
        } else {
            target.setGraphic(null);
            target.setContentDisplay(ContentDisplay.TEXT_ONLY);
            target.setText(extractInitials(user != null ? user.getName() : "?"));
            target.getStyleClass().removeAll("avatar-sm-blue", "avatar-sm-green");
            if (!target.getStyleClass().contains("avatar-sm") && !target.getStyleClass().contains("avatar-circle")) {
                target.getStyleClass().add("avatar-sm");
            }
            if (!target.getStyleClass().contains("avatar-circle")) {
                target.getStyleClass().add(greenAccent ? "avatar-sm-green" : "avatar-sm-blue");
            }
        }
    }

    public static void applyTopbarUserAvatar(Label welcomeLabel, User user, boolean greenAccent) {
        if (welcomeLabel == null || user == null) return;
        welcomeLabel.setText(user.getName());
        Label mini = createAvatarLabel(user.getName(), greenAccent, 22);
        applyUserAvatarToLabel(mini, user, greenAccent, 22);
        welcomeLabel.setGraphic(mini);
        welcomeLabel.setContentDisplay(ContentDisplay.LEFT);
        welcomeLabel.setGraphicTextGap(7);
    }

    public static Label createAvatarLabel(String fullName, boolean greenAccent, double diameter) {
        Label avatar = new Label(extractInitials(fullName));
        avatar.getStyleClass().addAll("avatar-sm", greenAccent ? "avatar-sm-green" : "avatar-sm-blue");
        avatar.setMinSize(diameter, diameter);
        avatar.setPrefSize(diameter, diameter);
        avatar.setMaxSize(diameter, diameter);
        double radius = diameter / 2.0;
        avatar.setStyle("-fx-background-radius: " + radius + ";"
                + (diameter >= 38 ? " -fx-font-size: 13px;" : ""));
        return avatar;
    }

    public static HBox createIdentityCell(String name, String emailOrSub, boolean greenAccent) {
        return createIdentityCell(name, emailOrSub, greenAccent, null, null);
    }

    public static HBox createIdentityCell(String name, String emailOrSub, boolean greenAccent,
                                          String roleBadgeText, String roleBadgeCss) {
        Label avatar = createAvatarLabel(name, greenAccent, 30);
        VBox text = new VBox(1);
        text.setMinWidth(0);

        HBox nameRow = new HBox(6);
        nameRow.setAlignment(Pos.CENTER_LEFT);
        Label nameLbl = new Label(nonEmptyOrDash(name));
        nameLbl.getStyleClass().add("field-label");
        nameLbl.setStyle("-fx-font-size: 12.5px;");
        nameRow.getChildren().add(nameLbl);
        if (roleBadgeText != null && !roleBadgeText.isEmpty() && roleBadgeCss != null) {
            Label roleBadge = new Label(roleBadgeText);
            roleBadge.getStyleClass().add(roleBadgeCss);
            nameRow.getChildren().add(roleBadge);
        }

        Label subLbl = new Label(nonEmptyOrDash(emailOrSub));
        subLbl.getStyleClass().add("muted-label");
        subLbl.setStyle("-fx-font-size: 11px;");
        text.getChildren().addAll(nameRow, subLbl);

        HBox box = new HBox(9, avatar, text);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static Label createStatusBadge(String text, String cssClass) {
        Label badge = new Label(text);
        badge.getStyleClass().add(cssClass);
        return badge;
    }

    public static String gradeBadgeClass(String grade) {
        if (grade == null || "Pending".equalsIgnoreCase(grade) || "-".equals(grade)) return "badge-neutral";
        if ("F".equalsIgnoreCase(grade)) return "badge-error";
        if (grade.startsWith("A") || grade.startsWith("B+")) return "badge-success";
        return "badge-info";
    }

    public static String attendanceBadgeClass(Double pct, int totalClasses) {
        if (totalClasses <= 0 || pct == null) return "badge-neutral";
        if (pct >= 75.0) return "badge-success";
        if (pct >= 60.0) return "badge-warning";
        return "badge-error";
    }

    public static VBox createEmptyPlaceholder(String title, String subtitle) {
        VBox box = new VBox(5);
        box.getStyleClass().add("empty-state-box");
        Label t = new Label(title);
        t.getStyleClass().add("empty-state-title");
        Label s = new Label(subtitle);
        s.getStyleClass().add("empty-state-sub");
        s.setWrapText(true);
        box.getChildren().addAll(t, s);
        return box;
    }

    public static <T extends Control> T withTooltip(T control, String tooltipText) {
        if (control != null && tooltipText != null && !tooltipText.isEmpty()) {
            Tooltip tp = new Tooltip(tooltipText);
            tp.setShowDelay(Duration.millis(250));
            control.setTooltip(tp);
        }
        return control;
    }

    private static class PaginationState<T> {
        TableView<T> table;
        Label infoLabel;
        List<T> allItems;
        int pageSize;
    }

    /**
     * Binds a List to a Pagination + TableView cleanly, returning slice updates without duplication.
     */
    @SuppressWarnings("unchecked")
    public static <T> void configureTablePagination(Pagination pagination, Label infoLabel,
                                                    TableView<T> table, List<T> allItems, int pageSize) {
        int total = allItems != null ? allItems.size() : 0;
        int pageCount = Math.max(1, (int) Math.ceil(total / (double) pageSize));
        int current = Math.min(pagination.getCurrentPageIndex(), pageCount - 1);
        if (current < 0) current = 0;

        PaginationState<T> state = (PaginationState<T>) pagination.getProperties().get("erpPaginationState");
        boolean isNew = (state == null);
        if (isNew) {
            state = new PaginationState<>();
            pagination.getProperties().put("erpPaginationState", state);
        }
        state.table = table;
        state.infoLabel = infoLabel;
        state.allItems = allItems;
        state.pageSize = pageSize;

        if (isNew) {
            final PaginationState<T> boundState = state;
            pagination.currentPageIndexProperty().addListener((obs, oldIdx, newIdx) -> {
                if (newIdx != null) {
                    applyPageSlice(boundState.table, boundState.infoLabel,
                            boundState.allItems, newIdx.intValue(), boundState.pageSize);
                }
            });
            pagination.setPageFactory(pageIdx -> {
                applyPageSlice(boundState.table, boundState.infoLabel,
                        boundState.allItems, pageIdx, boundState.pageSize);
                return new Region();
            });
        }

        pagination.setPageCount(pageCount);
        pagination.setMaxPageIndicatorCount(Math.min(7, pageCount));
        pagination.setCurrentPageIndex(current);
        pagination.setVisible(total > pageSize);
        pagination.setManaged(total > pageSize);

        applyPageSlice(table, infoLabel, allItems, current, pageSize);
    }

    private static <T> void applyPageSlice(TableView<T> table, Label infoLabel,
                                           List<T> allItems, int pageIndex, int pageSize) {
        if (table == null) return;
        if (allItems == null || allItems.isEmpty()) {
            table.setItems(FXCollections.observableArrayList());
            if (infoLabel != null) infoLabel.setText("Showing 0 of 0 records");
            return;
        }
        int total = allItems.size();
        int from = Math.min(pageIndex * pageSize, total);
        int to = Math.min(from + pageSize, total);
        table.setItems(FXCollections.observableArrayList(allItems.subList(from, to)));
        if (infoLabel != null) {
            infoLabel.setText("Showing " + (from + 1) + "–" + to + " of " + total + " record(s)");
        }
    }

    /**
     * Structured, searchable, paginated Course Student Roster Dialog replacing raw bullet-point alerts.
     */
    public static void showCourseRosterDialog(Course course, FileManager fm, Consumer<Student> onMessageStudent) {
        Dialog<Void> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Course Student Roster — " + course.getCourseCode());
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefSize(960, 620);

        Consumer<Student> msgHandler = onMessageStudent != null ? s -> {
            dialog.close();
            onMessageStudent.accept(s);
        } : null;

        VBox content = buildCourseRosterPane(course, fm, msgHandler, null, null);
        content.setPadding(new Insets(18));
        content.setStyle("-fx-background-color: #F1F3F6;");
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    /**
     * Builds an embeddable, searchable, paginated Course Student Roster panel for in-page ERP navigation.
     */
    @SuppressWarnings("unchecked")
    public static VBox buildCourseRosterPane(Course course, FileManager fm,
                                             Consumer<Student> onMessageStudent,
                                             Consumer<Student> onViewStudentProfile,
                                             Map<String, Object> restoredState) {
        long currentVersion = FileManager.getDataVersion();
        boolean cacheHit = restoredState != null
                && Objects.equals(restoredState.get("dataVersion"), currentVersion)
                && Objects.equals(restoredState.get("courseId"), course.getCourseId())
                && restoredState.get("cachedRows") instanceof List<?>;

        List<CourseRosterRow> allRows;
        Set<String> depts;
        String facultyLine;
        int enrolledCount;
        String finalizedText;
        String avgScoreText;
        String avgAttText;

        if (cacheHit) {
            allRows = new ArrayList<>((List<CourseRosterRow>) restoredState.get("cachedRows"));
            depts = restoredState.get("depts") instanceof Set<?>
                    ? new TreeSet<>((Set<String>) restoredState.get("depts"))
                    : new TreeSet<>();
            facultyLine = (String) restoredState.getOrDefault("facultyLine", "Faculty: Not Assigned");
            enrolledCount = ((Number) restoredState.getOrDefault("enrolledCount", allRows.size())).intValue();
            finalizedText = (String) restoredState.getOrDefault("finalizedText", "0 / " + allRows.size());
            avgScoreText = (String) restoredState.getOrDefault("avgScoreText", "Pending");
            avgAttText = (String) restoredState.getOrDefault("avgAttText", "N/A");
        } else {
            Faculty fac = fm.findFacultyForCourse(course);
            List<Student> enrolled = fm.getStudentsForCourse(course.getCourseId());
            enrolledCount = enrolled.size();
            facultyLine = "Faculty: " + (fac != null ? fac.getName() + " (" + fac.getDepartment() + ")" : "Not Assigned")
                    + "  •  Credit: " + course.getCredit() + "  •  Type: " + course.getCourseType();

            int finalized = 0;
            double sumPct = 0;
            double sumAtt = 0;
            int attCount = 0;
            depts = new TreeSet<>();
            allRows = new ArrayList<>();

            for (Student s : enrolled) {
                if (s.getDepartment() != null && !s.getDepartment().trim().isEmpty()) {
                    depts.add(s.getDepartment().trim());
                }
                ExamResult er = fm.getExamResult(s.getUserId(), course.getCourseId());
                boolean fin = er != null && er.isFinalized();
                String resText;
                String resTone;
                if (fin) {
                    finalized++;
                    sumPct += er.getPercentage();
                    resText = String.format("%.1f/93 (%.1f%% • %s)", er.getTotalMarks(), er.getPercentage(), er.getLetterGrade());
                    resTone = gradeBadgeClass(er.getLetterGrade());
                } else {
                    resText = "Pending";
                    resTone = "badge-neutral";
                }

                Attendance att = fm.getAttendance(s.getUserId(), course.getCourseId());
                String attText;
                String attTone;
                if (att != null && att.getTotalClasses() > 0) {
                    sumAtt += att.getAttendancePercentage();
                    attCount++;
                    attText = String.format("%.1f%% (%d/%d)", att.getAttendancePercentage(), att.getClassesAttended(), att.getTotalClasses());
                    attTone = attendanceBadgeClass(att.getAttendancePercentage(), att.getTotalClasses());
                } else {
                    attText = "No Classes";
                    attTone = "badge-neutral";
                }
                allRows.add(new CourseRosterRow(s, resText, resTone, attText, attTone,
                        resolveRoleBadge(fm, course.getCourseSection(), s.getUserId()),
                        resolveRoleBadgeTone(fm, course.getCourseSection(), s.getUserId())));
            }
            finalizedText = finalized + " / " + enrolledCount;
            avgScoreText = finalized > 0 ? String.format("%.1f%%", sumPct / finalized) : "Pending";
            avgAttText = attCount > 0 ? String.format("%.1f%%", sumAtt / attCount) : "N/A";
        }

        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        VBox headerCard = new VBox(6);
        headerCard.getStyleClass().add("card-compact");
        Label titleLbl = new Label(course.getCourseCode() + " [" + course.getCourseSection() + "] — " + course.getCourseName());
        titleLbl.getStyleClass().add("section-title");
        Label subLbl = new Label(facultyLine);
        subLbl.getStyleClass().add("section-subtitle");
        headerCard.getChildren().addAll(titleLbl, subLbl);

        HBox kpiRow = new HBox(12);
        kpiRow.getChildren().addAll(
                miniStatCard("ENROLLED", String.valueOf(enrolledCount), "stat-card-navy"),
                miniStatCard("FINALIZED", finalizedText, "stat-card-success"),
                miniStatCard("AVG SCORE", avgScoreText, "stat-card-blue"),
                miniStatCard("AVG ATTENDANCE", avgAttText, "stat-card-warning")
        );

        // Search & Department Filter bar
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("card-compact");

        TextField searchField = new TextField();
        searchField.setPromptText("Search by Name, Student ID, or Email...");
        searchField.getStyleClass().add("erp-input");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        ComboBox<String> deptCombo = new ComboBox<>();
        deptCombo.getItems().add("All Departments");
        deptCombo.getItems().addAll(depts);
        deptCombo.setValue("All Departments");
        deptCombo.setPrefWidth(155);

        Button clearBtn = new Button("Clear");
        clearBtn.getStyleClass().add("btn-secondary");

        Label countLbl = new Label();
        countLbl.getStyleClass().add("muted-label");

        filterBar.getChildren().addAll(searchField, deptCombo, clearBtn, countLbl);

        // Roster Table
        TableView<CourseRosterRow> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(createEmptyPlaceholder("No Enrolled Students Found",
                "Try adjusting the search keyword or department filter."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<CourseRosterRow, CourseRosterRow> studentCol = new TableColumn<>("Student");
        studentCol.setPrefWidth(230);
        studentCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue()));
        studentCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(CourseRosterRow row, boolean empty) {
                super.updateItem(row, empty);
                if (empty || row == null) setGraphic(null);
                else setGraphic(createIdentityCell(row.student.getName(), row.student.getEmail(), false,
                        row.crRoleBadge, row.crRoleTone));
            }
        });

        TableColumn<CourseRosterRow, String> idCol = new TableColumn<>("Student ID");
        idCol.setPrefWidth(105);
        idCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().student.getStudentId()));

        TableColumn<CourseRosterRow, String> deptCol = new TableColumn<>("Dept / Sec");
        deptCol.setPrefWidth(95);
        deptCol.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmptyOrDash(c.getValue().student.getDepartment()) + " • " + nonEmptyOrDash(c.getValue().student.getSection())));

        TableColumn<CourseRosterRow, CourseRosterRow> resCol = new TableColumn<>("Result Status");
        resCol.setPrefWidth(165);
        resCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue()));
        resCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(CourseRosterRow row, boolean empty) {
                super.updateItem(row, empty);
                setGraphic(empty || row == null ? null : createStatusBadge(row.resultText, row.resultTone));
            }
        });

        TableColumn<CourseRosterRow, CourseRosterRow> attCol = new TableColumn<>("Attendance");
        attCol.setPrefWidth(135);
        attCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue()));
        attCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(CourseRosterRow row, boolean empty) {
                super.updateItem(row, empty);
                setGraphic(empty || row == null ? null : createStatusBadge(row.attText, row.attTone));
            }
        });

        table.getColumns().addAll(List.of(studentCol, idCol, deptCol, resCol, attCol));

        if (onViewStudentProfile != null || onMessageStudent != null) {
            TableColumn<CourseRosterRow, Void> actCol = new TableColumn<>("Actions");
            actCol.setPrefWidth(onViewStudentProfile != null && onMessageStudent != null ? 155 : 100);
            actCol.setCellFactory(col -> new TableCell<>() {
                private final Button profileBtn = onViewStudentProfile != null
                        ? withTooltip(new Button("Profile"), "View student academic profile") : null;
                private final Button msgBtn = onMessageStudent != null
                        ? withTooltip(new Button("Message"), "Open private chat with this student") : null;
                private final HBox box = new HBox(6);
                {
                    if (profileBtn != null) {
                        profileBtn.getStyleClass().add("tbl-btn-view");
                        profileBtn.setOnAction(e -> {
                            CourseRosterRow row = getTableView().getItems().get(getIndex());
                            onViewStudentProfile.accept(row.student);
                        });
                        box.getChildren().add(profileBtn);
                    }
                    if (msgBtn != null) {
                        msgBtn.getStyleClass().add("tbl-btn-edit");
                        msgBtn.setOnAction(e -> {
                            CourseRosterRow row = getTableView().getItems().get(getIndex());
                            onMessageStudent.accept(row.student);
                        });
                        box.getChildren().add(msgBtn);
                    }
                }
                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : box);
                }
            });
            table.getColumns().add(actCol);
        }

        Pagination pagination = new Pagination(1, 0);
        pagination.getStyleClass().add("erp-pagination");
        pagination.setMaxHeight(46);

        final List<CourseRosterRow> finalRows = allRows;
        boolean[] suppress = {false};

        Runnable applyFilter = () -> {
            if (suppress[0]) return;
            String kw = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
            String dept = deptCombo.getValue();
            List<CourseRosterRow> filtered = new ArrayList<>();
            for (CourseRosterRow r : finalRows) {
                if (dept != null && !"All Departments".equals(dept)
                        && !dept.equalsIgnoreCase(nonEmptyOrDash(r.student.getDepartment()))) {
                    continue;
                }
                if (kw.isEmpty() || r.student.matchesSearch(kw)) {
                    filtered.add(r);
                }
            }
            configureTablePagination(pagination, countLbl, table, filtered, 10);
        };

        searchField.textProperty().addListener((o, oldV, newV) -> applyFilter.run());
        deptCombo.setOnAction(e -> applyFilter.run());
        clearBtn.setOnAction(e -> {
            suppress[0] = true;
            try {
                searchField.clear();
                deptCombo.setValue("All Departments");
            } finally {
                suppress[0] = false;
            }
            applyFilter.run();
        });

        if (restoredState != null) {
            suppress[0] = true;
            try {
                if (restoredState.get("search") instanceof String) {
                    searchField.setText((String) restoredState.get("search"));
                }
                if (restoredState.get("dept") instanceof String) {
                    String savedDept = (String) restoredState.get("dept");
                    if (deptCombo.getItems().contains(savedDept)) {
                        deptCombo.setValue(savedDept);
                    }
                }
            } finally {
                suppress[0] = false;
            }
        }

        applyFilter.run();

        if (restoredState != null && restoredState.get("pageIndex") instanceof Number) {
            int savedPage = ((Number) restoredState.get("pageIndex")).intValue();
            int clamped = Math.max(0, Math.min(savedPage, Math.max(0, pagination.getPageCount() - 1)));
            pagination.setCurrentPageIndex(clamped);
        }

        final Set<String> cachedDepts = depts;
        final String cachedFacultyLine = facultyLine;
        final int cachedEnrolled = enrolledCount;
        final String cachedFinalized = finalizedText;
        final String cachedAvgScore = avgScoreText;
        final String cachedAvgAtt = avgAttText;

        Supplier<Map<String, Object>> stateExtractor = () -> {
            Map<String, Object> state = new HashMap<>();
            state.put("dataVersion", currentVersion);
            state.put("courseId", course.getCourseId());
            state.put("cachedRows", finalRows);
            state.put("depts", cachedDepts);
            state.put("facultyLine", cachedFacultyLine);
            state.put("enrolledCount", cachedEnrolled);
            state.put("finalizedText", cachedFinalized);
            state.put("avgScoreText", cachedAvgScore);
            state.put("avgAttText", cachedAvgAtt);
            state.put("search", searchField.getText());
            state.put("dept", deptCombo.getValue());
            state.put("pageIndex", pagination.getCurrentPageIndex());
            return state;
        };
        root.getProperties().put(PROP_DETAIL_STATE_EXTRACTOR, stateExtractor);

        VBox tableCard = new VBox(8, table, pagination);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        root.getChildren().addAll(headerCard, kpiRow, filterBar, tableCard);
        return root;
    }

    /**
     * Structured Attendance History Dialog replacing raw bullet-point alert.
     */
    public static void showAttendanceHistoryDialog(Course course, Student student, Attendance att) {
        Dialog<Void> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Attendance Session History — " + student.getStudentId());
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefSize(620, 520);

        VBox root = buildAttendanceHistoryPane(course, student, att, null);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color: #F1F3F6;");
        dialog.getDialogPane().setContent(root);
        dialog.showAndWait();
    }

    /**
     * Builds an embeddable Attendance Session History panel for in-page ERP navigation.
     */
    public static VBox buildAttendanceHistoryPane(Course course, Student student, Attendance att,
                                                  Map<String, Object> restoredState) {
        long currentVersion = FileManager.getDataVersion();
        Attendance effectiveAtt = att;
        if (effectiveAtt == null && restoredState != null
                && Objects.equals(restoredState.get("dataVersion"), currentVersion)
                && restoredState.get("cachedAtt") instanceof Attendance) {
            effectiveAtt = (Attendance) restoredState.get("cachedAtt");
        }

        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        HBox identityCard = new HBox(12);
        identityCard.setAlignment(Pos.CENTER_LEFT);
        identityCard.getStyleClass().add("card-compact");
        Label avatar = createAvatarLabel(student.getName(), false, 40);
        VBox idMeta = new VBox(2);
        Label nameLbl = new Label(student.getName() + " (" + student.getStudentId() + ")");
        nameLbl.getStyleClass().add("section-title");
        Label subLbl = new Label(nonEmptyOrDash(student.getEmail())
                + "  •  Dept: " + nonEmptyOrDash(student.getDepartment())
                + "  •  Course: " + (course != null ? course.getCourseCode() : "-"));
        subLbl.getStyleClass().add("muted-label");
        idMeta.getChildren().addAll(nameLbl, subLbl);
        identityCard.getChildren().addAll(avatar, idMeta);

        int total = effectiveAtt != null ? effectiveAtt.getTotalClasses() : 0;
        int attended = effectiveAtt != null ? effectiveAtt.getClassesAttended() : 0;
        int missed = effectiveAtt != null ? effectiveAtt.getClassesMissed() : 0;
        double pct = effectiveAtt != null ? effectiveAtt.getAttendancePercentage() : 0.0;

        HBox kpis = new HBox(10);
        kpis.getChildren().addAll(
                miniStatCard("TOTAL", String.valueOf(total), "stat-card-navy"),
                miniStatCard("PRESENT", String.valueOf(attended), "stat-card-success"),
                miniStatCard("ABSENT", String.valueOf(missed), "stat-card-warning"),
                miniStatCard("PERCENTAGE", total > 0 ? String.format("%.1f%%", pct) : "N/A", "stat-card-blue")
        );

        ProgressBar pb = new ProgressBar(total > 0 ? Math.min(1.0, pct / 100.0) : 0.0);
        pb.setMaxWidth(Double.MAX_VALUE);
        pb.getStyleClass().add("attendance-bar");
        if (total > 0) {
            pb.getStyleClass().add(pct >= 75.0 ? "attendance-good" : (pct >= 60.0 ? "attendance-warn" : "attendance-low"));
        }

        TableView<Attendance.SessionEntry> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(createEmptyPlaceholder("No Attendance Sessions Recorded",
                "Mark attendance on the Attendance screen to start recording class history."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Attendance.SessionEntry, String> dateCol = new TableColumn<>("Class Date");
        dateCol.setPrefWidth(250);
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getDate())));

        TableColumn<Attendance.SessionEntry, Boolean> statusCol = new TableColumn<>("Status");
        statusCol.setPrefWidth(180);
        statusCol.setCellValueFactory(c -> new javafx.beans.property.SimpleBooleanProperty(c.getValue().isPresent()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean present, boolean empty) {
                super.updateItem(present, empty);
                if (empty || present == null) setGraphic(null);
                else setGraphic(createStatusBadge(present ? "Present" : "Absent",
                        present ? "badge-success" : "badge-error"));
            }
        });

        table.getColumns().addAll(List.of(dateCol, statusCol));
        table.setItems(FXCollections.observableArrayList(effectiveAtt != null ? effectiveAtt.getSessions() : List.of()));

        final Attendance cachedAttRef = effectiveAtt;
        Supplier<Map<String, Object>> stateExtractor = () -> {
            Map<String, Object> state = new HashMap<>();
            state.put("dataVersion", currentVersion);
            if (cachedAttRef != null) {
                state.put("cachedAtt", cachedAttRef);
            }
            return state;
        };
        root.getProperties().put(PROP_DETAIL_STATE_EXTRACTOR, stateExtractor);

        VBox tableCard = new VBox(10, pb, table);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        root.getChildren().addAll(identityCard, kpis, tableCard);
        return root;
    }

    /**
     * Structured Student Academic Profile Dialog (replaces raw text alert across Admin/Faculty).
     */
    public static void showStudentProfileDialog(Student student, FileManager fm) {
        Dialog<Void> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Student Academic Profile — " + student.getStudentId());
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefSize(820, 560);

        VBox root = buildStudentProfilePane(student, fm, null);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color: #F1F3F6;");
        dialog.getDialogPane().setContent(root);
        dialog.showAndWait();
    }

    /**
     * Builds an embeddable Student Academic Profile panel for in-page ERP navigation.
     */
    @SuppressWarnings("unchecked")
    public static VBox buildStudentProfilePane(Student student, FileManager fm, Map<String, Object> restoredState) {
        long currentVersion = FileManager.getDataVersion();
        boolean cacheHit = restoredState != null
                && Objects.equals(restoredState.get("dataVersion"), currentVersion)
                && Objects.equals(restoredState.get("studentUserId"), student.getUserId())
                && restoredState.get("cachedCourseRows") instanceof List<?>;

        List<CourseRecordRow> rows;
        Double cgpa;
        double attPct;
        int courseCount;

        if (cacheHit) {
            rows = new ArrayList<>((List<CourseRecordRow>) restoredState.get("cachedCourseRows"));
            cgpa = (Double) restoredState.get("cachedCgpa");
            attPct = ((Number) restoredState.getOrDefault("cachedAttPct", 0.0)).doubleValue();
            courseCount = ((Number) restoredState.getOrDefault("cachedCourseCount", rows.size())).intValue();
        } else {
            List<Course> courses = fm.getCoursesForStudent(student.getUserId());
            cgpa = fm.calculateStudentCGPA(student.getUserId());
            attPct = fm.getOverallAttendancePercentage(student.getUserId());
            courseCount = courses.size();
            rows = new ArrayList<>();
            for (Course c : courses) {
                Faculty f = fm.findFacultyForCourse(c);
                ExamResult er = fm.getExamResult(student.getUserId(), c.getCourseId());
                Attendance att = fm.getAttendance(student.getUserId(), c.getCourseId());
                boolean fin = er != null && er.isFinalized();
                rows.add(new CourseRecordRow(
                        c.getCourseCode(),
                        c.getCourseName() + " [" + c.getCourseSection() + "]",
                        f != null ? f.getName() : "Not Assigned",
                        fin ? String.format("%.2f (%.1f%%)", er.getTotalMarks(), er.getPercentage()) : "Pending",
                        fin ? er.getLetterGrade() : "Pending",
                        (att != null && att.getTotalClasses() > 0)
                                ? String.format("%.1f%% (%d/%d)", att.getAttendancePercentage(), att.getClassesAttended(), att.getTotalClasses())
                                : "N/A"
                ));
            }
        }

        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        HBox profileHeader = new HBox(14);
        profileHeader.setAlignment(Pos.CENTER_LEFT);
        profileHeader.getStyleClass().add("card");
        Label avatar = createAvatarLabel(student.getName(), false, 48);
        applyUserAvatarToLabel(avatar, student, false, 48);
        VBox info = new VBox(3);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label nameLbl = new Label(student.getName());
        nameLbl.getStyleClass().add("section-title");
        Label detail1 = new Label("Student ID: " + student.getStudentId()
                + "  •  Reg No: " + nonEmptyOrDash(student.getRegistrationNumber())
                + "  •  Batch: " + nonEmptyOrDash(student.getResolvedSectionBatch())
                + "  •  Section: " + nonEmptyOrDash(student.getSection()));
        detail1.getStyleClass().add("field-label");
        Label detail2 = new Label("Email: " + nonEmptyOrDash(student.getEmail())
                + "  •  Department: " + nonEmptyOrDash(student.getDepartment())
                + "  •  Program: " + student.getResolvedProgram()
                + "  •  Semester: " + student.getSemester());
        detail2.getStyleClass().add("muted-label");
        info.getChildren().addAll(nameLbl, detail1, detail2);

        VBox cgpaBox = miniStatCard("OVERALL CGPA", cgpa != null ? String.format("%.2f", cgpa) : "Pending", "stat-card-blue");
        VBox attBox = miniStatCard("OVERALL ATT.", String.format("%.1f%%", attPct), "stat-card-success");
        profileHeader.getChildren().addAll(avatar, info, cgpaBox, attBox);

        TableView<CourseRecordRow> courseTable = new TableView<>();
        courseTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        courseTable.setPlaceholder(createEmptyPlaceholder("No Enrolled Courses",
                "This student is not currently enrolled in any courses."));
        VBox.setVgrow(courseTable, Priority.ALWAYS);

        TableColumn<CourseRecordRow, String> codeCol = new TableColumn<>("Code");
        codeCol.setPrefWidth(80);
        codeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().code));

        TableColumn<CourseRecordRow, String> titleCol = new TableColumn<>("Course Title");
        titleCol.setPrefWidth(210);
        titleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().title));

        TableColumn<CourseRecordRow, String> facCol = new TableColumn<>("Faculty");
        facCol.setPrefWidth(155);
        facCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().faculty));

        TableColumn<CourseRecordRow, String> markCol = new TableColumn<>("Marks /93");
        markCol.setPrefWidth(115);
        markCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().marks));

        TableColumn<CourseRecordRow, String> gradeCol = new TableColumn<>("Grade");
        gradeCol.setPrefWidth(85);
        gradeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().grade));

        TableColumn<CourseRecordRow, String> attCol = new TableColumn<>("Attendance");
        attCol.setPrefWidth(115);
        attCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().attendance));

        courseTable.getColumns().addAll(List.of(codeCol, titleCol, facCol, markCol, gradeCol, attCol));
        courseTable.setItems(FXCollections.observableArrayList(rows));

        final List<CourseRecordRow> cachedRowsRef = rows;
        final Double cachedCgpaRef = cgpa;
        final double cachedAttPctRef = attPct;
        final int cachedCountRef = courseCount;

        Supplier<Map<String, Object>> stateExtractor = () -> {
            Map<String, Object> state = new HashMap<>();
            state.put("dataVersion", currentVersion);
            state.put("studentUserId", student.getUserId());
            state.put("cachedCourseRows", cachedRowsRef);
            state.put("cachedCgpa", cachedCgpaRef);
            state.put("cachedAttPct", cachedAttPctRef);
            state.put("cachedCourseCount", cachedCountRef);
            return state;
        };
        root.getProperties().put(PROP_DETAIL_STATE_EXTRACTOR, stateExtractor);

        VBox tableCard = new VBox(10, new Label("Enrolled Courses & Performance (" + courseCount + ")"), courseTable);
        ((Label) tableCard.getChildren().get(0)).getStyleClass().add("section-title");
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        root.getChildren().addAll(profileHeader, tableCard);
        return root;
    }

    /**
     * Structured Faculty Profile & Assigned Courses Dialog.
     */
    public static void showFacultyProfileDialog(Faculty faculty, FileManager fm) {
        Dialog<Void> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Faculty Profile — " + faculty.getFacultyId());
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefSize(740, 480);

        VBox root = buildFacultyProfilePane(faculty, fm, null);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color: #F1F3F6;");
        dialog.getDialogPane().setContent(root);
        dialog.showAndWait();
    }

    /**
     * Builds an embeddable Faculty Profile & Assigned Courses panel for in-page ERP navigation.
     */
    @SuppressWarnings("unchecked")
    public static VBox buildFacultyProfilePane(Faculty faculty, FileManager fm, Map<String, Object> restoredState) {
        long currentVersion = FileManager.getDataVersion();
        boolean cacheHit = restoredState != null
                && Objects.equals(restoredState.get("dataVersion"), currentVersion)
                && Objects.equals(restoredState.get("facultyUserId"), faculty.getUserId())
                && restoredState.get("cachedAssigned") instanceof List<?>
                && restoredState.get("cachedEnrolledMap") instanceof Map<?, ?>;

        List<Course> assigned;
        Map<String, Integer> enrolledCounts;
        if (cacheHit) {
            assigned = new ArrayList<>((List<Course>) restoredState.get("cachedAssigned"));
            enrolledCounts = new HashMap<>((Map<String, Integer>) restoredState.get("cachedEnrolledMap"));
        } else {
            assigned = fm.getCoursesForFaculty(faculty.getUserId());
            enrolledCounts = new HashMap<>();
            for (Course c : assigned) {
                enrolledCounts.put(c.getCourseId(), fm.getCourseEnrolledCount(c.getCourseId()));
            }
        }

        VBox root = new VBox(14);
        VBox.setVgrow(root, Priority.ALWAYS);

        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("card");
        Label avatar = createAvatarLabel(faculty.getName(), true, 46);
        applyUserAvatarToLabel(avatar, faculty, true, 46);
        VBox info = new VBox(3);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label nameLbl = new Label(faculty.getName());
        nameLbl.getStyleClass().add("section-title");
        Label d1 = new Label("Faculty ID: " + faculty.getFacultyId()
                + "  •  " + nonEmptyOrDash(faculty.getDesignation())
                + "  •  Dept: " + nonEmptyOrDash(faculty.getDepartment()));
        d1.getStyleClass().add("field-label");
        Label d2 = new Label("Username: " + faculty.getUsername()
                + "  •  Email: " + (nonEmptyOrDash(faculty.getEmail()).equals("-") ? "Not Configured" : faculty.getEmail())
                + "  •  Phone: " + (!faculty.getPhoneNumber().isEmpty() ? faculty.getPhoneNumber() : "Not Configured"));
        d2.getStyleClass().add("muted-label");
        info.getChildren().addAll(nameLbl, d1, d2);
        VBox loadBox = miniStatCard("ASSIGNED COURSES", String.valueOf(assigned.size()), "stat-card-success");
        header.getChildren().addAll(avatar, info, loadBox);

        TableView<Course> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(createEmptyPlaceholder("No Assigned Courses", "Assign courses from Course Management."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Course, String> cCode = new TableColumn<>("Code");
        cCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        TableColumn<Course, String> cTitle = new TableColumn<>("Course Title");
        cTitle.setPrefWidth(230);
        cTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        TableColumn<Course, String> cSec = new TableColumn<>("Section");
        cSec.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseSection()));
        TableColumn<Course, Number> cCred = new TableColumn<>("Credits");
        cCred.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getCredit()));
        TableColumn<Course, Number> cEnr = new TableColumn<>("Enrolled");
        cEnr.setCellValueFactory(c -> new SimpleIntegerProperty(enrolledCounts.getOrDefault(c.getValue().getCourseId(), 0)));

        table.getColumns().addAll(List.of(cCode, cTitle, cSec, cCred, cEnr));
        table.setItems(FXCollections.observableArrayList(assigned));

        final List<Course> cachedAssignedRef = assigned;
        final Map<String, Integer> cachedCountsRef = enrolledCounts;
        Supplier<Map<String, Object>> stateExtractor = () -> {
            Map<String, Object> state = new HashMap<>();
            state.put("dataVersion", currentVersion);
            state.put("facultyUserId", faculty.getUserId());
            state.put("cachedAssigned", cachedAssignedRef);
            state.put("cachedEnrolledMap", cachedCountsRef);
            return state;
        };
        root.getProperties().put(PROP_DETAIL_STATE_EXTRACTOR, stateExtractor);

        VBox card = new VBox(10, new Label("Assigned Teaching Courses"), table);
        ((Label) card.getChildren().get(0)).getStyleClass().add("section-title");
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);

        root.getChildren().addAll(header, card);
        return root;
    }

    private static VBox miniStatCard(String label, String value, String accentClass) {
        VBox card = new VBox(3);
        card.getStyleClass().addAll("stat-card", accentClass);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMinWidth(110);
        Label lbl = new Label(label);
        lbl.getStyleClass().add("stat-label");
        Label val = new Label(value);
        val.getStyleClass().add("stat-value");
        val.setStyle("-fx-font-size: 18px;");
        card.getChildren().addAll(lbl, val);
        return card;
    }

    private static String resolveRoleBadge(FileManager fm, String section, String studentUserId) {
        String role = fm.getStudentRoleInSection(section, studentUserId);
        if (com.diu.portal.model.SectionDesignation.ROLE_CR.equals(role)) return "CR";
        if (com.diu.portal.model.SectionDesignation.ROLE_CO_CR.equals(role)) return "CO-CR";
        return null;
    }

    private static String resolveRoleBadgeTone(FileManager fm, String section, String studentUserId) {
        String role = fm.getStudentRoleInSection(section, studentUserId);
        if (com.diu.portal.model.SectionDesignation.ROLE_CR.equals(role)) return "badge-cr";
        if (com.diu.portal.model.SectionDesignation.ROLE_CO_CR.equals(role)) return "badge-cocr";
        return null;
    }

    private static String nonEmptyOrDash(String s) {
        return (s != null && !s.trim().isEmpty()) ? s : "-";
    }

    public static class CourseRosterRow {
        final Student student;
        final String resultText, resultTone, attText, attTone, crRoleBadge, crRoleTone;

        CourseRosterRow(Student student, String resultText, String resultTone, String attText, String attTone,
                        String crRoleBadge, String crRoleTone) {
            this.student = student;
            this.resultText = resultText;
            this.resultTone = resultTone;
            this.attText = attText;
            this.attTone = attTone;
            this.crRoleBadge = crRoleBadge;
            this.crRoleTone = crRoleTone;
        }
    }

    private static class CourseRecordRow {
        final String code, title, faculty, marks, grade, attendance;

        CourseRecordRow(String code, String title, String faculty, String marks, String grade, String attendance) {
            this.code = code;
            this.title = title;
            this.faculty = faculty;
            this.marks = marks;
            this.grade = grade;
            this.attendance = attendance;
        }
    }
}
