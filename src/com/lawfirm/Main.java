package com.lawfirm;

import com.lawfirm.store.DataStore;
import com.lawfirm.ui.App;
import com.lawfirm.ui.AppContext;
import java.io.IOException;
import java.nio.file.Paths;

/** Entry point. Optional argument: the folder where data is kept (default ./data). */
public class Main {
    public static void main(String[] args) {
        if (args.length > 0 && (args[0].equalsIgnoreCase("--web") || args[0].equalsIgnoreCase("web"))) {
            String[] webArgs = new String[args.length - 1];
            System.arraycopy(args, 1, webArgs, 0, webArgs.length);
            com.lawfirm.web.WebMain.main(webArgs);
            return;
        }
        try {
            DataStore store = DataStore.open(Paths.get(args.length > 0 ? args[0] : "data"));
            new App(new AppContext(store)).run();
        } catch (IOException e) {
            System.err.println("Could not open the data folder: " + e.getMessage());
            System.exit(1);
        }
    }
}
