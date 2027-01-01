package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public interface GuiStore {
    boolean isEnabled(String string);

    void setEnabled(String string, boolean bl);

    Object value(String string, String string1);

    void setValue(String string, String string1, Object object);

    void resetModule(String string);

    String bind(String string);

    String bindMode(String string);

    void setBind(String string, String string1, String string2);

    Object gui(String string);

    void setGui(String string, Object object);

    Map<String, String> theme();

    String themeName();

    void applyTheme(String string, List<String> list);

    boolean themeColorsEnabled();

    void setThemeColorsEnabled(boolean bl);

    List<String> profiles();

    String activeProfile();

    void loadProfile(String string);

    void saveProfile(String string);

    void deleteProfile(String string);

    String currentServer();

    List<String> customSkins();

    default String addCustomSkin(Path path) throws Exception {
        throw new UnsupportedOperationException("Not supported");
    }

    default String assetName(String string) {
        return null;
    }

    List<String> customCapes();

    String exportProfile(String string) throws Exception;

    String importProfile(Path path, boolean bl);

    List<Path> configFiles();

    void openConfigFolder(Consumer<Boolean> consumer);

    String configFolderPath();

    void setClipboard(String string);

    boolean pickConfigFile(Consumer<Path> consumer);

    boolean webMode();

    void switchToWebGui();

    void openWebGui();

    String clipboard();
}
