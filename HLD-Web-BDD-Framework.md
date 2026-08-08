# High Level Design — Simple Web BDD Automation Framework

**Project:** Web UI Test Automation Framework (Selenium + Cucumber + TestNG)
**Scope:** Browser / web UI **only** — no API layer, no database layer
**Prepared for:** Abnish Singh B — Photon technical assessment
**Version:** 1.0 · August 2026
**Companion document:** `LLD-Web-BDD-Framework.md`

---

## 1. Purpose and scope

### 1.1 What this framework is

A **single-purpose web UI automation framework**. It drives a browser through Selenium
WebDriver, expresses tests in business language with Cucumber/Gherkin, executes them in
parallel through TestNG, and produces reports a non-author can diagnose.

That is the whole system. There is no service client, no JDBC connection, no message queue.
Everything the framework does, it does through the browser.

### 1.2 Why "simple" is a design goal, not a compromise

A framework that only does one thing well is easier to onboard onto, faster to run, and has
fewer failure modes. The deliberate exclusions below are what keep it that way.

| In scope | Out of scope |
|----------|--------------|
| Web UI automation via Selenium WebDriver 4 | REST/SOAP API automation |
| BDD authoring in Gherkin, owned jointly with BAs | Database / JDBC verification |
| Page Object Model with reusable component objects | Performance and load testing |
| Cross-browser: Chrome, Firefox, Edge | Security scanning (DAST/SAST) |
| Local execution and Selenium Grid | Unit / component tests (developer-owned) |
| Scenario-level parallel execution | Visual regression (separate suite) |
| Tag-driven suites: smoke, regression, nightly | Mobile native (Appium) |
| Failure screenshots, Allure reporting, CI pipeline | |

### 1.3 The consequence of dropping API and DB

Worth stating plainly, because an interviewer will ask:

- **Test data must be created through the UI**, or must pre-exist in the environment. There is
  no 300 ms REST call to set up a precondition. This makes some scenarios slower and makes
  **environment data hygiene a first-class concern** rather than an afterthought.
- **Verification stops at the screen.** The framework asserts what the user can see. It cannot
  prove a record persisted correctly. That is a real limitation, and the honest answer is: those
  assertions belong in the developers' integration tests, or in a separate API suite if the
  organisation needs one.
- **In exchange**, the framework has one external dependency (a browser), one concurrency model,
  one failure mode to diagnose, and a new joiner can be productive in a day.

---

## 2. Requirements

### 2.1 Functional

| ID | Requirement |
|----|-------------|
| FR-1 | Execute Gherkin feature files written in business language, readable by a BA without translation |
| FR-2 | Drive a web application across Chrome, Firefox and Edge |
| FR-3 | Run locally (headed or headless) and against a remote Selenium Grid, with no code change |
| FR-4 | Filter execution by tag — purpose, business area, risk, Jira reference |
| FR-5 | Run against DEV / QA / UAT selected by a build flag |
| FR-6 | Capture a screenshot on every failed step and attach it to the report |
| FR-7 | Produce a step-level HTML report with history |
| FR-8 | Re-run only the scenarios that failed in the previous execution |
| FR-9 | Execute scenarios in parallel with configurable thread count |

### 2.2 Non-functional

| ID | Requirement | How the design meets it |
|----|-------------|--------------------------|
| NFR-1 | **Parallel-safe** — N browsers concurrently, zero interference | ThreadLocal WebDriver; per-scenario DI context; no static mutable state |
| NFR-2 | **Smoke suite under 10 minutes** | Tag slicing + parallel threads + headless on CI |
| NFR-3 | **Diagnosable** — failure understood from the report alone | Screenshot per failed step; auto-logged driver events; URL captured; correlation id in every log line |
| NFR-4 | **Maintainable** — a UI change touches one file | Strict layering; thin steps, fat pages; component objects |
| NFR-5 | **Low flakiness** — under 1% non-deterministic failures | Explicit waits only, never `Thread.sleep`; bounded stale-element retry; no implicit wait anywhere |
| NFR-6 | **Portable** — same artefact on a laptop and on CI | No driver binaries in the repo (Selenium Manager); container-safe browser options |
| NFR-7 | **Learnable** — a new joiner adds a test on day one | Five packages, one worked example in the README, one clear recipe |
| NFR-8 | **Secure** — no credential in the repository | Test-user credentials injected as environment variables by the CI credential store |

### 2.3 Assumptions and constraints

- The application under test exposes **stable test hooks** (`data-testid` or stable `id`). If it
  does not, the first engineering conversation is to get them added — a locator anchored to a CSS
  class is a maintenance bill with a delayed invoice.
- Test accounts exist in each environment and are **not shared between parallel threads** for
  scenarios that mutate account state.
- CI agents have a browser installed and outbound access to Maven Central.
- Java 17+, Maven 3.8+.

---

## 3. Architecture principles

Five principles. In an interview, lead with these — folder names are a *consequence* of
principles, not a substitute for them.

1. **Separation of concerns.** Gherkin describes behaviour, step definitions translate, page
   objects interact, utilities support. A file doing two of those is in the wrong place.

2. **Thin steps, fat pages.** No Selenium call ever appears in a step definition. A UI change
   should touch exactly one file.

3. **Parallel-safe by construction.** No static mutable state anywhere. The driver is
   ThreadLocal; scenario state is injected per scenario. Retrofitting parallelism means
   rewriting the framework, so it is designed in from line one.

4. **Diagnosable failures.** Every failure produces a screenshot, the page URL, and the log
   window for that thread — so nobody has to reproduce locally to understand what broke.

5. **Configuration outside code.** Environment, browser, timeouts and credentials are all
   external. The same artefact runs against DEV, QA and UAT with a single flag.

---

## 4. Layered architecture

```
   +===============================================================+
   |  LAYER 1 — FEATURE FILES  (Gherkin)                           |
   |  Business language. No code, no locators, no URLs.            |
   |  Owned jointly with BAs / SMEs.                               |
   +===============================================================+
                              |  Cucumber matches step text
                              v
   +===============================================================+
   |  LAYER 2 — STEP DEFINITIONS  (glue)                           |
   |  read parameters  ->  call ONE page object  ->  assert        |
   |  No WebDriver. No By. No waits. Under ~10 lines.              |
   +===============================================================+
                              |
                              v
   +===============================================================+
   |  LAYER 3 — PAGE OBJECTS  (+ component objects)                |
   |  The ONLY layer that knows a locator exists.                  |
   |  Business-action methods. Returns the next page. No asserts.  |
   +===============================================================+
                              |
                              v
   +===============================================================+
   |  LAYER 4 — CORE  (framework engine)                           |
   |  DriverFactory | DriverManager | ConfigManager | TestContext  |
   |  Listeners | FrameworkException                               |
   +===============================================================+
                              |
                              v
   +===============================================================+
   |  LAYER 5 — UTILITIES  (stateless helpers)                     |
   |  WaitUtils | ElementUtils | ScreenshotUtils | JsonReader      |
   +===============================================================+
                              |
                              v
   +===============================================================+
   |  RUNNERS + REPORTING + CI                                     |
   +===============================================================+

   THE DEPENDENCY RULE:  dependencies point DOWN only.
     - a page object never imports a step definition
     - a utility never imports a page object
     - nothing imports a feature file
   Enforceable mechanically with a single ArchUnit test in the build.
```

That rule is what stops the framework becoming a ball of mud after eighteen months. It is also
the shortest possible answer to *"how do you keep a test framework maintainable?"*

---

## 5. System context

```
   +---------------------+       writes / reviews Gherkin
   |  BA / SME /         |----------------------------------+
   |  Functional QA      |                                  |
   +---------------------+                                  v
                                          +--------------------------------+
   +---------------------+  mvn / IDE     |                                |
   |  SDET / Developer   |--------------->|   WEB BDD FRAMEWORK            |
   +---------------------+                |                                |
                                          |   Cucumber 7                   |
   +---------------------+  webhook/cron  |   + TestNG 7                   |
   |  Jenkins / GitLab   |--------------->|   + Selenium WebDriver 4       |
   +---------------------+                |   + Maven                      |
                                          +----------------+---------------+
                                                           |
                                       W3C WebDriver protocol (HTTP)
                                                           |
                          +--------------------------------+---------------------+
                          |                                                      |
                          v                                                      v
              +------------------------+                          +-------------------------+
              |  LOCAL BROWSER         |                          |  SELENIUM GRID /        |
              |  Chrome/Firefox/Edge   |                          |  SELENOID  (remote)     |
              +-----------+------------+                          +------------+------------+
                          |                                                    |
                          +--------------------+-------------------------------+
                                               v
                                  +--------------------------+
                                  |  APPLICATION UNDER TEST  |
                                  |  (web application)       |
                                  +--------------------------+
                                               |
                                               v
                             +--------------------------------------+
                             |  Allure report · screenshots · logs  |
                             |  published by CI, notified to Slack  |
                             +--------------------------------------+
```

**One external interface.** The framework talks to exactly one thing: a browser, over the W3C
WebDriver protocol. Local versus remote is a single configuration property, which is precisely
why `DriverFactory` exists as a separate class.

---

## 6. Component architecture

```
                       +--------------------------------------+
                       |             RUNNERS                  |
                       |  SmokeRunner | RegressionRunner      |
                       |  FailedTestRunner                    |
                       |  (@CucumberOptions + TestNG DP)      |
                       +------------------+-------------------+
                                          |
                       +------------------v-------------------+
                       |         CUCUMBER ENGINE              |
                       |  parse features -> apply tag filter  |
                       |  -> match glue -> fire hooks         |
                       +------------------+-------------------+
                                          |
                 +------------------------+------------------------+
                 |                        |                        |
       +---------v---------+   +----------v----------+   +---------v----------+
       |      HOOKS        |   |  STEP DEFINITIONS   |   |    TEST CONTEXT    |
       |  @Before          |   |   ui/  +  common/   |<->|  (PicoContainer,   |
       |  @AfterStep       |   |  read->call->assert |   |  ONE PER SCENARIO) |
       |  @After           |   +----------+----------+   +---------+----------+
       +---------+---------+              |                        |
                 |                        v                        |
                 |             +---------------------+             |
                 |             |    PAGE OBJECTS     |             |
                 |             |  BasePage           |             |
                 |             |  LoginPage          |             |
                 |             |  ProductsPage       |             |
                 |             |  CartPage           |             |
                 |             |  CheckoutPage       |             |
                 |             |  components/        |             |
                 |             +----------+----------+             |
                 |                        |                        |
   +-------------v------------------------v------------------------v-------------+
   |                                  CORE                                        |
   |  DriverFactory · DriverManager(ThreadLocal) · ConfigManager · FrameworkConfig |
   |  WebDriverEventListener · TestNGListener · RetryAnalyzer · FrameworkException |
   +------------------------------------------------------------------------------+
   |                                UTILITIES                                     |
   |  WaitUtils · ElementUtils · ScreenshotUtils · JsonReader · DataGenerator      |
   +------------------------------------------------------------------------------+
```

### 6.1 Component responsibilities

| Component | Responsibility | Never does |
|-----------|----------------|------------|
| **Features** | Describe behaviour in business language | Mention a locator, URL, id or technical term |
| **Step definitions** | Read parameters → call one page object → assert | Touch WebDriver, wait, or hold business logic |
| **Page objects** | Interact with one screen; **report** state | Assert; know test data; expose locators |
| **Components** | Model a repeated widget (header, grid, modal) | Know which page it sits on |
| **Core / driver** | Build and hold browser sessions | Be shared across threads |
| **Core / config** | Resolve configuration in a defined precedence | Store secrets |
| **Core / context** | Own per-scenario state and page-object cache | Be static |
| **Hooks** | Lifecycle: create driver, capture, dispose | Contain test logic |
| **Utilities** | Stateless helpers | Know about a user, an order, a product |
| **Runners** | Select scenarios and configure reporting | Contain any logic |

---

## 7. Technology stack

| Concern | Choice | Why |
|---------|--------|-----|
| Language | **Java 17** | Enterprise standard; strong typing catches framework errors at compile time |
| Build | **Maven** | Dependency management, profiles per environment, Surefire lifecycle |
| Browser automation | **Selenium WebDriver 4** | W3C protocol, true cross-browser, Grid support, the incumbent market skill |
| Driver binaries | **Selenium Manager** (built into Selenium ≥ 4.6) | No binaries in the repo, no WebDriverManager dependency, no version drift on agents |
| BDD | **Cucumber-JVM 7** | Gherkin, living documentation, shared vocabulary with BAs |
| DI | **PicoContainer** | Scenario-scoped state sharing — the key to parallel safety; two lines of configuration |
| Runner | **TestNG 7** | `@DataProvider(parallel=true)` gives scenario-level parallelism, plus listeners, suite XML and a retry analyser |
| Assertions | **AssertJ** | Chainable, and `.as("…")` makes the failure message say *what* was checked |
| Logging | **Log4j2** | MDC (`ThreadContext`) carries the correlation id that makes parallel logs readable |
| Reporting | **Allure** | Step-level detail, screenshot attachments, history and flakiness trend |
| CI | **Jenkins declarative** | Pipeline-as-code in the repo, reviewed like any other change |

**Ten runtime dependencies total.** Compare with the equivalent UI+API+DB framework's sixteen. Every dependency
removed is a version to not upgrade, a CVE to not triage, and a concept a new joiner does not have
to learn.

---

## 8. Flow diagrams

### 8.1 End-to-end execution flow

```
   ( START )
       |
       v
  +--------------------------------------------------------------+
  |  mvn clean test -Pqa -Dcucumber.filter.tags="@smoke"          |
  +----------------------------+---------------------------------+
                               v
  +--------------------------------------------------------------+
  |  Maven Surefire reads testng.xml                              |
  |  parallel="methods"   thread-count=4                          |
  +----------------------------+---------------------------------+
                               v
  +--------------------------------------------------------------+
  |  TestNG instantiates RegressionRunner                          |
  |  (extends AbstractTestNGCucumberTests)                        |
  +----------------------------+---------------------------------+
                               v
  +--------------------------------------------------------------+
  |  Cucumber engine                                              |
  |    - scans `glue` packages for step definitions and hooks     |
  |    - parses every .feature under features/                    |
  |    - applies the TAG FILTER                                   |
  |    - emits one TestNG "method" per surviving scenario         |
  +----------------------------+---------------------------------+
                               v
             +-----------------+-----------------+
             |                 |                 |
       THREAD 1           THREAD 2          THREAD 3   ... up to thread-count
             |                 |                 |
             v                 v                 v
    [ SCENARIO LIFECYCLE ]  [ ... ]          [ ... ]        (see 8.2)
             |                 |                 |
             +-----------------+-----------------+
                               v
  +--------------------------------------------------------------+
  |  Cucumber plugins write:                                      |
  |    target/cucumber-reports/report.html                        |
  |    target/cucumber-reports/cucumber.json                      |
  |    target/rerun.txt          (failed scenarios only)          |
  |    target/allure-results/    (raw result files)               |
  +----------------------------+---------------------------------+
                               v
  +--------------------------------------------------------------+
  |  Jenkins publishes the Allure report, archives screenshots    |
  |  and logs, notifies #qa-automation                            |
  +----------------------------+---------------------------------+
                               v
                           ( END )
```

### 8.2 Scenario lifecycle flow (one thread)

```
   ( scenario picked up by a thread )
       |
       v
  +-------------------------------------------------------------+
  | @Before(order = 0)   -- runs FIRST                           |
  |   * generate correlation id                                  |
  |   * push id + scenario name into Log4j2 MDC (ThreadContext)  |
  |   * force ConfigManager load  -> broken config fails HERE    |
  +----------------------------+--------------------------------+
                               v
  +-------------------------------------------------------------+
  | @Before(order = 1)                                           |
  |   driver = DriverFactory.create()                            |
  |   DriverManager.set(driver)     [ThreadLocal]                |
  +----------------------------+--------------------------------+
                               v
  +-------------------------------------------------------------+
  | PicoContainer builds ONE TestContext for this scenario and   |
  | injects the SAME instance into every step-definition class   |
  +----------------------------+--------------------------------+
                               v
       +--------------------- STEP LOOP -----------------------+
       |                                                       |
       |   Given / When / Then                                 |
       |        |                                              |
       |        v                                              |
       |   StepDefinition  ->  ctx.pages().somePage()          |
       |        |                                              |
       |        v                                              |
       |   PageObject  ->  ElementUtils  ->  WaitUtils         |
       |        |                                              |
       |        v                                              |
       |   WebDriver  ->  browser  ->  application             |
       |        |                                              |
       |        v                                              |
       |   @AfterStep                                          |
       |        |                                              |
       |   step failed? --YES--> screenshot -> attach to the   |
       |        |                              FAILING step    |
       |        NO                                             |
       |        |                                              |
       |   more steps? --YES--> loop                           |
       +--------|----------------------------------------------+
                NO
                v
  +-------------------------------------------------------------+
  | @After(order = 1)   -- runs FIRST among @After hooks         |
  |   UI test-data cleanup while the driver is STILL ALIVE       |
  |   (e.g. empty the cart, cancel the draft)                    |
  |   wrapped in try/catch: cleanup must never fail a green test |
  +----------------------------+--------------------------------+
                               v
  +-------------------------------------------------------------+
  | @After(order = 0)   -- runs LAST                             |
  |   if failed: save screenshot file + log the current URL      |
  |   DriverManager.unload()   -> driver.quit() + ThreadLocal    |
  |                               .remove()                      |
  |   ThreadContext.clearAll()                                   |
  +----------------------------+--------------------------------+
                               v
              ( TestContext becomes garbage — nothing to reset )
```

> **The ordering rule, stated once because it is a classic interview question:**
> `@Before` — **lower** order runs first. `@After` — **higher** order runs first.
> The two directions are opposite. That is what lets cleanup run while the driver is alive and
> the driver be disposed last. Get it backwards and every cleanup silently fails on a dead session.

### 8.3 Driver creation decision flow

```
                    DriverFactory.create()
                             |
                             v
                  read FrameworkConfig
             (browser, headless, execution.mode)
                             |
                             v
                 BrowserType.from("chrome")
                             |
              +--------------+--------------+
              | invalid name?               |
              +--YES--> throw FrameworkException listing valid values
              |         (fails at STARTUP, not 40 steps later)
              NO
              |
              v
     build ChromeOptions / FirefoxOptions / EdgeOptions
       * headless flag         -> --headless=new
       * container-safe args   -> --no-sandbox, --disable-dev-shm-usage
       * clean profile         -> --incognito
              |
              v
      execution.mode == "remote" ?
              |
       +------+------+
       |             |
      YES            NO
       |             |
       v             v
 RemoteWebDriver   ChromeDriver / FirefoxDriver / EdgeDriver
 (grid.url)        (binary resolved by Selenium Manager)
       |             |
       +------+------+
              |
              v
   set pageLoadTimeout + scriptTimeout
   (implicit wait is DELIBERATELY NEVER SET)
              |
              v
   wrap in EventFiringDecorator(WebDriverEventListener)
   -> every click / type / navigate is logged automatically
              |
              v
        return WebDriver
```

### 8.4 Configuration resolution flow

```
   cfg.baseUrl()  ->  ConfigManager.get("base.url")
                                |
                                v
                +---------------------------------+
                | 1. System property?             |
                |    -Dbase.url=...               |
                +----------+----------------------+
                  found?   |   not found
                    |      v
                    |  +---------------------------------+
                    |  | 2. Environment variable?        |
                    |  |    BASE_URL=...                 |
                    |  +----------+----------------------+
                    |    found?   |   not found
                    |      |      v
                    |      |  +---------------------------------+
                    |      |  | 3. <env>.properties             |
                    |      |  |    qa.properties / uat...       |
                    |      |  +----------+----------------------+
                    |      |    found?   |   not found
                    |      |      |      v
                    |      |      |  +---------------------------------+
                    |      |      |  | 4. config.properties (defaults) |
                    |      |      |  +----------+----------------------+
                    |      |      |    found?   |   not found
                    |      |      |      |      v
                    |      |      |      |   throw FrameworkException
                    |      |      |      |   naming the key and all four
                    |      |      |      |   places that were checked
                    v      v      v      v
                +---------------------------------+
                |          return value           |
                +---------------------------------+

   WHY THIS ORDER: CI can override anything with -D without editing a committed
   file, and a credential can arrive as an environment variable so it never
   exists on disk.
```

### 8.5 Element interaction flow (the anti-flakiness path)

```
   step: ctx.pages().loginPage().loginAs("user","pass")
                        |
                        v
             ElementUtils.type(field, "user")
                        |
                        v
              +---------------------------+
              | attempt = 0               |
              +------------+--------------+
                           v
              WaitUtils.visible(element)
              (explicit WebDriverWait, timeout from config)
                           |
              +------------+-------------+
              |                          |
        became visible            TimeoutException
              |                          |
              v                          v
        clear() + sendKeys()      fail the step, @AfterStep
              |                   captures the screenshot
              v
        StaleElementReferenceException?
              |
        +-----+-----+
        |           |
       YES          NO ---> DONE
        |
        v
   attempt < STALE_ELEMENT_RETRIES ?
        |
   +----+----+
   |         |
  YES        NO ---> rethrow (a PERSISTENT stale element is a real defect,
   |                          not something to spin on until timeout)
   v
  loop

   NOTE: there is no Thread.sleep anywhere in this path, and no implicit wait
   is ever set — mixing implicit and explicit waits produces unpredictable
   compound timeouts, a documented Selenium trap.
```

### 8.6 "Add a new test" workflow

```
   ( new story arrives )
            |
            v
   THREE AMIGOS: BA + developer + SDET agree the scenarios
   -> write the Gherkin FIRST, in business language
            |
            v
   features/<area>/<capability>.feature
   tag it: @smoke|@regression  @<area>  @critical  @JIRA-1234
            |
            v
   run it  ->  Cucumber prints "undefined step" snippets
            |
            v
   does a page object for this screen exist?
            |
     +------+------+
     |             |
    NO            YES
     |             |
     v             |
  create <Name>Page extends BasePage
  implement isLoaded()
  register in PageObjectManager
     |             |
     +------+------+
            v
   add the business-action method to the page object
   (private locators, returns the NEXT page object, NO assertions)
            |
            v
   add the step definition in stepdefinitions/ui/
   (read params -> call the page -> assert; under ~10 lines)
            |
            v
   run the tag  ->  green?
            |
     +------+------+
     |             |
    NO            YES
     |             |
     v             v
  fix          verify the Allure report shows the step
                and, on a deliberate break, the screenshot
                     |
                     v
                 raise the PR -> code review checklist
                     |
                     v
                  ( DONE )
```

### 8.7 CI pipeline flow

```
    commit / PR                merge to main               nightly (cron)
         |                          |                            |
         v                          v                            v
    +---------+              +--------------+            +-----------------+
    |  BUILD  |              |    BUILD     |            |      BUILD      |
    +----+----+              +------+-------+            +--------+--------+
         |                          |                             |
         v                          v                             v
    +---------+              +--------------+            +-----------------+
    | @smoke  |  < 10 min    | @regression  |  parallel  | full suite      |
    | 4 thr   |  headless    | 8 threads    |  headless  | cross-browser   |
    +----+----+              +------+-------+            +--------+--------+
         |                          |                             |
         |                          v                             |
         |                  +---------------+                     |
         |                  |  rerun.txt    |  failures only      |
         |                  |  (serial)     |                     |
         |                  +-------+-------+                     |
         |                          |                             |
         +--------------------------+-----------------------------+
                                    v
                    +----------------------------------+
                    |  publish Allure report           |
                    |  archive screenshots + logs      |
                    |  notify #qa-automation           |
                    +----------------------------------+

    GATES:  smoke BLOCKS the merge
            regression BLOCKS the release
            nightly cross-browser RAISES TICKETS, does not block
```

---

## 9. Concurrency and isolation model

### 9.1 What is isolated, and how

| State | Scope | Mechanism | What breaks without it |
|-------|-------|-----------|------------------------|
| WebDriver session | **Thread** | `ThreadLocal<WebDriver>` + `remove()` on teardown | Shared browser → every thread fights over one window; missing `remove()` → a driver reference leaked per scenario on a pooled CI thread, then OOM |
| Page objects | **Scenario** | `PageObjectManager`, built lazily | Eager construction → NPE, because the driver does not exist when the DI container builds the context |
| Scenario data | **Scenario** | `ScenarioContext` (EnumMap) inside `TestContext` | A static map → data bleeds between scenarios and parallel results become nonsense |
| Configuration | **JVM** | Singleton, immutable after load | Mutable config → a `-Dbrowser` change taking effect mid-run |
| Browser profile | **Scenario** | `--incognito` / fresh profile per driver | Cookie and session bleed between scenarios on the same agent |
| Generated test data | **Thread** | thread id + timestamp + counter seed | Two threads generate the same "unique" value in one millisecond → intermittent duplicate failures that look like a product bug for a week |

### 9.2 Choosing a thread count

Not a guess. Threads are bounded by whichever binds first:

- CI agent capacity — roughly **one headless Chrome per 2 vCPU and 1 GB RAM**
- Grid node capacity, if running remote
- The application environment's own concurrency limit
- The number of **independent test accounts** available — this is usually the real ceiling in a
  UI-only framework, because without an API you cannot mint accounts on demand

Start at 4. Raise it while total wall time falls **and** flake rate stays flat. The moment flake
rate rises with thread count, you have a shared-state bug — not a capacity problem — and adding
retries at that point hides it.

---

## 10. Test data strategy without an API

This is the section that changes most when the API layer is removed, so it is worth being
explicit about the ranking.

| Rank | Approach | When to use it |
|------|----------|----------------|
| 1 | **Read-only scenarios against stable reference data** | Search, navigation, sorting, display — the majority of a UI suite. No data setup at all, so nothing to clean up |
| 2 | **Self-contained scenarios**: create through the UI, verify, then remove through the UI in `@After` | Anything that mutates state. Slower than an API call, but it leaves the environment as it found it |
| 3 | **A pool of dedicated test accounts**, one leased per thread | When account state cannot be reset. The pool size becomes your parallelism ceiling |
| 4 | **Generated synthetic data** (`DataGenerator`), seeded with the thread id | Emails, references, names — anything that must be unique per run |
| 5 | **Reference data in JSON** under `testdata/` | Currencies, product codes, holiday calendars — data that genuinely pre-exists and changes rarely. JSON because, unlike Excel, it **diffs and merges** and a change is reviewable in a pull request |

**Anti-pattern, named so it can be argued against:** a shared spreadsheet of test accounts. It
guarantees collisions in parallel runs and stale-data failures, and it is the first thing to
remove from an inherited framework.

**Synthetic data only.** A copy of production data in a test environment is a data-protection
breach regardless of convenience.

---

## 11. Reporting and observability

| Artefact | Produced by | Answers |
|----------|-------------|---------|
| Allure report | `AllureCucumber7Jvm` + AspectJ weaver | Which step failed, what the screen looked like, is this scenario historically flaky |
| Failure screenshot | `@AfterStep`, attached to the scenario | What the user would have seen at the moment of failure |
| Driver event log | `WebDriverEventListener` (Decorator) | The exact click/type/navigate sequence, with no logging code in any test |
| Rolling log file | Log4j2 + MDC correlation id | A readable per-thread narrative even in a 8-thread run |
| `cucumber.json` | Cucumber plugin | Machine-readable feed for dashboards and trends |
| `rerun.txt` | Cucumber `rerun:` plugin | Exactly which scenarios to re-execute |
| Surefire XML | TestNG | Jenkins trend graph |

**Design intent:** a failure should be diagnosable from the report by someone who did not write
the test. If a reviewer has to check out the branch and reproduce locally, the reporting design
has failed — regardless of how green the dashboard normally is.

---

## 12. Risks and mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Flaky UI tests erode trust | The team stops reading the report — the worst possible outcome | Explicit waits only; no `Thread.sleep`; bounded stale retry; flake rate tracked as a metric, not an impression |
| **No API means slow, fragile data setup** | Long scenarios; setup failures that are not product bugs | Prefer read-only scenarios; UI cleanup in `@After`; a leased account pool; escalate for an API-based seeding endpoint if setup dominates runtime |
| **No DB means UI-only verification** | A scenario can pass on a transaction that never persisted | Stated openly as a scope boundary. Persistence assertions belong in the developers' integration tests |
| Locator churn from front-end refactors | Constant maintenance | Lobby for `data-testid`; locators private and centralised in page objects; component objects for repeated widgets |
| Shadow DOM / heavy web components | Selenium struggles where Playwright does not | Acknowledged limitation — put Playwright alongside for those areas rather than fighting Selenium |
| BDD written after the code by the SDET alone | Full indirection cost of Gherkin, none of the shared-understanding benefit | Three-amigos before implementation. **This is the most common real-world failure of BDD** — worth raising unprompted |
| Blanket retries hide product defects | Genuine intermittent bugs shipped | `retry.count` defaults to 0; retries counted and reported separately, never folded into the pass count |
| Test-account contention under parallelism | Intermittent failures that look random | Account pool leased per thread; scenarios designed to be account-independent where possible |

### 12.1 The central trade-off, stated plainly

**Thin steps, fat pages** costs more boilerplate up front and roughly a day of onboarding for a
new joiner. What it buys is that a UI change touches one file. At any meaningful suite size that
is the difference between the framework being an asset and being a tax.

---

## 13. Roadmap

| Priority | Increment | Value |
|----------|-----------|-------|
| 1 | **ArchUnit test** enforcing the dependency rule | Mechanically prevents the ball of mud; runs in seconds |
| 2 | **Test-account pool** with lease/release per thread | Removes the most common cause of parallel flakiness in a UI-only suite |
| 3 | **Flakiness telemetry** — a Cucumber `EventListener` pushing per-scenario duration and outcome to a metrics store | A real flake-rate trend instead of an impression |
| 4 | **Dockerised Grid** (Selenoid / Selenium Grid 4 in compose) | Cross-browser on demand; removes "works on my agent" |
| 5 | **Add an API layer** — *only if* data setup starts dominating runtime | The honest trigger for growing beyond web-only, rather than doing it speculatively |
| 6 | **Visual regression** as a separate suite | Catches layout defects functional tests structurally cannot |

---

## 14. The 60-second verbal walkthrough

> "It's a Maven project — Java 17, Selenium 4, Cucumber 7 and TestNG. Web only: no API client,
> no database layer, one external dependency, which is the browser.
>
> **Five layers.** Feature files in business language. Step definitions that are pure glue —
> read the Gherkin, call one page object, assert; no Selenium in them at all. Page objects, which
> are the only layer that knows a locator exists, with component objects for repeated widgets.
> Core, which is the engine — a driver factory that builds local or remote drivers from config, a
> ThreadLocal driver manager, a config manager with a defined override precedence, and a
> per-scenario context injected by PicoContainer. And stateless utilities underneath.
>
> **Parallelism** comes from three things together: the ThreadLocal driver, the per-scenario DI
> context, and the overridden `@DataProvider(parallel = true)` in the runner. Miss any one of them
> and the thread count in `testng.xml` silently does nothing.
>
> **The deliberate trade-off** is that verification stops at the screen — I can't prove a record
> persisted. I'd put that assertion in the developers' integration tests rather than grow this
> framework a database layer it doesn't need. And where the app uses heavy shadow-DOM components,
> I'd put Playwright alongside rather than fight Selenium."

Practise this with a pen, drawing the five layers as you go. Interviewers consistently rate a
candidate who can **draw** their architecture higher than one who can only describe it.
