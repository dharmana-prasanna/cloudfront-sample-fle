#!/usr/bin/env bash
# Store the PKCS#8 private key as an SSM SecureString (encrypted by KMS).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PARAM="${PARAM:-/cloudfront/fle/payment/private-key}"
KEY_FILE="${KEY_FILE:-$ROOT/keys/private_key_pkcs8.pem}"
KMS_KEY_ID="${KMS_KEY_ID:-}"

if [[ ! -f "$KEY_FILE" ]]; then
  echo "Missing $KEY_FILE. Run scripts/generate-keys.sh first." >&2
  exit 1
fi

ARGS=(put-parameter --type SecureString --name "$PARAM" --value "file://$KEY_FILE" --overwrite)
if [[ -n "$KMS_KEY_ID" ]]; then
  ARGS+=(--key-id "$KMS_KEY_ID")
fi

aws ssm "${ARGS[@]}"
echo "Stored private key at $PARAM"
echo "Grant ssm:GetParameter + kms:Decrypt only to the payment-service task role."
