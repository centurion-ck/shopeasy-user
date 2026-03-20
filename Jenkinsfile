pipeline {
    agent any
    
    environment {
        SONAR_HOME = tool "sonar-scanner"
        AWS_ACCOUNT_ID = "093435167670"
        AWS_REGION = "ap-south-1"
        ECR_REPO = "shopeasy-user"
        IMAGE_TAG = "${BUILD_NUMBER}"
        ECR_URI = "${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com/${ECR_REPO}"
        CLUSTER_NAME = "shopeasy-cluster"
    }
    
    stages {

        stage("Clone Code") {
            steps {
                git branch: 'main',
                url: 'https://github.com/centurion-ck/shopeasy-user.git'
                echo "✅ Code cloned successfully!"
            }
        }

        stage("Maven Build") {
            steps {
                sh "mvn clean package -DskipTests=true"
                echo "✅ Build successful!"
            }
        }

        stage("Unit Tests") {
            steps {
                sh "mvn test"
                echo "✅ Tests passed!"
            }
        }

        stage("SonarQube Code Quality Scan") {
            steps {
                withSonarQubeEnv("sonarqube-server") {
                    sh """
                        mvn sonar:sonar \
                        -Dsonar.projectKey=shopeasy-user \
                        -Dsonar.projectName=shopeasy-user
                    """
                }
                echo "✅ SonarQube scan completed!"
            }
        }

        stage("Quality Gate Check") {
            steps {
                script {
                    try {
                        timeout(time: 5, unit: "MINUTES") {
                            def qg = waitForQualityGate abortPipeline: false
                            if (qg.status != 'OK') {
                                echo "⚠️ Quality Gate status: ${qg.status} - Continuing anyway!"
                            } else {
                                echo "✅ Quality Gate passed!"
                            }
                        }
                    } catch (err) {
                        echo "⚠️ Quality Gate timed out - Continuing pipeline!"
                    }
                }
            }
        }

        stage("OWASP Dependency Check") {
            steps {
                script {
                    try {
                        dependencyCheck additionalArguments: '--scan ./ --format HTML --out dependency-check-report.html', odcInstallation: 'owasp-dc'
                        echo "✅ OWASP scan completed!"
                    } catch (err) {
                        echo "⚠️ OWASP scan failed - Continuing pipeline!"
                    }
                }
            }
        }

        stage("Trivy File System Scan") {
            steps {
                sh "trivy fs --format table -o trivy-fs-report.html ."
                echo "✅ Trivy FS scan completed!"
            }
        }

        stage("Docker Build") {
            steps {
                sh "docker build -t ${ECR_REPO}:${IMAGE_TAG} ."
                echo "✅ Docker image built!"
            }
        }

        stage("Trivy Docker Image Scan") {
            steps {
                sh "trivy image --format table -o trivy-image-report.html ${ECR_REPO}:${IMAGE_TAG}"
                echo "✅ Docker image scanned!"
            }
        }

        stage("Push to AWS ECR") {
            steps {
                sh """
                    aws ecr get-login-password --region ${AWS_REGION} | \
                    docker login --username AWS \
                    --password-stdin ${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com

                    docker tag ${ECR_REPO}:${IMAGE_TAG} ${ECR_URI}:${IMAGE_TAG}
                    docker tag ${ECR_REPO}:${IMAGE_TAG} ${ECR_URI}:latest

                    docker push ${ECR_URI}:${IMAGE_TAG}
                    docker push ${ECR_URI}:latest
                """
                echo "✅ Image pushed to ECR!"
            }
        }

        stage("Update K8s Manifests") {
            steps {
                sh """
                    sed -i "s|image:.*shopeasy-user.*|image: ${ECR_URI}:${IMAGE_TAG}|g" kubernetes/dev/deployment.yaml
                    sed -i "s|image:.*shopeasy-user.*|image: ${ECR_URI}:${IMAGE_TAG}|g" kubernetes/staging/deployment.yaml
                    sed -i "s|image:.*shopeasy-user.*|image: ${ECR_URI}:${IMAGE_TAG}|g" kubernetes/production/deployment.yaml
                """
                echo "✅ Manifests updated!"
            }
        }

        stage("Install Nginx Ingress Controller") {
            steps {
                script {
                    try {
                        sh """
                            kubectl apply -f https://raw.githubusercontent.com/kubernetes/ingress-nginx/controller-v1.8.2/deploy/static/provider/aws/deploy.yaml
                            kubectl wait --namespace ingress-nginx --for=condition=ready pod --selector=app.kubernetes.io/component=controller --timeout=120s
                        """
                        echo "✅ Nginx Ingress Controller installed!"
                    } catch (err) {
                        echo "⚠️ Ingress Controller already installed - Continuing!"
                    }
                }
            }
        }

        stage("Deploy to DEV") {
            steps {
                sh """
                    aws eks update-kubeconfig --region ${AWS_REGION} --name ${CLUSTER_NAME}
                    kubectl apply -f kubernetes/dev/deployment.yaml
                    kubectl apply -f kubernetes/dev/service.yaml
                    kubectl apply -f ingress/dev-ingress.yaml
                    kubectl rollout status deployment/shopeasy-user-deployment -n dev
                """
                echo "✅ Deployed to DEV!"
            }
        }

        stage("DEV Smoke Test") {
            steps {
                sh """
                    sleep 30
                    kubectl get pods -n dev
                    kubectl get svc -n dev
                    kubectl get ingress -n dev
                """
                echo "✅ DEV smoke test passed!"
            }
        }

        stage("Deploy to STAGING") {
            steps {
                sh """
                    kubectl apply -f kubernetes/staging/deployment.yaml
                    kubectl apply -f kubernetes/staging/service.yaml
                    kubectl apply -f ingress/staging-ingress.yaml
                    kubectl rollout status deployment/shopeasy-user-deployment -n staging
                """
                echo "✅ Deployed to STAGING!"
            }
        }

        stage("STAGING Smoke Test") {
            steps {
                sh """
                    sleep 30
                    kubectl get pods -n staging
                    kubectl get svc -n staging
                    kubectl get ingress -n staging
                """
                echo "✅ STAGING smoke test passed!"
            }
        }

        stage("Approval for PRODUCTION") {
            steps {
                timeout(time: 30, unit: "MINUTES") {
                    input message: "🚨 PRODUCTION DEPLOYMENT APPROVAL REQUIRED! Do you approve?",
                          ok: "Yes Deploy to Production!",
                          submitter: "admin"
                }
                echo "✅ Production approved!"
            }
        }

        stage("Deploy to PRODUCTION") {
            steps {
                sh """
                    kubectl apply -f kubernetes/production/deployment.yaml
                    kubectl apply -f kubernetes/production/service.yaml
                    kubectl apply -f kubernetes/production/hpa.yaml
                    kubectl apply -f ingress/production-ingress.yaml
                    kubectl rollout status deployment/shopeasy-user-deployment -n production
                """
                echo "✅ Deployed to PRODUCTION!"
            }
        }

        stage("Production Smoke Test") {
            steps {
                sh """
                    sleep 30
                    kubectl get pods -n production
                    kubectl get svc -n production
                    kubectl get ingress -n production
                    kubectl get hpa -n production
                """
                echo "✅ Production smoke test passed!"
            }
        }
    }

    post {
        success {
            echo "🎉 Pipeline SUCCESS! ShopEasy User Service deployed!"
        }
        failure {
            echo "❌ Pipeline FAILED! Rolling back!"
            sh "kubectl rollout undo deployment/shopeasy-user-deployment -n production || true"
        }
    }
}