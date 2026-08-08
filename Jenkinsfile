// Pipeline as code. Kept in the repo so the pipeline is reviewed like any other
// change, and so a branch can change its own build without a Jenkins admin.
//
// The shape that matters: a FAST GATE first (smoke, minutes), a FULL GATE second
// (regression, parallel), and the report published either way. A pipeline that
// only runs the full suite trains people to ignore it.

pipeline {
    agent { label 'linux && chrome' }

    parameters {
        choice(name: 'ENVIRONMENT', choices: ['qa', 'uat', 'dev'], description: 'Target environment')
        choice(name: 'BROWSER',     choices: ['chrome', 'firefox', 'edge'], description: 'Browser')
        string(name: 'TAGS',        defaultValue: '@regression and not @wip', description: 'Cucumber tag filter')
        booleanParam(name: 'HEADLESS', defaultValue: true, description: 'Run headless')
        string(name: 'THREADS',     defaultValue: '4', description: 'Parallel threads')
    }

    options {
        timeout(time: 90, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '30'))
        timestamps()
        ansiColor('xterm')
    }

    environment {
        // Secrets come from the Jenkins credential store, never from the repo.
        TEST_USER_PASSWORD = credentials('automation-test-user')
        MAVEN_OPTS  = '-Xmx2g'
    }

    stages {

        stage('Checkout') {
            steps { checkout scm }
        }

        stage('Build') {
            steps { sh 'mvn -B clean test-compile' }
        }

        stage('Smoke') {
            steps {
                sh """
                    mvn -B test -P${params.ENVIRONMENT} \
                        -Dtest=SmokeRunner \
                        -Dsurefire.suiteXmlFiles= \
                        -Dbrowser=${params.BROWSER} \
                        -Dheadless=${params.HEADLESS} \
                        -Dcucumber.filter.tags="@smoke and not @wip"
                """
            }
        }

        stage('Regression') {
            when { anyOf { branch 'main'; expression { params.TAGS.contains('@regression') } } }
            steps {
                sh """
                    mvn -B test -P${params.ENVIRONMENT} \
                        -Dbrowser=${params.BROWSER} \
                        -Dheadless=${params.HEADLESS} \
                        -Dthreads=${params.THREADS} \
                        -Dcucumber.filter.tags="${params.TAGS}"
                """
            }
        }

        // Re-runs ONLY the scenarios in target/rerun.txt. Note the retries are
        // reported separately, never silently folded into the pass count -
        // a blanket retry hides genuine intermittent product defects.
        stage('Rerun failures') {
            when { expression { fileExists('target/rerun.txt') && readFile('target/rerun.txt').trim() } }
            steps {
                sh "mvn -B test -P${params.ENVIRONMENT} -Dtest=FailedTestRunner -Dsurefire.suiteXmlFiles="
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'target/screenshots/**, target/logs/**, target/cucumber-reports/**',
                             allowEmptyArchive: true
            allure includeProperties: false,
                   jdk: '',
                   results: [[path: 'target/allure-results']]
            junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
        }
        failure {
            slackSend channel: '#qa-automation',
                      color: 'danger',
                      message: "FAILED ${env.JOB_NAME} #${env.BUILD_NUMBER} (${params.ENVIRONMENT}) - ${env.BUILD_URL}allure/"
        }
        success {
            slackSend channel: '#qa-automation',
                      color: 'good',
                      message: "PASSED ${env.JOB_NAME} #${env.BUILD_NUMBER} (${params.ENVIRONMENT}) - ${env.BUILD_URL}allure/"
        }
    }
}
