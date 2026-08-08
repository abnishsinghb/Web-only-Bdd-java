package com.photon.webautomation.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

/** Under ten minutes. Gates every commit. If it takes longer, it is not a smoke suite. */
@CucumberOptions(
        features = "src/test/resources/features",
        glue = {"com.photon.webautomation.stepdefinitions", "com.photon.webautomation.hooks"},
        tags = "@smoke and not @wip",
        plugin = {
                "pretty",
                "html:target/cucumber-reports/smoke.html",
                "json:target/cucumber-reports/smoke.json",
                "rerun:target/rerun.txt",
                "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"
        },
        monochrome = true
)
public class SmokeRunner extends AbstractTestNGCucumberTests {

    @Override
    @DataProvider(parallel = true)
    public Object[][] scenarios() {
        return super.scenarios();
    }
}
