package org.example.lab1_ui;

import javafx.application.Application;
import javafx.beans.Observable;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.Objects;

public class Main extends Application {

    private ObservableList<Task> masterList;
    private FilteredList<Task> filteredList;

    private TableView<Task> tableView;
    private Button overdueBtn;
    private Label titleLabel;

    private String currentMode = "Текущие";

    @Override
    public void start(Stage stage) {

        masterList = FXCollections.observableArrayList(
                task -> new Observable[]{task.doneProperty(), task.dateProperty()}
        );

        filteredList = new FilteredList<>(masterList);
        SortedList<Task> sortedList = new SortedList<>(filteredList);

        BorderPane root = new BorderPane();

        titleLabel = new Label();
        titleLabel.getStyleClass().add("title-label");

        ToolBar toolBar = new ToolBar();

        Button currentBtn = new Button("Текущие");
        Button futureBtn = new Button("Будущие");
        overdueBtn = new Button("Просроченные");
        Button completedBtn = new Button("Выполненные");
        Button deleteBtn = new Button("Удалить");
        ToggleButton themeToggle = new ToggleButton("🌙");

        toolBar.getItems().addAll(
                currentBtn, futureBtn, overdueBtn,
                completedBtn, new Separator(),
                deleteBtn, new Separator(),
                themeToggle
        );

        VBox top = new VBox(toolBar, titleLabel);
        root.setTop(top);

        tableView = createTable();
        tableView.setItems(sortedList);

        // FIX SortedList warning
        sortedList.comparatorProperty().bind(tableView.comparatorProperty());

        root.setCenter(tableView);

        deleteBtn.setOnAction(e -> deleteSelected());

        TextField descField = new TextField();
        descField.setPromptText("Название задачи");
        DatePicker datePicker = new DatePicker(LocalDate.now());
        Button addButton = new Button("Добавить");

        HBox bottom = new HBox(10, descField, datePicker, addButton);
        bottom.setPadding(new Insets(10));
        HBox.setHgrow(descField, Priority.ALWAYS);
        root.setBottom(bottom);

        addButton.setOnAction(e -> {
            if (!descField.getText().isBlank()) {
                masterList.add(new Task(descField.getText(), datePicker.getValue()));
                descField.clear();
                refreshOverdueHighlight();
            }
        });

        currentBtn.setOnAction(e -> setFilter("Текущие", Task::isCurrent));
        futureBtn.setOnAction(e -> setFilter("Будущие", Task::isFuture));
        overdueBtn.setOnAction(e -> setFilter("Просроченные", Task::isOverdue));
        completedBtn.setOnAction(e -> setFilter("Выполненные", Task::isCompleted));

        filteredList.setPredicate(Task::isCurrent);

        themeToggle.setOnAction(e -> {
            if (themeToggle.isSelected()) {
                root.getStyleClass().add("dark");
                themeToggle.setText("☀");
                stage.setTitle("To-Do List — Dark");
            } else {
                root.getStyleClass().remove("dark");
                themeToggle.setText("🌙");
                stage.setTitle("To-Do List");
            }
        });

        Scene scene = new Scene(root, 900, 550);
        scene.getStylesheets().add(
                Objects.requireNonNull(getClass().getResource("style.css")).toExternalForm()
        );

        stage.setTitle("To-Do List");
        stage.setScene(scene);
        stage.show();

        masterList.addListener((Observable o) -> {
            updateTitle();
            refreshOverdueHighlight();
        });

        updateTitle();
    }

    private TableView<Task> createTable() {

        TableView<Task> table = new TableView<>();
        table.setEditable(true);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Нет задач"));

        // ✔ Column Done
        TableColumn<Task, Boolean> doneCol = new TableColumn<>("✔");
        doneCol.setCellValueFactory(cell -> cell.getValue().doneProperty());
        doneCol.setCellFactory(CheckBoxTableCell.forTableColumn(doneCol));
        doneCol.setMinWidth(40);
        doneCol.setMaxWidth(40);

        // ✔ Column Description
        TableColumn<Task, String> descCol = new TableColumn<>("Задача");
        descCol.setCellValueFactory(cell -> cell.getValue().descriptionProperty());
        descCol.setCellFactory(TextFieldTableCell.forTableColumn());

        // ✔ Column Date — теперь через DatePicker
        TableColumn<Task, LocalDate> dateCol = new TableColumn<>("Дата");
        dateCol.setCellValueFactory(cell -> cell.getValue().dateProperty());

        dateCol.setCellFactory(col -> new TableCell<>() {

            private final DatePicker datePicker = new DatePicker();

            {
                datePicker.setOnAction(e -> commitEdit(datePicker.getValue()));
                datePicker.focusedProperty().addListener((obs, oldVal, newVal) -> {
                    if (!newVal) commitEdit(datePicker.getValue());
                });
            }

            @Override
            public void startEdit() {
                super.startEdit();
                datePicker.setValue(getItem());
                setGraphic(datePicker);
                setText(null);
            }

            @Override
            public void cancelEdit() {
                super.cancelEdit();
                setText(getItem() != null ? getItem().toString() : "");
                setGraphic(null);
            }

            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else if (isEditing()) {
                    datePicker.setValue(item);
                    setGraphic(datePicker);
                    setText(null);
                } else {
                    setText(item.toString());
                    setGraphic(null);
                }
            }

            @Override
            public void commitEdit(LocalDate newValue) {
                super.commitEdit(newValue);
                Task task = getTableRow().getItem();
                if (task != null) {
                    task.setDate(newValue);
                    getTableView().refresh();
                }
            }
        });

        dateCol.setMinWidth(110);
        dateCol.setMaxWidth(130);

        table.getColumns().add(doneCol);
        table.getColumns().add(descCol);
        table.getColumns().add(dateCol);

        return table;
    }

    private void deleteSelected() {
        Task selected = tableView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            masterList.remove(selected);
            refreshOverdueHighlight();
        }
    }

    private void setFilter(String name, javafx.util.Callback<Task, Boolean> predicate) {
        currentMode = name;
        filteredList.setPredicate(predicate::call);
        updateTitle();
    }

    private void updateTitle() {
        titleLabel.setText("📋 To-Do List (" + currentMode + ")  |  "
                + filteredList.size() + " задач");
    }

    private void refreshOverdueHighlight() {
        boolean hasOverdue = masterList.stream().anyMatch(Task::isOverdue);
        overdueBtn.getStyleClass().remove("highlight-overdue");
        if (hasOverdue) overdueBtn.getStyleClass().add("highlight-overdue");
    }

    public static void main(String[] args) {
        launch();
    }
}