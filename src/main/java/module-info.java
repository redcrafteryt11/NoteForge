module net.craftlabsx.noteforge {
    requires javafx.controls;
    requires org.kordamp.ikonli.javafx;

    opens net.craftlabsx.noteforge.app to javafx.graphics;
}
