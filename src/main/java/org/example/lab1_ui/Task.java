package org.example.lab1_ui;

import javafx.beans.property.*;
import java.time.LocalDate;

public class Task {

    private final StringProperty description = new SimpleStringProperty();
    private final BooleanProperty done = new SimpleBooleanProperty(false);
    private final ObjectProperty<LocalDate> date = new SimpleObjectProperty<>();

    public Task(String description, LocalDate date) {
        this.description.set(description);
        this.date.set(date);
    }

    public StringProperty descriptionProperty() { return description; }
    public BooleanProperty doneProperty() { return done; }
    public ObjectProperty<LocalDate> dateProperty() { return date; }

    public LocalDate getDate() { return date.get(); }
    public void setDate(LocalDate value) { date.set(value); }

    public boolean isDone() { return done.get(); }

    public boolean isCurrent() {
        return !isDone() && date.get().isEqual(LocalDate.now());
    }

    public boolean isFuture() {
        return !isDone() && date.get().isAfter(LocalDate.now());
    }

    public boolean isOverdue() {
        return !isDone() && date.get().isBefore(LocalDate.now());
    }

    public boolean isCompleted() {
        return isDone();
    }
}