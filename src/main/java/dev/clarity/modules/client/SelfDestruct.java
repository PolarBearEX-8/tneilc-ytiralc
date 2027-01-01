package dev.clarity.modules.client;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleBase;

public class SelfDestruct extends ModuleBase {
    public SelfDestruct() {
        super("Self Destruct", "Client");
        if (this.isEnabled()) {
            this.setEnabled(false);
        }
    }

    @Override
    public void onEnable() {
        if ((Boolean) this.getSetting("Delete Loader", true)) {
            this.deleteLoader();
        }

        Unload.request(this);
    }

    private void deleteLoader() {
        String string = System.getProperty("clarity.loader.path", "");
        if (string != null && !string.trim().isEmpty()) {
            try {
                File file = new File(string.trim());
                if (!file.isFile()) {
                    return;
                }

                String string1 = file.getName().toLowerCase(Locale.ROOT);
                if (!string1.endsWith(".appimage") && !string1.endsWith(".exe")) {
                    return;
                }

                String string2 = file.getAbsolutePath();
                if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
                    String[] strings = new String[] {"cmd", "/c", null};
                    String string4 = String.valueOf(string2);
                    String string3 = String.valueOf(string2);
                    strings[2] = "for /l %i in (1,1,15) do (del /f /q \"" + string3 + "\" >nul 2>&1 & if not exist \"" + string4 + "\" exit & ping 127.0.0.1 -n 2 >nul)";
                    new ProcessBuilder(strings).start();
                } else {
                    Files.deleteIfExists(file.toPath());
                }
            } catch (Throwable throwable) {
            }
        }
    }
}
