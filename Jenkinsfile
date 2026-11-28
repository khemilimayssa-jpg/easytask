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
                withSonarQubeEnv('SonarQube') {
                    sh '''mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                          -Dsonar.projectKey=easytask -Dsonar.projectName=EasyTask'''
                }
            }
        }
        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }
        stage('Docker Build') {
            steps { sh 'docker build -t ${IMAGE_NAME}:${IMAGE_TAG} -t ${IMAGE_NAME}:latest .' }
        }
    }
}
