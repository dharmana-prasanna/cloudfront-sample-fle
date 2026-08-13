#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
KEY_DIR="$ROOT/keys"
mkdir -p "$KEY_DIR"

openssl genrsa -out "$KEY_DIR/private_key.pem" 2048
openssl rsa -pubout -in "$KEY_DIR/private_key.pem" -out "$KEY_DIR/public_key.pem"
openssl pkcs8 -topk8 -nocrypt -in "$KEY_DIR/private_key.pem" -out "$KEY_DIR/private_key_pkcs8.pem"
chmod 600 "$KEY_DIR/private_key.pem" "$KEY_DIR/private_key_pkcs8.pem"

echo "Wrote:"
echo "  $KEY_DIR/public_key.pem          <- upload to CloudFront"
echo "  $KEY_DIR/private_key_pkcs8.pem   <- payment service only (never CloudFront)"
