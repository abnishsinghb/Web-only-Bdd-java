# Low Level Design — Simple Web BDD Automation Framework

**Companion to:** `HLD-Web-BDD-Framework.md`
**Scope:** Web UI only — Java · Selenium 4 · Cucumber 7 · TestNG · Maven
**Code:** `selenium-cucumber-web-framework/` (runnable Maven project)
**Version:** 1.0 · August 2026

This document gives the complete folder structure, then specifies every class: its
responsibility, its collaborators, its key methods, the design pattern it implements, and — the
column interviewers actually probe — **the failure it exists to prevent**.

---

## 1. Complete folder structure

```
selenium-cucumber-web-framework/
│
├── pom.xml                     build, 10 dependencies, env profiles, Surefire, Allure
├── testng.xml                  suite definition, parallel config, listeners
├── Jenkinsfile                 pipeline as code
├── README.md                   how to run, how to add a test
├── .gitignore                  target/, logs, IDE, LOCAL CREDENTIALS
│
└── src/test/
    │
    ├── java/com/photon/webautomation/
    │   │
    │   ├── core/                       ── framework engine (rarely changes)
    │   │   ├── driver/
    │   │   │   ├── BrowserType.java            enum — fail fast on a bad browser name
    │   │   │   ├── DriverFactory.java          FACTORY — local vs RemoteWebDriver
    │   │   │   └── DriverManager.java          THREADLOCAL — the parallelism keystone
    │   │   ├── config/
    │   │   │   ├── ConfigManager.java          SINGLETON — precedence resolution
    │   │   │   └── FrameworkConfig.java        typed view over the property bag
    │   │   ├── context/
    │   │   │   ├── TestContext.java            DI ROOT — one instance per scenario
    │   │   │   ├── ScenarioContext.java        typed key/value store (EnumMap)
    │   │   │   └── PageObjectManager.java      lazy page-object cache
    │   │   ├── exceptions/
    │   │   │   └── FrameworkException.java     unchecked wrapper carrying context
    │   │   └── listeners/
    │   │       ├── WebDriverEventListener.java DECORATOR — auto-logs every action
    │   │       ├── TestNGListener.java         run banner + pass/fail summary
    │   │       ├── RetryAnalyzer.java          bounded, REPORTED retry
    │   │       └── RetryListener.java          applies the analyser suite-wide
    │   │
    │   ├── pages/                      ── the ONLY layer that knows a locator exists
    │   │   ├── BasePage.java                   abstract parent — holds shared STATE
    │   │   ├── LoginPage.java
    │   │   ├── ProductsPage.java
    │   │   ├── CartPage.java
    │   │   ├── CheckoutPage.java
    │   │   └── components/
    │   │       └── HeaderComponent.java        COMPONENT OBJECT — reusable widget
    │   │
    │   ├── stepdefinitions/            ── glue only, NO Selenium calls
    │   │   ├── ui/
    │   │   │   ├── LoginSteps.java
    │   │   │   ├── ProductSteps.java
    │   │   │   └── CheckoutSteps.java
    │   │   └── common/
    │   │       └── CommonSteps.java            navigation, titles — KEEP SMALL
    │   │
    │   ├── hooks/
    │   │   └── Hooks.java                      @Before / @AfterStep / @After
    │   │
    │   ├── runners/
    │   │   ├── SmokeRunner.java                @smoke, gates every commit
    │   │   ├── RegressionRunner.java           @regression, gates the merge
    │   │   └── FailedTestRunner.java           re-runs target/rerun.txt
    │   │
    │   ├── utils/                      ── stateless helpers
    │   │   ├── WaitUtils.java                  EVERY wait goes through here
    │   │   ├── ElementUtils.java               safe interaction primitives
    │   │   ├── ScreenshotUtils.java            bytes for report, file for artefacts
    │   │   ├── JsonReader.java                 reference test data
    │   │   └── DataGenerator.java              thread-safe unique synthetic data
    │   │
    │   ├── constants/
    │   │   ├── FrameworkConstants.java         paths, timeouts, retry bound
    │   │   └── ContextKey.java                 enum — typo becomes a compile error
    │   │
    │   └── enums/
    │       └── Environment.java                DEV / QA / UAT
    │
    └── resources/
        ├── features/               Gherkin, foldered by BUSINESS AREA (not by page)
        │   ├── login/login.feature
        │   ├── cart/cart.feature
        │   └── checkout/checkout.feature
        ├── config/
        │   ├── config.properties   committed defaults, NO secrets
        │   ├── dev.properties
        │   ├── qa.properties
        │   └── uat.properties
        ├── testdata/
        │   └── users.json          REFERENCE data only
        ├── log4j2.xml
        └── allure.properties

target/                             generated, git-ignored, published as CI artefacts
├── cucumber-reports/               report.html, cucumber.json
├── allure-results/                 raw result files
├── screenshots/                    failure screenshots
├── logs/                           rolling execution log
└── rerun.txt                       failed scenarios, consumed by FailedTestRunner
```

### 1.1 What is *not* here, and why

Compared with a hybrid UI+API+DB framework, these packages are deliberately absent:

| Absent | Reason |
|--------|--------|
| `api/` — clients, specs, models | No REST layer in scope. Nothing in the framework speaks HTTP except WebDriver |
| `db/` — connection manager, query utilities | No persistence verification in scope |
| `schemas/` — JSON Schema files | Contract validation belongs to the API layer that does not exist here |
| `stepdefinitions/api/`, `stepdefinitions/db/` | Only `ui/` and `common/` remain |
| REST Assured, JSON Schema validator, HikariCP, JDBC driver, Apache POI, allure-rest-assured | **Six fewer dependencies** to version, upgrade and CVE-triage. Jackson stays — `JsonReader` still uses it for reference test data |

**Also note there is no `src/main/java`.** This is a test project — everything lives under
`src/test`. The moment you publish `core` and `utils` as a reusable library for other teams,
*that* is when you split them into a separate module under `src/main/java` and version it in
Artifactory. Being able to explain that split is a senior signal.

---

## 2. Package dependency map

```
   features/  (resources — not Java, no imports)
        :
        : matched by step text
        v
   stepdefinitions/ui  +  stepdefinitions/common
        |                    |
        |  ctx.pages()       |
        v                    v
   core/context  ---------> pages/  ------> pages/components/
        |                    |                    |
        |                    +--------+-----------+
        |                             |
        v                             v
   core/config              utils/  (WaitUtils, ElementUtils, ScreenshotUtils)
        |                             |
        +--------------+--------------+
                       v
                 core/driver  ------> core/listeners
                       |
                       v
                 core/exceptions   constants/   enums/

   hooks/     -> core/driver, core/context, utils/     (lifecycle only)
   runners/   -> nothing (annotations only)

   ARROWS POINT ONE WAY. There is no cycle anywhere in this graph, and an
   ArchUnit test in the build asserts that.
```

---

## 3. Core — driver package

### 3.1 `DriverManager` — the parallelism keystone

| | |
|---|---|
| **Pattern** | ThreadLocal registry |
| **State** | `private static final ThreadLocal<WebDriver> DRIVER` |
| **Lifetime** | Created by `@Before(order=1)`, destroyed by `@After(order=0)` |

```java
public final class DriverManager {

    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverManager() { }                        // utility class — no instances

    public static void set(WebDriver driver) { DRIVER.set(driver); }

    public static WebDriver get() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new FrameworkException("WebDriver not initialised for thread '"
                    + Thread.currentThread().getName()
                    + "'. The @Before hook creates it — is the hooks package in `glue`?");
        }
        return driver;
    }

    public static boolean isInitialised() { return DRIVER.get() != null; }

    public static void unload() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            try { driver.quit(); } finally { DRIVER.remove(); }   // <-- the important line
        }
    }
}
```

**The two failures this prevents:**

1. `public static WebDriver driver;` — one shared browser. Every thread fights over the same
   window and the suite produces nonsense. When an interviewer asks *"what breaks when you go
   parallel?"*, this is the first answer.
2. `quit()` without `remove()`. TestNG worker threads are **pooled and long-lived** on a CI agent,
   so the ThreadLocal entry survives the scenario and holds a dead driver reference. One leak per
   scenario; a 2000-scenario nightly run dies of memory exhaustion, and the stack trace points
   nowhere near the cause.

**Why the error message names the `glue` package:** in a web-only framework the driver is created
unconditionally (there are no API-only scenarios), so a missing driver almost always means the
hooks package was left out of `glue` — and saying so in the message saves an afternoon.

### 3.2 `DriverFactory`

| | |
|---|---|
| **Pattern** | Factory |
| **Inputs** | `FrameworkConfig` — browser, headless, execution mode, grid URL, download dir |
| **Output** | A `WebDriver` already wrapped in `EventFiringDecorator` |

| Decision | Reason |
|----------|--------|
| `switch` expression over `BrowserType` | Exhaustive — adding a browser to the enum **breaks the build** until it is handled |
| Returns `RemoteWebDriver` when `execution.mode=remote` | Same suite on a laptop and on Selenoid, one property |
| **Implicit wait is never set** | Mixing implicit and explicit waits produces unpredictable compound timeouts — a documented Selenium trap. All waiting goes through `WaitUtils` |
| `--no-sandbox`, `--disable-dev-shm-usage` | Required for Chrome inside a CI container; without the second, Chrome crashes on a small `/dev/shm` |
| `--incognito` | Clean profile per scenario — no cookie bleed between scenarios on the same agent |
| Returns the decorated driver, not the raw one | Every click / type / navigate is logged with zero log statements in tests |

### 3.3 `BrowserType`

An enum with a `from(String)` factory that throws `FrameworkException` listing the valid values.

**Rationale:** `-Dbrowser=chorme` fails at **startup with a readable message**, rather than falling
through to a null driver forty steps later.

---

## 4. Core — configuration package

### 4.1 `ConfigManager` — resolution algorithm

```java
private String resolve(String key) {
    String sys = System.getProperty(key);                              // 1. -Dbrowser=firefox
    if (notBlank(sys)) return sys;

    String env = System.getenv(key.toUpperCase().replace('.', '_'));   // 2. TEST_USER_PASSWORD
    if (notBlank(env)) return env;

    return merged.getProperty(key);   // 3. <env>.properties overlaid on 4. config.properties
}
```

| Aspect | Design |
|--------|--------|
| Instantiation | **Singleton** via the holder idiom — lazy, class-loader-guaranteed single initialisation, no `synchronized` on the hot path |
| Mutability | Loaded once, never written after construction — safe to read from N threads with no locking |
| Missing key | `get(key)` **throws**, naming the key and all four places checked. Fail fast at scenario start, never `null` mid-run |
| Type errors | `getInt` throws `FrameworkException` naming the key and the offending value |
| Secrets | Never in a committed file. `test.user.password` resolves from `TEST_USER_PASSWORD`, injected by the CI credential store |

### 4.2 `FrameworkConfig` — typed view

```java
public String  baseUrl()         { return cm.get("base.url"); }
public String  browser()         { return cm.get("browser", "chrome"); }
public boolean headless()        { return cm.getBoolean("headless", false); }
public boolean isRemote()        { return "remote".equalsIgnoreCase(executionMode()); }
public int     explicitTimeout() { return cm.getInt("timeout.explicit", 15); }
public int     pageLoadTimeout() { return cm.getInt("timeout.pageload", 30); }
public int     retryCount()      { return cm.getInt("retry.count", 0); }
```

**Why it exists:** `get("timeout.explict")` compiles and returns `null`; `cfg.explicitTimeout()`
does not compile if misspelled. This converts a config typo from a mid-run `NullPointerException`
into a build failure.

### 4.3 Property files

| File | Contains | Committed? |
|------|----------|-----------|
| `config.properties` | Defaults that differ per **run**: browser, headless, execution mode, retry count, screenshot flags | Yes |
| `qa.properties` / `dev.properties` / `uat.properties` | Values that differ per **environment**: `base.url`, timeouts, test usernames | Yes |
| — | Passwords and any credential | **Never.** Environment variable only |

`timeout.explicit` living in the environment file is deliberate: UAT is shared and slower than
QA, so a timeout is an **environment** property, not a code property.

---

## 5. Core — context and dependency injection

**This is the section interviewers probe hardest.** It answers *"how do you share state between
step definitions?"* — the question that reveals whether someone built a framework or inherited one.

### 5.1 Object graph and lifetime

```
   Cucumber begins a scenario
              |
              v
   PicoContainer inspects each step-definition class the scenario needs
   and sees a constructor parameter of type TestContext
              |
              v
   +---------------------------------------------------------------+
   |  TestContext            << ONE INSTANCE PER SCENARIO >>        |
   |                                                                |
   |    ScenarioContext    EnumMap<ContextKey,Object>     eager      |
   |    FrameworkConfig    JVM singleton reference        eager      |
   |    PageObjectManager                                 LAZY       |
   +---------------------------------------------------------------+
              |
              |  the SAME instance is injected into ALL of:
              v
     Hooks     LoginSteps     ProductSteps     CheckoutSteps     CommonSteps
              |
              v
   Scenario ends -> the entire graph becomes garbage.
   Nothing to reset. Nothing leaks into the next scenario.
```

### 5.2 The lazy-initialisation gotcha — raise this unprompted

`PageObjectManager` must be created **lazily**, not in the `TestContext` constructor.

**Sequence:** PicoContainer builds `TestContext` *before* it invokes the `@Before` hook — because
the hook class itself takes `TestContext` as a constructor parameter. At that moment
`DriverManager.get()` would throw, since the driver has not been created yet.

```java
public PageObjectManager pages() {
    return pages == null ? (pages = new PageObjectManager()) : pages;
}
```

Building page objects eagerly in the constructor is the single most common way to break this
design, and it produces a confusing "driver not initialised" failure on **every** scenario.

The same reasoning applies inside `PageObjectManager` itself — each page object is built on first
use, both to avoid the ordering problem and because `PageFactory.initElements()` is not free
(re-proxying every `@FindBy` field on each construction).

### 5.3 `ScenarioContext`

```java
private final Map<ContextKey, Object> store = new EnumMap<>(ContextKey.class);

public <T> T get(ContextKey key, Class<T> type) {
    Object value = store.get(key);
    if (value == null)           throw new FrameworkException("No value for key '" + key + "'…");
    if (!type.isInstance(value)) throw new FrameworkException("Key '" + key + "' holds a "
                                       + value.getClass().getSimpleName()
                                       + ", not a " + type.getSimpleName());
    return type.cast(value);
}
```

| Decision | Reason |
|----------|--------|
| `EnumMap`, not `HashMap<String,Object>` | Faster, and a typo in a key becomes a **compile error** |
| **Not** `ConcurrentHashMap` | One scenario == one thread. If this ever needed to be concurrent, that would be a design smell worth investigating, not a fix to apply |
| Typed `get(key, Class<T>)` | Fails with a readable message at the point of misuse, rather than a `ClassCastException` in the caller |

### 5.4 The alternatives, and why they were rejected

| Alternative | Why not |
|-------------|---------|
| `public static` fields | Kills parallelism permanently; needs manual reset between scenarios; the reset is always forgotten eventually |
| `BaseSteps` with `protected` fields, every step class extends it | Inheritance used for state sharing — fragile, and a step class can only extend one thing |
| A singleton `Map<Long, State>` keyed by thread id | Re-implements `ThreadLocal` badly, and leaks: nothing removes entries when a pooled thread is reused |
| Spring DI | Perfectly valid — the right choice **if the project already uses Spring**. PicoContainer is chosen here for weight: one dependency, zero configuration |

---

## 6. Core — listeners

| Class | Interface | Responsibility | Design note |
|-------|-----------|----------------|-------------|
| `WebDriverEventListener` | `WebDriverListener` (Selenium 4) | Log every navigate / click / sendKeys / findElement | **Decorator pattern**, applied in `DriverFactory` via `EventFiringDecorator`. Masks anything typed into a `type="password"` input — a framework that leaks credentials into a CI log is a security incident |
| `TestNGListener` | `ITestListener`, `ISuiteListener` | Run banner (env, browser, threads) and pass/fail/skip summary | Deliberately thin — Cucumber's own plugins own per-scenario reporting |
| `RetryAnalyzer` | `IRetryAnalyzer` | Bounded re-run of a failed scenario | `MAX` from `retry.count`, **default 0**. Every retry logged at WARN with the attempt number and failure message |
| `RetryListener` | `IAnnotationTransformer` | Attaches the analyser to every test method | Registered in `testng.xml`, so retries are enabled centrally per pipeline, not per developer |

**On retries.** Blanket retries hide genuine intermittent *product* defects — precisely the class
of bug most worth finding. The rule: retries must be **counted and reported**, never silently
folded into the pass count. A suite that only goes green on the second attempt is not green.

---

## 7. Pages layer

### 7.1 `BasePage`

```java
public abstract class BasePage {

    protected final WebDriver      driver;
    protected final WaitUtils      waits;
    protected final ElementUtils   elements;
    protected final FrameworkConfig config;

    protected BasePage(WebDriver driver) {
        this.driver   = driver;
        this.waits    = new WaitUtils(driver);
        this.elements = new ElementUtils(driver);
        this.config   = ConfigManager.config();
        PageFactory.initElements(driver, this);   // so no subclass has to remember
    }

    protected void open(String path) {
        driver.get(config.baseUrl() + path);
        waits.pageLoaded();
    }

    /** Every page declares how to recognise itself. */
    public abstract boolean isLoaded();
}
```

**Why an abstract class and not an interface** — a standard interview question. It carries shared
**state**: the driver, the waits, the element helper. Interfaces model a *capability*; abstract
classes model an *is-a* relationship **with state**. If `BasePage` had no fields, an interface
with default methods would be the better choice — and saying that shows you understand the
distinction rather than reciting it.

**Why `isLoaded()` is abstract** — a wrong-page failure then reports *"expected ProductsPage"*
instead of surfacing as a confusing `NoSuchElementException` four steps later.

### 7.2 Page object contract

```java
public class LoginPage extends BasePage {

    @FindBy(id = "user-name")    private WebElement usernameInput;   // PRIVATE
    @FindBy(id = "password")     private WebElement passwordInput;
    @FindBy(id = "login-button") private WebElement loginButton;

    public LoginPage(WebDriver driver) { super(driver); }

    @Override
    public boolean isLoaded() { return elements.isDisplayed(By.id("login-button")); }

    public ProductsPage loginAs(String username, String password) {   // returns NEXT page
        elements.type(usernameInput, username);
        elements.type(passwordInput, password);
        elements.click(loginButton);
        return new ProductsPage(driver);
    }

    /** Negative path: we stay here, so the return type says so. */
    public LoginPage loginExpectingFailure(String username, String password) { … return this; }

    public String errorMessage() {              // REPORTS state — asserts nothing
        return elements.textOrEmpty(By.cssSelector("[data-test='error']"));
    }
}
```

| Rule | Reason | Review gate |
|------|--------|-------------|
| Locators are `private` | If a step needs an element, the page needs a method | Any `public By` is rejected |
| Methods named as business actions | `loginAs`, not `clickLoginButton` | A method named after a widget is rejected |
| Return the next page object | Illegal flows fail at **compile time**; steps read as a chain | `void` on a navigating method is questioned |
| **No assertions** | The page reports state; the step decides correctness. Mixing them kills reuse across scenarios with different expectations | Any `assert*` in `pages/` is rejected |
| **No test data** | A page never knows a username — it receives one | Any literal credential is rejected |
| Prefer `data-testid` / `id` / `aria-label` | A locator anchored to a CSS class is a maintenance bill with a delayed invoice | Class-based selectors get a comment asking for a hook |

### 7.3 Page navigation state machine

Because every navigating method returns the next page object, the page classes form an explicit,
**compiler-checked** state machine:

```
                    open("/")
                       |
                       v
                +---------------+
                |   LoginPage   |
                +-------+-------+
                        |
        loginAs(user,pw)|            loginExpectingFailure(...)
                        |                     |
                        v                     v
                +---------------+       +-------------+
                | ProductsPage  |       |  LoginPage  |  (stays, errorMessage() readable)
                +-------+-------+       +-------------+
                        |
     addToCart(product) | (returns this — no navigation)
                        |
             openCart() |
                        v
                +---------------+
                |   CartPage    |
                +-------+-------+
                        |
        continueShopping()  <---------------+
                        |                   |
              checkout() |                  |
                        v                   |
                +----------------+          |
                |  CheckoutPage  |----------+
                +-------+--------+
                        |
   enterDeliveryDetails()| (returns this)
              finish()   |
                        v
                confirmationMessage()

   WHY THIS MATTERS: you cannot write `loginPage.checkout()` — it does not
   compile. An illegal user journey is caught by the compiler, not by a
   confusing NoSuchElementException at runtime.
```

### 7.4 Component objects

`HeaderComponent` models the header — cart badge, burger menu, logout — that appears on every
screen.

Without components, six page classes each re-declare the cart badge locator, and a header redesign
becomes a six-file change. The argument is far stronger for a **results grid**: one implementation
of *"get the row containing X"*, *"sort by column Y"*, *"read cell Z"* pays for itself across every
screen with a table, and it is what stops page classes growing to 800 lines.

### 7.5 Locator strategy

`ProductsPage.addToCart(String productName)` builds `[data-test='add-to-cart-<slug>']` from the
**business identifier**, not a positional index. *"The third add button"* breaks the moment the
catalogue changes; *"the add button for Sauce Labs Backpack"* does not.

### 7.6 Beyond plain POM — worth raising in interview

> "Beyond plain POM I keep multi-page business flows in **task classes** rather than page classes
> — `CheckoutTask.buyAndConfirm(...)` composes several pages. That's a Screenplay-lite approach
> and it stops page objects accumulating business rules that don't belong to any single screen."

---

## 8. Step definitions layer

### 8.1 The contract — exactly three things

```java
public class LoginSteps {

    private final TestContext ctx;

    public LoginSteps(TestContext ctx) { this.ctx = ctx; }   // constructor injection

    @Given("the shopper is on the login page")
    public void onLoginPage() {
        ctx.pages().loginPage().open();
    }

    @When("the shopper logs in as {string} with password {string}")
    public void logsIn(String username, String password) {
        ctx.pages().loginPage().loginAs(username, password);   // 1. read  2. call
        ctx.set(ContextKey.LOGGED_IN_USER, username);
    }

    @Then("the login error message is {string}")
    public void loginErrorIs(String expected) {
        assertThat(ctx.pages().loginPage().errorMessage())
            .as("Login error banner")     // 3. assert — .as() makes the FAILURE message
            .isEqualTo(expected);         //    say what was checked, not just X != Y
    }
}
```

**Contains none of:** `WebDriver`, `By`, `WebDriverWait`, `Thread.sleep`, business logic.
**Length target:** under ten lines. Longer means something belongs in a page object.

`driver.findElement(...)` inside a step definition is the most common code-review rejection in a
BDD framework, and it defeats the entire point of the layer — a UI change would then touch thirty
files instead of one.

### 8.2 Why only two sub-folders

| Folder | Contains |
|--------|----------|
| `ui/` | Steps that drive the browser through page objects, grouped by business area |
| `common/` | Navigation, page title, URL assertions. **Keep small** — a bloated `CommonSteps` means steps are being written for convenience rather than meaning |

In a hybrid framework you would also have `api/` and `db/`. Here there are only two, which also
makes the **duplicate step definition** problem easier to manage: Cucumber matches step text
**globally**, not per file, so two classes both defining `@Given("a user is logged in")` is a
runtime error. Grouping by business area plus a naming convention makes collisions visible at
review time.

### 8.3 Parameter typing and Cucumber expressions

| Gherkin | Java | Note |
|---------|------|------|
| `{string}` | `String` | Quoted in the feature file |
| `{int}` | `int` | Unquoted number |
| `item(s)` | — | Optional text — matches "1 item" and "3 items" from one definition |
| Data table → `List<String>` | one column | Adding three items = **one logical action** |
| Data table → `Map<String,String>` | two columns | Field/value assertion sets |
| `Scenario Outline` + `Examples` | one execution per row | Use when rows must **fail independently** |

**The distinction to state explicitly:** *Data Table* when the rows are one logical action;
*Scenario Outline* when each row is a separate test case that must pass or fail on its own. Most
candidates use them interchangeably; knowing why they differ is a differentiator.

---

## 9. Hooks — lifecycle specification

| Hook | Order | Does | Design note |
|------|-------|------|-------------|
| `beforeScenario` | `@Before(0)` | Generate a correlation id, push it and the scenario name into Log4j2 `ThreadContext` (MDC), force config load | Must run first — everything depends on config. Forcing the load here means broken config fails at scenario **start**, not mid-run |
| `startBrowser` | `@Before(1)` | `DriverManager.set(DriverFactory.create())` | Unconditional in a web-only framework — every scenario needs a browser, so no tag guard is needed |
| `afterStep` | `@AfterStep` | Screenshot on failure, attached to the **scenario** | Attaching to the scenario places the image on the *failing step* in the report — the single highest-value diagnostic in the framework |
| `cleanUpTestData` | `@After(1)` | Undo what the scenario created, **through the UI**, while the driver is alive | Wrapped in try/catch: **never fail a passing scenario on cleanup** |
| `tearDown` | `@After(0)` | Log the current URL on failure, save the screenshot file, `DriverManager.unload()`, `ThreadContext.clearAll()` | Runs last |

### 9.1 The ordering rule

```
   @Before :  LOWER order runs FIRST      0 -> 1 -> 2
   @After  :  HIGHER order runs FIRST     2 -> 1 -> 0
```

The two directions are **opposite**. That is what lets `@After(order=1)` cleanup run *while the
driver is still alive*, and `@After(order=0)` dispose the driver last. Get it backwards and every
cleanup fails against a dead session — silently, because cleanup failures are swallowed.

### 9.2 The anti-pattern this prevents

Putting driver creation in `@BeforeAll` instead of `@Before`. You then share one browser across
every scenario, sessions leak state into each other, and parallel execution becomes impossible.

### 9.3 UI-only cleanup

With no API to call, cleanup is a short UI journey:

```java
@After(order = 1)
public void cleanUp() {
    if (!DriverManager.isInitialised()) return;
    try {
        if (ctx.scenario().contains(ContextKey.CART_ITEM_COUNT)) {
            ctx.pages().cartPage().removeAllItems();   // leave the account as we found it
        }
    } catch (RuntimeException e) {
        LOG.warn("UI cleanup failed — continuing: {}", e.getMessage());
    }
}
```

This is slower and less reliable than a `DELETE /cart` call, and that is an honest cost of the
web-only scope. The mitigation is to **prefer read-only scenarios** wherever the behaviour under
test allows it.

---

## 10. Runners

| Runner | Tags | Parallel | Purpose |
|--------|------|----------|---------|
| `SmokeRunner` | `@smoke and not @wip` | yes | Under 10 minutes. Gates every commit |
| `RegressionRunner` | `@regression and not @wip` | yes | Runs on merge to main |
| `FailedTestRunner` | reads `@target/rerun.txt` | **no** | Re-runs only the previous failures |

```java
@CucumberOptions(
    features = "src/test/resources/features",
    glue     = {"com.photon.webautomation.stepdefinitions",
                "com.photon.webautomation.hooks"},          // BOTH package roots
    tags     = "@regression and not @wip",
    plugin   = {"pretty",
                "html:target/cucumber-reports/report.html",
                "json:target/cucumber-reports/cucumber.json",
                "rerun:target/rerun.txt",
                "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"},
    monochrome = true)
public class RegressionRunner extends AbstractTestNGCucumberTests {

    @Override
    @DataProvider(parallel = true)        // <-- THE ONE LINE that enables parallelism
    public Object[][] scenarios() { return super.scenarios(); }
}
```

**Three things to know about this class:**

1. `glue` must point at the package roots for **both step definitions AND hooks**. A hooks package
   left out of `glue` is the single most common cause of "step undefined" and "driver not
   initialised" confusion.
2. The overridden `@DataProvider(parallel = true)` is what makes `thread-count` in `testng.xml`
   mean anything. Without it, Cucumber feeds every scenario through one serial data provider and
   the thread count silently does nothing.
3. `tags` in the annotation is only a **default**. `-Dcucumber.filter.tags=…` on the command line
   overrides it — which is how one runner class serves every pipeline stage.

`FailedTestRunner` is deliberately **serial**: a rerun is usually an investigation into flakiness,
and parallelism is a variable you want removed while you investigate.

### 10.1 `testng.xml`

```xml
<suite name="RegressionSuite" parallel="methods" thread-count="4"
       data-provider-thread-count="4">
  <listeners>
    <listener class-name="com.photon.webautomation.core.listeners.TestNGListener"/>
    <listener class-name="com.photon.webautomation.core.listeners.RetryListener"/>
  </listeners>
  <test name="Regression">
    <classes><class name="com.photon.webautomation.runners.RegressionRunner"/></classes>
  </test>
</suite>
```

Concurrency lives here, not in code — the thread count changes without a recompile.
`data-provider-thread-count` matters as much as `thread-count`: Cucumber scenarios arrive through
the data provider, so leaving it at the default (10) while `thread-count` is 4 gives you a
different concurrency than you think.

---

## 11. Utilities

### 11.1 `WaitUtils` — the main defence against flakiness

Every wait in the framework routes through here. Three things that buys:

1. Timeouts become configurable **per environment** — UAT is shared and slower than QA.
2. Every wait is logged uniformly.
3. It makes doing the right thing **easier** than adding a `Thread.sleep`, which is the only
   durable way to keep sleeps out of a codebase.

```java
public <T> T until(Function<WebDriver, T> condition, String description) {
    return new FluentWait<>(driver)
        .withTimeout(Duration.ofSeconds(cfg.explicitTimeout()))
        .pollingEvery(Duration.ofMillis(cfg.pollingMillis()))
        .ignoring(NoSuchElementException.class, StaleElementReferenceException.class)
        .withMessage(description)
        .until(condition);
}
```

The `FluentWait` variant handles the awkward cases — an async grid refresh, a value that settles
after a poll — and ignoring stale elements *while polling* removes exactly the class of flakiness
a plain `WebDriverWait` leaves behind.

**Standard conditions exposed:** `visible(WebElement)`, `visible(By)`, `clickable`, `allVisible`,
`invisible`, `textToBe`, `urlContains`, `pageLoaded` (polls `document.readyState`).

### 11.2 `ElementUtils` — bounded stale retry

```java
private <T> T retrying(Callable<T> action, String name) {
    StaleElementReferenceException last = null;
    for (int attempt = 0; attempt <= STALE_ELEMENT_RETRIES; attempt++) {
        try { return action.call(); }
        catch (StaleElementReferenceException e) { last = e; }
    }
    throw last;
}
```

**Bounded, not infinite.** A stale element on a re-rendering SPA is normal and worth one retry; a
stale element that *persists* is a real defect and must surface as a failure rather than be spun
on until the suite times out.

`jsClick()` is kept **separate** from `click()` on purpose, so a JavaScript click is a visible,
reviewable decision in the diff. A framework where every click silently falls back to JavaScript
will pass tests against a UI a real user cannot operate — which is worse than a failing test.

`isDisplayed()` returns `false` on timeout rather than throwing: **absence is an answer, not an
error.**

### 11.3 The rest

| Class | Key design point |
|-------|------------------|
| `ScreenshotUtils` | Returns **bytes** for report attachment and writes a **file** for CI artefacts. Never throws — a screenshot failure must not mask the real failure |
| `JsonReader` | Jackson with `FAIL_ON_UNKNOWN_PROPERTIES=false`. JSON over Excel because it **diffs and merges**, so a data change is reviewable in a pull request |
| `DataGenerator` | Uniqueness = **thread id + epoch millis + counter**. Without the thread id, two parallel scenarios generate the same "unique" value inside one millisecond, and the resulting failure looks like a product bug for a week |

### 11.4 `constants` and `enums`

- **`FrameworkConstants`** — screenshot/log/report directories, the rerun file path, the stale
  retry bound. One place to change, and it makes magic strings visible at review.
- **`ContextKey`** — an enum of scenario-context keys. `ctx.get("logedInUser")` compiles and
  returns null; `ctx.get(ContextKey.LOGED_IN_USER, …)` does not compile.
- **`Environment`** — `DEV`, `QA`, `UAT`.

---

## 12. Sequence — one scenario, end to end

```
 FEATURE                   STEP DEFINITION        PAGE / UTIL              BROWSER
 -------                   ---------------        -----------              -------

 Given the shopper is
 on the login page
      |
      +-------------------> LoginSteps
                               |
                               +-------> ctx.pages().loginPage().open()
                                              |
                                              +-- driver.get(baseUrl) ----> [ page loads ]
                                              +-- waits.pageLoaded()

 When the shopper logs in
 as "standard_user"
      |
      +-------------------> LoginSteps
                               |
                               +-------> LoginPage.loginAs(user, pw)
                                              |
                                              +-- ElementUtils.type ---+
                                              |        |               |
                                              |   WaitUtils.visible    |
                                              |        |               v
                                              |        +--------> WebDriver --> [ typing ]
                                              |
                                              +-- returns ProductsPage  (compile-time flow check)
                               |
                          ctx.set(LOGGED_IN_USER, "standard_user")     [ScenarioContext]

 [@AfterStep]  step failed? -> ScreenshotUtils.captureBytes()
                            -> scenario.attach(png)  ---> lands on the FAILING step in Allure

 Then the product
 catalogue is displayed
      |
      +-------------------> LoginSteps
                               |
                               +-------> ProductsPage.isLoaded()   (reports state)
                               |
                          assertThat(loaded).as("Products page loaded for '%s'", user).isTrue()

 [@After(1)]  cleanUpTestData  -> CartPage.removeAllItems()    (driver still alive)
 [@After(0)]  tearDown         -> DriverManager.unload()       (quit + ThreadLocal.remove)
                               -> ThreadContext.clearAll()
```

---

## 13. Error handling and failure diagnostics

| Failure | Surfaces as | Diagnostic produced |
|---------|-------------|---------------------|
| Element not found / not visible | `TimeoutException` from `WaitUtils` | Screenshot on the failing step, current URL, driver event log, the wait's description |
| Driver not created | `FrameworkException` naming the thread and pointing at `glue` | — |
| Config key missing | `FrameworkException` naming the key and all four places checked | Fails at scenario start, not mid-run |
| Missing test data file | `FrameworkException` naming the classpath path | — |
| Wrong page reached | `isLoaded()` returns false → an assertion naming the expected page | Screenshot + URL |
| Assertion failure | AssertJ with `.as(...)` description | The message says **what was being checked**, not just `expected X but was Y` |

`FrameworkException` is unchecked and wraps checked exceptions with context. That keeps step
definitions free of try/catch noise and produces a message naming the *framework operation* that
failed, instead of a raw stack trace from three layers down.

---

## 14. Naming and coding conventions

| Artefact | Convention | Example |
|----------|-----------|---------|
| Feature file | `snake_case.feature`, named after the **capability** | `order_limits.feature` |
| Feature folder | Business **area**, not page | `features/checkout/` |
| Scenario | Business outcome, present tense | `A shopper completes an order end to end` |
| Tags | purpose · area · risk · traceability · state | `@smoke @checkout @critical @JIRA-1020 @wip` |
| Step class | `<Area>Steps` | `CheckoutSteps` |
| Page class | `<Screen>Page` | `CheckoutPage` |
| Component | `<Widget>Component` | `HeaderComponent` |
| Page method | Business action, returns the next page | `checkout() -> CheckoutPage` |
| Locator field | `<thing><Type>` | `submitButton`, `quantityInput` |
| Context key | `SCREAMING_SNAKE` enum constant | `ContextKey.LOGGED_IN_USER` |

### 14.1 Gherkin conventions

- One `Feature:` per file, with an `As a / I want / So that` description — it forces someone to
  state the **business value**.
- `Background:` only for context genuinely shared by **every** scenario in the file. Overusing it
  hides preconditions and makes scenarios unreadable in isolation.
- **Declarative, not imperative.** *"When the shopper adds a backpack to the cart"* — never
  *"When user clicks the button with id add-to-cart"*.
- No test-data ids, URLs, XPaths or technical vocabulary in Gherkin. Ever.
- **`@smoke` is a strict subset of `@regression`** — smoke scenarios carry both tags, so the
  regression suite includes them.

---

## 15. Code review checklist

Print this. It is also a compact answer to *"how do you keep quality up?"*

**Gherkin**

- [ ] Declarative; no technical vocabulary, locators or URLs
- [ ] Tagged for purpose, area, risk and Jira id
- [ ] `Scenario Outline` where rows must fail independently; data table where the rows are one action
- [ ] `Background` genuinely shared by every scenario in the file

**Step definitions**

- [ ] No `WebDriver`, `By`, `WebDriverWait` or `Thread.sleep`
- [ ] Under ~10 lines; one collaborator call
- [ ] `TestContext` by **constructor injection**, no static state
- [ ] Assertions carry `.as(...)` descriptions

**Pages**

- [ ] Locators private; `data-testid` preferred
- [ ] No assertions, no test data
- [ ] Navigating methods return the next page object
- [ ] `isLoaded()` implemented
- [ ] Repeated widgets extracted to components

**Framework**

- [ ] No new static mutable field
- [ ] New waits go through `WaitUtils`
- [ ] New config keys have a typed accessor and a documented default
- [ ] No secret in any committed file
- [ ] Anything the scenario created is undone in `@After`

---

## 16. Extension recipes

**Add a new page**
`pages/<Name>Page.java extends BasePage` → implement `isLoaded()` → private `@FindBy` locators →
business-action methods returning the next page → register a lazy accessor in `PageObjectManager`.

**Add a new component**
`pages/components/<Widget>Component.java` → constructor takes `WebDriver` and calls
`PageFactory.initElements` → expose it from whichever pages contain it.

**Add a browser**
Add to `BrowserType` → the `switch` in `DriverFactory` **fails to compile** until handled. That is
the enum earning its keep.

**Add an environment**
`resources/config/<env>.properties` + a Maven profile. No code change.

**Add mobile web**
Extend `DriverFactory` with an emulated-device `ChromeOptions` branch behind a `device` config key.
Native mobile would be a separate Appium driver behind the same `DriverManager` — which is
precisely why `DriverManager` returns the `WebDriver` **interface** rather than a concrete type.

**Grow to API testing** — *only when data setup starts dominating runtime.* Add an `api/` package
with clients, specs and models, and a lazy accessor on `TestContext`. Nothing existing changes.
The web-only design is a starting point, not a ceiling.

---

## 17. Known gotchas — the ones that cost a day

| Symptom | Root cause | Fix |
|---------|-----------|-----|
| `Step undefined` although the class exists | `glue` missing a package | List **both** `stepdefinitions` and `hooks` package roots |
| `WebDriver not initialised for thread` | Page objects built eagerly in the `TestContext` constructor | Keep `PageObjectManager` lazy |
| Threads configured but runtime unchanged | Runner missing the overridden `@DataProvider(parallel=true)` | Add the override |
| Parallelism partly ignored | `data-provider-thread-count` left at its default | Set it alongside `thread-count` |
| Memory climbs across a long CI run | `quit()` without `ThreadLocal.remove()` | `unload()` must do both |
| Duplicate step definition error | Cucumber matches step text **globally**, not per file | Rename; group by business area to make collisions visible |
| Allure report empty | AspectJ weaver `-javaagent` not applied by Surefire | Check the `argLine` and the `aspectjweaver` plugin dependency |
| Timeouts pass locally, fail on CI | An implicit wait set somewhere, compounding with the explicit ones | Never set an implicit wait |
| Cleanup silently never runs | `@After` order inverted — the driver was disposed before cleanup | `@After`: **higher order runs first** |
| Intermittent failures only under parallelism | Two threads sharing one test account | Lease an account per thread; prefer account-independent scenarios |

---

## 18. Commands

```bash
mvn clean test -Pqa                                     # full regression against QA
mvn clean test -Dcucumber.filter.tags="@smoke and @checkout and not @wip"
mvn clean test -Dbrowser=firefox -Dheadless=true
mvn clean test -Dexecution.mode=remote -Dgrid.url=http://selenoid:4444/wd/hub
mvn clean test -Dcucumber.features=src/test/resources/features/checkout
mvn clean test -Dtest=SmokeRunner       -Dsurefire.suiteXmlFiles=
mvn       test -Dtest=FailedTestRunner  -Dsurefire.suiteXmlFiles=    # rerun failures only
allure serve target/allure-results                      # view the report
```
