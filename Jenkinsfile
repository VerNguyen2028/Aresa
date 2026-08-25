pipeline {
  agent any
  stages {
    stage('Checkout') {
      steps {
        checkout scm
      }
    }
    stage('Build') {
      steps {
        echo 'Dang cai dat cac thu vien'
        sh 'npm install'
      }
    }

    stage('Test') {
      steps {
        echo 'Dang chay Running test'
        sh 'npm test'
      }
    }

    stage('Dang trien khai len Staging//Production') {
      steps {
        echo 'Dong goi va trien khai len moi truong'
      }
    }
  }

  post {
    always {
      echo 'Quy trinh pipeline da hoan tat'
    }
  }
}
