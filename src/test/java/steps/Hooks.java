
package steps;

import Base.DriverFactory;
import utils.UI;
import io.cucumber.java.After;
import io.cucumber.java.Before;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class Hooks {

    public static final Properties config = new Properties();

    @Before
    public void setUp() throws IOException {
        try (FileInputStream fis = new FileInputStream("src/test/resources/config/config.properties")) {
            config.load(fis);
        }

        // ✅ Safe parse: trims & ignores inline comments/letters
        UI.UI_DELAY_MS   = getIntProp("uiDelayMs", 700);
        UI.TYPE_DELAY_MS = getIntProp("typeDelayMs", 150);

        String browser = config.getProperty("browser", "chrome");
        System.setProperty("headless", config.getProperty("headless", "false"));
        DriverFactory.initDriver(browser);
    }

    private int getIntProp(String key, int defVal) {
        try {
            String raw = config.getProperty(key);
            if (raw == null) return defVal;
            // remove anything after a '#' comment and non-digits
            String cleaned = raw.split("#", 2)[0].trim().replaceAll("[^0-9-]", "");
            if (cleaned.isEmpty() || cleaned.equals("-")) return defVal;
            return Integer.parseInt(cleaned);
        } catch (Exception e) {
            return defVal;
        }
    }

    @After
    public void tearDown() {
        DriverFactory.quitDriver();
    }
}
