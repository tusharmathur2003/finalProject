
package pages;

import utils.UI;
import utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class HomePage {
    private final WebDriver driver;
    private final WaitUtils wait;

    private final By searchBox = By.xpath("//input[@placeholder='Search for products, brands and more' or @type='text']");
    private final By closePopup = By.xpath(
        "//span[contains(@class,'myntraweb-sprite') and contains(@class,'sprites-headerClose')]" +
        "|//button[normalize-space()='✕' or normalize-space()='X' or @aria-label='Close']" +
        "|//div[contains(@class,'overlay') and .//span[contains(.,'Login')]]//span[contains(@class,'sprites-headerClose')]"
    );

    public HomePage(WebDriver driver, int waitSec) {
        this.driver = driver;
        this.wait = new WaitUtils(driver, waitSec);
    }

    public void open(String baseUrl) {
        driver.get(baseUrl);
        dismissPopupIfAny();
        UI.pause();
    }

    private void dismissPopupIfAny() {
        try { if (wait.exists(closePopup)) wait.click(closePopup); } catch (Exception ignored) {}
    }

    public void searchFor(String term) {
        WebElement box = wait.waitVisible(searchBox);
        UI.pause(500);      // initial visual pause
        box.clear();
        UI.slowType(box, term);   // shows “T-shirt” typing
        UI.pause(400);
        box.sendKeys(Keys.ENTER);
        UI.pause(800);
    }
}
