pipeline {
    agent any
    options { timestamps(); disableConcurrentBuilds() }
    triggers { pollSCM('H/5 * * * *') }

    environment {
        DOCKERHUB_USER = 'mayssakhmili'
        IMAGE_NAME     = "${DOCKERHUB_USER}/easytask"
        IMAGE_TAG      = "${BUILD_NUMBER}"
        JAVA_HOME      = '/usr/lib/jvm/java-17-openjdk-amd64'
        PATH           = "${JAVA_HOME}/bin:${PATH}"
    }

    stages {
        stage('Checkout') { steps { checkout scm } }
        stage('Build')    { steps { sh 'mvn -B clean package -DskipTests' } }
        stage('Tests') {
            steps { sh 'mvn -B test' }
            post { always { junit 'target/surefire-reports/*.xml' } }
        }
                stage('SonarQube') {
            steps {
                withSonarQubeEnv(installationName: 'SonarQube', credentialsId: 'sonar-token') {
                    sh '''mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                          -Dsonar.projectKey=easytask -Dsonar.projectName=EasyTask \
                          -Dsonar.host.url=http://localhost:9000'''
                }
            }
        }
                stage('Quality Gate') {
            steps {
                withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_TOKEN')]) {
                    sh '''
                        TASK_URL=$(grep ceTaskUrl target/sonar/report-task.txt | cut -d= -f2-)
                        for i in $(seq 1 30); do
                            TASK=$(curl -s -u "$SONAR_TOKEN:" "$TASK_URL")
                            STATUS=$(echo "$TASK" | grep -o '"status":"[A-Z_]*"' | head -1 | cut -d'"' -f4)
                            echo "Tache SonarQube : $STATUS"
                            [ "$STATUS" = "SUCCESS" ] && break
                            sleep 5
                        done
                        ANALYSIS_ID=$(echo "$TASK" | grep -o '"analysisId":"[^"]*"' | cut -d'"' -f4)
                        PS=$(curl -s -u "$SONAR_TOKEN:" "http://localhost:9000/api/qualitygates/project_status?analysisId=$ANALYSIS_ID")
                        RESULT=$(echo "$PS" | grep -o '"status":"[A-Z]*"' | head -1 | cut -d'"' -f4)
                        echo "Quality Gate : $RESULT"
                        [ "$RESULT" = "OK" ]
                    '''
                }
            }
        }
        stage('OWASP Dependency-Check') {
            steps {
                withCredentials([string(credentialsId: 'nvd-api-key', variable: 'NVD_KEY')]) {
                    dependencyCheck additionalArguments: "--scan ./ --format HTML --format XML --prettyPrint --nvdApiKey ${NVD_KEY}",
                                    odcInstallation: 'DP-Check'
                }
                dependencyCheckPublisher pattern: '**/dependency-check-report.xml',
                                         failedTotalCritical: 1,
                                         unstableTotalHigh: 1
            }
        }
        stage('Docker Build') {
            steps { sh 'docker build -t ${IMAGE_NAME}:${IMAGE_TAG} -t ${IMAGE_NAME}:latest .' }
        }
    }
}
