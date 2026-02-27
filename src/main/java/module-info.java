module org.example.lab1_ui {
    requires javafx.controls;
    requires javafx.fxml;


    opens org.example.lab1_ui to javafx.fxml;
    exports org.example.lab1_ui;
}