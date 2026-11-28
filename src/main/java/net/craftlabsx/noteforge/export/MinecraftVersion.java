package net.craftlabsx.noteforge.export;

public enum MinecraftVersion {
    V26_3("26.3", 5023),
    V26_2("26.2", 4903),
    V1_21_4("1.21.4", 4189);

    public final String label;
    public final int dataVersion;

    MinecraftVersion(String label, int dataVersion) {
        this.label = label;
        this.dataVersion = dataVersion;
    }

    @Override
    public String toString() {
        return label;
    }
}
