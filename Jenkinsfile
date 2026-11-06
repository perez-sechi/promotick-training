pipeline {
  agent { label 'sandbox' }
  options {
    disableConcurrentBuilds()
    timeout(time: 8, unit: 'MINUTES')
    buildDiscarder(logRotator(numToKeepStr: '15', artifactNumToKeepStr: '10'))
    skipDefaultCheckout(true)
  }
  parameters { choice(name: 'ACTION', choices: ['DEPLOY', 'ROLLBACK', 'STATUS'], description: 'Operación limitada al contenedor del piloto en DEV002.') }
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
    stage('Compilar y verificar') {
      when { expression { params.ACTION == 'DEPLOY' } }
      steps { sh 'python3 build.py' }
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
    always { archiveArtifacts artifacts: 'dist/*,piloto.tar.gz,deployment-result.json', allowEmptyArchive: true, fingerprint: true }
    cleanup { deleteDir() }
  }
}
