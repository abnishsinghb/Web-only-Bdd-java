# Web BDD Automation Framework — Selenium + Cucumber + TestNG

A **web UI only** BDD framework. No API layer, no database layer — one external dependency,
which is the browser.

Sample target so it runs out of the box: **https://www.saucedemo.com**

| | |
|---|---|
| Language / build | Java 17 · Maven |
| Browser | Selenium WebDriver 4 (Chrome / Firefox / Edge, local or Grid) |
| BDD | Cucumber-JVM 7 (Gherkin) |
| Runner | TestNG 7 — scenario-level parallelism |
| DI | PicoContainer — one `TestContext` per scenario |
| Assertions | AssertJ |
| Reporting | Allure + Cucumber HTML/JSON |
| Runtime dependencies | **10** |

---

## 1. Prerequisites

- JDK 17 or later (`java -version`)
- Maven 3.8+ (`mvn -version`)
- Chrome, Firefox or Edge installed. **No driver binaries needed** — Selenium Manager
  resolves them automatically.
- Allure CLI (optional, for the HTML report): `brew install allure` / `scoop install allure`

> Run `mvn clean test-compile` once before a live demo so dependencies are already downloaded.

## 2. Run it

```bash
# full regression against QA, default browser
mvn clean test -Pqa

# a tag slice
mvn clean test -Dcucumber.filter.tags="@smoke and @checkout"

# different browser, headless
mvn clean test -Dbrowser=firefox -Dheadless=true

# a specific runner (bypasses testng.xml)
mvn clean test -Dtest=SmokeRunner -Dsurefire.suiteXmlFiles=

# one feature folder
mvn clean test -Dcucumber.features=src/test/resources/features/checkout

# against a Selenium Grid / Selenoid
mvn clean test -Dexecution.mode=remote -Dgrid.url=http://selenoid:4444/wd/hub

# re-run only what failed last time
mvn test -Dtest=FailedTestRunner -Dsurefire.suiteXmlFiles=

# view the report
allure serve target/allure-results
```

Tag convention: **`@smoke` is a strict subset of `@regression`** — smoke scenarios carry both
tags, so `mvn clean test` (the regression suite) includes them.

Thread count lives in `testng.xml` (`thread-count="4"` **and** `data-provider-thread-count="4"`)
so concurrency changes never require a recompile.

## 3. Importing into IntelliJ / Eclipse

**IntelliJ:** File → Open → select `pom.xml` → *Open as Project*. Install the **Cucumber for
Java** and **Gherkin** plugins so feature files link to step definitions. To run a single
scenario: open the `.feature`, right-click the scenario → Run, and set the run configuration's
*Glue* to `com.photon.webautomation`.

**Eclipse:** File → Import → Maven → Existing Maven Projects. Install *Cucumber Eclipse Plugin*
from the Marketplace.

## 4. Layout

```
src/test/java/com/photon/webautomation/
├── core/            framework engine — rarely changes
│   ├── driver/      DriverFactory (Factory), DriverManager (ThreadLocal), BrowserType
│   ├── config/      ConfigManager (Singleton), FrameworkConfig (typed view)
│   ├── context/     TestContext (DI root), ScenarioContext, PageObjectManager
│   ├── listeners/   WebDriverEventListener (Decorator), RetryAnalyzer, TestNGListener
│   └── exceptions/  FrameworkException
├── pages/           the ONLY layer that knows a locator exists
│   └── components/  reusable widgets (header, grid, modal)
├── stepdefinitions/ glue only — ui/ and common/
├── hooks/           lifecycle: driver setup, screenshots, UI cleanup, teardown
├── runners/         Smoke / Regression / FailedTest
├── utils/           WaitUtils, ElementUtils, ScreenshotUtils, JsonReader, DataGenerator
├── constants/       FrameworkConstants, ContextKey (enum)
└── enums/           Environment

src/test/resources/
├── features/        Gherkin, foldered by BUSINESS AREA (not by page)
├── config/          config.properties + dev/qa/uat overrides
├── testdata/        users.json (reference data only)
├── log4j2.xml
└── allure.properties
```

## 5. Adding a test — the 5-minute version

1. **Write the Gherkin first**, in `features/<area>/<capability>.feature`. Declarative language
   only: *"the shopper adds a backpack to the cart"*, never *"click the element with id
   add-to-cart"*. Tag it: purpose (`@smoke`/`@regression`), area (`@cart`), risk (`@critical`),
   traceability (`@JIRA-1234`).
2. **Run it.** Cucumber prints the undefined step snippets.
3. **Add the page object method** in `pages/`, named as a business action, returning the next
   page object. Locators stay `private`. No assertions.
4. **Add the step definition** in `stepdefinitions/ui/`. Read params → call the page → assert.
   Under ten lines. No `WebDriver`, no `By`, no `Thread.sleep`.
5. **Run the tag**, then deliberately break the app and confirm the test *fails* with a
   screenshot in the Allure report. A test that has never failed has not been verified.

## 6. Configuration precedence

```
-D system property  →  environment variable  →  <env>.properties  →  config.properties
```

So `mvn test -Pqa -Dbrowser=firefox` overrides the file without editing it, and
`TEST_USER_PASSWORD` arrives from the CI credential store. **No secret is ever committed** —
the demo-site password is in `qa.properties` only because it is public.

## 7. Rules the code review enforces

| Rule | Why |
|------|-----|
| No Selenium call in a step definition | A UI change should touch one file, not thirty |
| No `static WebDriver` | Kills parallel execution permanently |
| No `Thread.sleep` | Turns a timing problem into a slowness *and* flakiness problem |
| No implicit wait, anywhere | Mixing implicit and explicit waits gives unpredictable compound timeouts |
| No assertion inside a page object | The page reports state; the step decides correctness |
| No test data inside a page object | Pages receive data, they never know it |
| Locators are `private`, prefer `data-testid` | CSS-class locators break on a designer's refactor |
| Page methods return the next page object | Illegal user journeys fail at compile time |
| Every wait goes through `WaitUtils` | Configurable timeouts, uniform logging, no sleeps |
| Enum context keys, not strings | A typo becomes a compile error, not a 40-minute failure |
| Anything a scenario creates is undone in `@After` | Keeps a shared environment usable after six months |

## 8. What this framework deliberately does NOT do

| Not included | Where it belongs instead |
|--------------|--------------------------|
| REST / API automation | A separate suite, or add an `api/` package **only when** UI data setup starts dominating runtime |
| Database verification | The developers' integration tests — this framework asserts what the user can see |
| Performance / load | JMeter or Gatling |
| Unit / component tests | Developer-owned, JUnit + Mockito |
| Visual regression | A separate suite (Applitools / Percy) — mixing pixel checks into functional tests makes both unreliable |

The consequence worth knowing: **test data must be created through the UI or pre-exist**, and
**verification stops at the screen**. Prefer read-only scenarios; make mutating scenarios
self-cleaning.

## 9. Troubleshooting

| Symptom | Cause |
|---------|-------|
| `Step undefined` | `glue` in the runner missing a package — it must list **both** `stepdefinitions` and `hooks` |
| `WebDriver not initialised for thread` | Page objects built eagerly in the `TestContext` constructor — keep `PageObjectManager` lazy |
| Duplicate step definition error | Cucumber matches step text **globally**, not per file — rename one |
| Parallelism has no effect | The runner is missing the overridden `@DataProvider(parallel = true)` |
| Parallelism partly ignored | `data-provider-thread-count` left at its default in `testng.xml` |
| Allure report empty | The AspectJ weaver `-javaagent` argLine is not being applied by Surefire |
| Intermittent failures only under parallelism | Two threads sharing one test account |
