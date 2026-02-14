
package utils;

import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class WaitUtils {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public WaitUtils(WebDriver driver, int seconds) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(seconds));
    }

    public WebElement waitClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }
    public WebElement waitVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public void click(By locator) {
        try {
            wait.until(ExpectedConditions.elementToBeClickable(locator)).click();
        } catch (Exception e) {
            try {
                WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
                ((JavascriptExecutor) driver).executeScript(
                        "arguments[0].scrollIntoView({block:'center'});", el);
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
            } catch (Exception ex) {
                throw new RuntimeException("Failed to click: " + locator, ex);
            }
        }
        UI.pause();
    }

    public void type(By locator, String text) {
        WebElement el = waitVisible(locator);
        try { el.clear(); } catch (Exception ignored) {}
        el.sendKeys(text);
        UI.pause();
    }

    public void slowType(By locator, String text) {
        WebElement el = waitVisible(locator);
        try { el.clear(); } catch (Exception ignored) {}
        UI.slowType(el, text);
        UI.pause();
    }

    public void pressEnter(By locator) {
        WebElement el = waitVisible(locator);
        el.sendKeys(Keys.ENTER);
        UI.pause();
    }

    public void scrollIntoView(By locator) {
        WebElement el = waitVisible(locator);
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].scrollIntoView({block:'center'});", el);
        UI.pause();
    }

    public boolean exists(By locator) {
        try {
            driver.findElement(locator);
            return true;
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    public void dragByOffset(WebElement element, int xOffset, int yOffset) {
        try {
            new Actions(driver)
                    .moveToElement(element)
                    .pause(Duration.ofMillis(120))
                    .clickAndHold(element)
                    .pause(Duration.ofMillis(150))
                    .moveByOffset(xOffset, yOffset)
                    .pause(Duration.ofMillis(150))
                    .release()
                    .perform();
        } catch (Exception e) {
            ((JavascriptExecutor) driver).executeScript(
                "const el=arguments[0],dx=arguments[1],dy=arguments[2];" +
                "const r=el.getBoundingClientRect();" +
                "const sx=r.left+r.width/2, sy=r.top+r.height/2;" +
                "function fire(t,x,y){el.dispatchEvent(new MouseEvent(t,{bubbles:true,clientX:x,clientY:y,buttons:1}))}" +
                "fire('mousedown',sx,sy); fire('mousemove',sx+dx,sy+dy); fire('mouseup',sx+dx,sy+dy);",
                element, xOffset, yOffset
            );
        }
        UI.pause();
    }
}
