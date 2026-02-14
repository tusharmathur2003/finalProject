
package utils;

public class UI {
    public static int UI_DELAY_MS = 700;   // set from Hooks
    public static int TYPE_DELAY_MS = 150; // set from Hooks

    public static void pause() {
        try { Thread.sleep(UI_DELAY_MS); } catch (InterruptedException ignored) {}
    }
    public static void pause(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
    public static void slowType(org.openqa.selenium.WebElement el, String text) {
        if (text == null) return;
        for (char c : text.toCharArray()) {
            el.sendKeys(String.valueOf(c));
            pause(TYPE_DELAY_MS);
        }
    }
}
