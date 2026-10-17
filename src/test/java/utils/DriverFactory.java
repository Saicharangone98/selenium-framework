package utils;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

public class DriverFactory {

    private static final ThreadLocal<WebDriver> driver = new ThreadLocal<>();

    public static WebDriver getDriver() {
        if (driver.get() == null) {
            driver.set(createDriverInstance());
        }
        return driver.get();
    }

    private static WebDriver createDriverInstance() {
        // 1. Resolve Browser: CLI -> config.properties -> hardcoded "chrome"
        String cliBrowser = System.getProperty("browser");
        String configBrowser = ConfigReader.getProperty("browser");
        String browser = (cliBrowser != null && !cliBrowser.isBlank())
                ? cliBrowser
                : (configBrowser != null && !configBrowser.isBlank() ? configBrowser : "chrome");
        browser = browser.trim().toLowerCase();

        // 2. Resolve Execution Mode: CLI -> config.properties -> hardcoded "local"
        String cliMode = System.getProperty("execution.mode");
        String configMode = ConfigReader.getProperty("execution.mode");
        String executionMode = (cliMode != null && !cliMode.isBlank())
                ? cliMode
                : (configMode != null && !configMode.isBlank() ? configMode : "local");
        executionMode = executionMode.trim().toLowerCase();

        // 3. Resolve Headless: CLI -> config.properties -> hardcoded false
        String cliHeadless = System.getProperty("headless");
        String configHeadless = ConfigReader.getProperty("headless");
        String headlessStr = (cliHeadless != null && !cliHeadless.isBlank())
                ? cliHeadless
                : (configHeadless != null && !configHeadless.isBlank() ? configHeadless : "false");
        boolean isHeadless = Boolean.parseBoolean(headlessStr.trim());

        System.out.printf("🔧 DriverFactory Resolved -> Browser: [%s] | Mode: [%s] | Headless: [%s]%n",
                browser, executionMode, isHeadless);
        
        if ("grid".equals(executionMode)) {
            return createRemoteDriver(browser, isHeadless);
        } else {
            return createLocalDriver(browser, isHeadless);
        }
    }

    private static WebDriver createLocalDriver(String browser, boolean isHeadless) {
        WebDriver driver;
        String targetBrowser = (browser != null) ? browser.toLowerCase().trim() : "chrome";
        switch (targetBrowser) {
            case "firefox":
                FirefoxOptions firefoxOptions = new FirefoxOptions();
                if (isHeadless) {
                    firefoxOptions.addArguments("-headless");
                }
                driver = new FirefoxDriver(firefoxOptions);
                break;

            case "edge":
                EdgeOptions edgeOptions = new EdgeOptions();
                if (isHeadless) {
                    edgeOptions.addArguments("--headless=new");
                    edgeOptions.addArguments("--disable-gpu");
                    edgeOptions.addArguments("--no-sandbox");
                }
                driver = new EdgeDriver(edgeOptions);
                break;

            case "chrome":
            default:
                driver = new ChromeDriver(getChromeOptions(isHeadless));
                break;
        }
        return driver;
    }

    private static WebDriver createRemoteDriver(String browser, boolean isHeadless) {
        String gridUrlStr = ConfigReader.getProperty("grid.url");
        try {
            URL gridUrl = URI.create(gridUrlStr).toURL();
            if ("firefox".equals(browser)) {
                FirefoxOptions options = new FirefoxOptions();
                if (isHeadless) options.addArguments("-headless");
                return new RemoteWebDriver(gridUrl, options);
            } else {
                return new RemoteWebDriver(gridUrl, getChromeOptions(isHeadless));
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("Invalid Selenium Grid URL: " + gridUrlStr, e);
        }
    }

    private static ChromeOptions getChromeOptions(boolean isHeadless) {
        ChromeOptions options = new ChromeOptions();
        if (isHeadless) {
            options.addArguments("--headless=new");
            options.addArguments("--no-sandbox");
            options.addArguments("--disable-dev-shm-usage");
            options.addArguments("--window-size=1920,1080");
        }
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("credentials_enable_service", false);
        prefs.put("profile.password_manager_leak_detection", false);
        options.setExperimentalOption("prefs", prefs);
        return options;
    }

    public static void quitDriver() {
        if (driver.get() != null) {
            driver.get().quit();
            driver.remove();
        }
    }
}