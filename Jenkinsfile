pipeline {
    agent any
    stages {
        stage('Build and test') {
            steps {
                sh 'mvn -q verify'
            }
        }
        stage('Package') {
            steps {
                archiveArtifacts artifacts: 'billing-web/target/*.jar'
            }
        }
    }
}
