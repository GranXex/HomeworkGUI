module org.example.homework_filegui {

    requires javafx.controls;
    requires javafx.fxml;

    opens org to javafx.fxml;

    exports org;
}