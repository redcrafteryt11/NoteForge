module net.craftlabsx.noteforge {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.kordamp.ikonli.javafx;

    opens net.craftlabsx.noteforge to javafx.fxml;
    exports net.craftlabsx.noteforge;
}