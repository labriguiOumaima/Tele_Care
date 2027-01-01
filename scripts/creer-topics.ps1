# Jalon V8.0 : cree les 7 topics de la saga (Kafka demarre par docker compose)
$topics = "intervention.creee","intervention.beneficiaire.valide","intervention.beneficiaire.refuse","intervention.assistant.reserve","intervention.assistant.refuse","intervention.confirmee","intervention.annulee"
foreach ($t in $topics) {
  docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --if-not-exists --topic $t --partitions 3 --replication-factor 1
}
# Topics historiques et projections hors des sept faits de la saga
foreach ($t in "alert-triggered","emergency-resolved","alerte.actualisee","intervention.suivi") {
  docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --if-not-exists --topic $t --partitions 3 --replication-factor 1
}
docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
