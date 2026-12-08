pipeline {
    agent any

    environment {
        DOCKER_USER = 'medyassinechk'
        IMAGE_NAME = 'medyassinechk/backend-app:latest'
        SONAR_SERVER = 'SonarQube-Server'
        DB_NAME = 'test_db'
        DB_USER = 'root'
        DB_PASSWORD = 'root'
        CD_NETWORK = 'cd-network'
        MYSQL_VOLUME = 'cd-mysql-data'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build Maven') {
            steps {
                dir('backend') {
                    sh 'mvn clean test'
                }
            }
        }

        stage('SonarQube') {
            steps {
                dir('backend') {
                    withSonarQubeEnv("${SONAR_SERVER}") {
                        sh 'mvn org.sonarsource.scanner.maven:sonar-maven-plugin:sonar'
                    }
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

        stage('Package Maven') {
            steps {
                dir('backend') {
                    sh 'mvn package -DskipTests'
                }
            }
        }

        stage('Docker Build') {
            steps {
                sh 'docker build -t $IMAGE_NAME ./backend'
            }
        }

        stage('Docker Push') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-creds',
                    usernameVariable: 'DH_USER',
                    passwordVariable: 'DH_PASS'
                )]) {
                    sh '''
                        echo "$DH_PASS" | docker login -u "$DH_USER" --password-stdin
                        docker push "$IMAGE_NAME"
                        docker logout
                    '''
                }
            }
        }

        stage('Deploy MySQL') {
            steps {
                sh '''
                    docker network create "$CD_NETWORK" 2>/dev/null || true

                    docker rm -f mysql 2>/dev/null || true

                    docker run -d \
                        --name mysql \
                        --network "$CD_NETWORK" \
                        -e MYSQL_ROOT_PASSWORD="$DB_PASSWORD" \
                        -e MYSQL_DATABASE="$DB_NAME" \
                        -v "$MYSQL_VOLUME:/var/lib/mysql" \
                        --health-cmd="mysqladmin ping -h localhost -uroot -p$DB_PASSWORD" \
                        --health-interval=10s \
                        --health-timeout=5s \
                        --health-retries=10 \
                        --health-start-period=30s \
                        mysql:8.0

                    for i in $(seq 1 30); do
                        if [ "$(docker inspect -f '{{.State.Health.Status}}' mysql 2>/dev/null)" = "healthy" ]; then
                            echo "MySQL est prêt"
                            exit 0
                        fi
                        sleep 5
                    done

                    docker logs mysql --tail 50
                    exit 1
                '''
            }
        }

        stage('Deploy Backend') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-creds',
                    usernameVariable: 'DH_USER',
                    passwordVariable: 'DH_PASS'
                )]) {
                    sh '''
                        echo "$DH_PASS" | docker login -u "$DH_USER" --password-stdin

                        docker pull "$IMAGE_NAME"

                        docker rm -f backend-app 2>/dev/null || true

                        docker run -d \
                            --name backend-app \
                            --network "$CD_NETWORK" \
                            -e SPRING_DATASOURCE_URL="jdbc:mysql://mysql:3306/test_db?createDatabaseIfNotExist=true" \
                            -e SPRING_DATASOURCE_USERNAME="$DB_USER" \
                            -e SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD" \
                            -p 8086:8080 \
                            "$IMAGE_NAME"

                        docker logout
                    '''
                }
            }
        }

        stage('Verify') {
            steps {
                sh '''
                    echo "Conteneurs déployés :"
                    docker ps

                    echo "Vérification des logs du backend :"
                    sleep 15
                    docker logs backend-app

                    for i in $(seq 1 24); do
                        if curl -sf http://localhost:8086/entreprise/all; then
                            echo ""
                            echo "Backend OK"
                            exit 0
                        fi
                        echo "En attente du backend... ($i)"
                        sleep 5
                    done

                    echo "Le backend ne répond pas"
                    docker logs backend-app --tail 50
                    exit 1
                '''
            }
        }
    }

    post {
        success {
            echo 'Pipeline CD terminé : SUCCESS'
        }
        failure {
            echo 'Échec du pipeline CD'
        }
    }
}
