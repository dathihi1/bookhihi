#!/bin/bash

# BookHiHi Kafka Topics Initialization Script
# This script creates all necessary Kafka topics for the microservices

echo "Creating Kafka topics for BookHiHi..."

# Book and Chapter topics
echo "Creating book and chapter topics..."
docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic book.created \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic book.updated \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic book.deleted \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic chapter.created \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic chapter.updated \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

# Notification topics
echo "Creating notification topics..."
docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic notification.book \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic notification.chat \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic notification.social \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

# Chat topics
echo "Creating chat topics..."
docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic chat.messages \
  --partitions 5 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic chat.typing \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic chat.presence \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

# Comment topics
echo "Creating comment topics..."
docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic comment.created \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic comment.updated \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic comment.deleted \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

# User event topics
echo "Creating user event topics..."
docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic user.followed \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

docker exec -it bookhihi-kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic user.favorited \
  --partitions 3 \
  --replication-factor 1 \
  --if-not-exists

echo "Listing all topics..."
docker exec -it bookhihi-kafka kafka-topics --list --bootstrap-server localhost:9092

echo "Kafka topics created successfully!"
