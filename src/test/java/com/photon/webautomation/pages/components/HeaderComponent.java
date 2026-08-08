package com.photon.webautomation.pages.components;

import com.photon.webautomation.utils.ElementUtils;
import com.photon.webautomation.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;

/**
 * COMPONENT OBJECT.
 *
 * The header appears on every screen. Without components, each of six page classes
 * re-declares the cart badge locator and the burger menu, and a header redesign
 * becomes a six-file change. Modelling repeated widgets separately is also what
 * stops page classes growing to 800 lines.
 *
 * The same argument applies far more strongly to a results GRID: one implementation
 * of "get the row containing X", "sort by column Y", "read cell Z" pays for itself
 * across every screen with a table.
 */
public class HeaderComponent {

    private final ElementUtils elements;
    private final WaitUtils waits;

    @FindBy(css = ".shopping_cart_link")
    private WebElement cartLink;

    @FindBy(css = ".shopping_cart_badge")
    private WebElement cartBadge;

    @FindBy(id = "react-burger-menu-btn")
    private WebElement burgerMenu;

    @FindBy(id = "logout_sidebar_link")
    private WebElement logoutLink;

    public HeaderComponent(WebDriver driver) {
        this.elements = new ElementUtils(driver);
        this.waits = new WaitUtils(driver);
        PageFactory.initElements(driver, this);
    }

    public int cartItemCount() {
        String badge = elements.textOrEmpty(By.cssSelector(".shopping_cart_badge"));
        return badge.isEmpty() ? 0 : Integer.parseInt(badge);
    }

    public void openCart() {
        elements.click(cartLink);
    }

    public void logout() {
        elements.click(burgerMenu);
        elements.click(logoutLink);
    }
}
