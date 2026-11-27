// Compila y prueba los Cores, genera el portal y gestiona el contenedor del piloto en
// DEV002 (README.md, «Compilación y despliegue en Jenkins»). DEPLOY publica el portal en
// el contenedor, empaquetado en un solo index.html (ci/empaquetar.py); los Cores sólo
// quedan como artefactos.
// El agente necesita JDK 25, Node con npx, curl, python3 con boto3 y salida a Internet
// (npm para @redocly/cli y Maven Central para los Cores).
pipeline {
  agent { label 'sandbox' }
  options {
    disableConcurrentBuilds()
    timeout(time: 20, unit: 'MINUTES')
    buildDiscarder(logRotator(numToKeepStr: '15', artifactNumToKeepStr: '10'))
    skipDefaultCheckout(true)
  }
  parameters { choice(name: 'ACTION', choices: ['DEPLOY', 'ROLLBACK', 'STATUS'], description: 'Operación limitada al contenedor del piloto en DEV002. DEPLOY compila y publica el portal.') }
  triggers { pollSCM('H/2 * * * *') }
  stages {
    stage('Checkout Bitbucket') {
      steps {
        deleteDir()
        script {
          def revision = checkout scm
          env.GIT_COMMIT = revision.GIT_COMMIT
        }
      }
    }
    stage('Cores: pruebas y jar') {
      when { expression { params.ACTION == 'DEPLOY' } }
      steps { sh 'bash ci/build-cores.sh' }
      post {
        always { junit allowEmptyResults: true, testResults: 'cores/*/target/surefire-reports/*.xml' }
      }
    }
    stage('Portal: lint y páginas') {
      when { expression { params.ACTION == 'DEPLOY' } }
      steps {
        sh 'bash build-portal.sh'
        sh 'tar --exclude=CLAUDE.md -czf portal.tar.gz portal'
      }
    }
    stage('Empaquetar el portal para el piloto') {
      when { expression { params.ACTION == 'DEPLOY' } }
      steps { sh 'python3 ci/empaquetar.py' }
    }
    stage('Desplegar piloto / rollback / estado') {
      environment { PILOT_ACTION = "${params.ACTION}" }
      steps {
        withCredentials([usernamePassword(credentialsId: 'pilot-dev002-deploy', usernameVariable: 'AWS_ACCESS_KEY_ID', passwordVariable: 'AWS_SECRET_ACCESS_KEY')]) {
          sh 'set +x; AWS_EC2_METADATA_DISABLED=true python3 ci/deploy.py'
        }
      }
    }
  }
  post {
    always { archiveArtifacts artifacts: 'cores/*/target/*.jar,portal.tar.gz,dist/*,piloto.tar.gz,deployment-result.json', allowEmptyArchive: true, fingerprint: true }
    cleanup { deleteDir() }
  }
}
