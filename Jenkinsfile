pipeline {
    agent any

    tools { jdk 'jdk17' }

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    environment {
        IMAGE  = 'elmasghatimohamed/affiliatelink'
        DOMAIN = 'affiliatelink.duckdns.org'
    }

    stages {
        stage('Version') {
            steps {
                script {
                    def sha = sh(script: 'git rev-parse --short=7 HEAD', returnStdout: true).trim()
                    env.TAG = "${env.BUILD_NUMBER}-${sha}"
                }
            }
        }

        stage('Build et tests') {
            steps {
                sh 'sh ./mvnw -B clean verify'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
                    recordCoverage tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']]
                }
            }
        }

        stage('Image Docker') {
            steps {
                sh 'docker build -t $IMAGE:$TAG .'
                withCredentials([usernamePassword(credentialsId: 'dockerhub',
                        usernameVariable: 'DOCKERHUB_USER', passwordVariable: 'DOCKERHUB_TOKEN')]) {
                    sh '''
                        echo "$DOCKERHUB_TOKEN" | docker login -u "$DOCKERHUB_USER" --password-stdin
                        docker push $IMAGE:$TAG
                    '''
                }
            }
        }

        stage('Publication latest') {
            when { branch 'main' }
            steps {
                sh 'docker tag $IMAGE:$TAG $IMAGE:latest && docker push $IMAGE:latest'
            }
        }

        stage('Déploiement') {
            when { branch 'main' }
            steps {
                sh 'sudo -n -u deploy /home/mohamed/AfffiliateLink/deploy.sh "$TAG"'
            }
        }

        stage('Test de fumée') {
            when { branch 'main' }
            steps {
                sh 'curl -fsS --retry 5 --retry-delay 5 "https://$DOMAIN/actuator/health" | grep -q \'"UP"\''
            }
        }
    }

    post {
        always {
            sh 'docker logout || true'
        }
    }
}
