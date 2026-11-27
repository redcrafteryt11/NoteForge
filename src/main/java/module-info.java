module net.craftlabsx.noteforge {
    requires javafx.controls;
    requires org.kordamp.ikonli.javafx;
    requires java.desktop;

    opens net.craftlabsx.noteforge.app to javafx.graphics;
}
