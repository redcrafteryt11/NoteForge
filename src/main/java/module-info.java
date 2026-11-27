module net.craftlabsx.noteforge {
    requires javafx.controls;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.materialdesign2;
    requires java.desktop;

    opens net.craftlabsx.noteforge.app to javafx.graphics;
}
