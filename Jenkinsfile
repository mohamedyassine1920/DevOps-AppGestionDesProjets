pipeline {
    agent any

    environment {
        DOCKER_USER = 'medyassinechk'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Compile') {
            steps {
                dir('backend') {
                    sh 'mvn compile'
                }
            }
        }

        stage('Docker Build') {
            steps {
                sh 'docker compose build'
            }
        }

        stage('Docker Push') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-creds',
                                                  usernameVariable: 'DH_USER',
                                                  passwordVariable: 'DH_PASS')]) {
                    sh '''
                        echo "$DH_PASS" | docker login -u "$DH_USER" --password-stdin
                        docker compose push
                        docker logout
                    '''
                }
            }
        }

        stage('Deploy') {
            steps {
                sh 'docker compose down'
                sh 'docker compose up -d'
            }
        }

        stage('Verify') {
            steps {
                sh '''
                    for i in $(seq 1 24); do
                        if curl -sf http://localhost:8080/entreprise/all; then
                            echo ""
                            echo "Backend OK"
                            exit 0
                        fi
                        echo "En attente du backend... ($i)"
                        sleep 5
                    done
                    echo "Le backend ne répond pas"
                    docker compose logs backend --tail 30
                    exit 1
                '''
            }
        }
    }

    post {
        success { echo 'Pipeline terminé : SUCCESS' }
        failure { echo 'Échec du pipeline' }
    }
}
