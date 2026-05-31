#!/bin/bash
set -e

docker build -t p2p-node:latest .
docker compose up -d
