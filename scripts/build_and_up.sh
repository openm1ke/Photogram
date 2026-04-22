#!/usr/bin/env bash
cd ../
./gradlew bootJar && docker compose up -d
