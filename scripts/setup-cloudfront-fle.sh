#!/usr/bin/env bash
# Creates CloudFront public key, FLE profile, and FLE config.
# Fill DIST_ID, then attach the printed FieldLevelEncryptionId to a cache behavior.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PUBLIC_KEY_PEM="${PUBLIC_KEY_PEM:-$ROOT/keys/public_key.pem}"
KEY_NAME="${KEY_NAME:-PaymentPublicKey}"
PROVIDER_NAME="${PROVIDER_NAME:-PaymentProvider}"
PROFILE_NAME="${PROFILE_NAME:-PaymentFleProfile}"
FIELD_PATTERN="${FIELD_PATTERN:-credit_card}"

if [[ ! -f "$PUBLIC_KEY_PEM" ]]; then
  echo "Missing $PUBLIC_KEY_PEM. Run scripts/generate-keys.sh first." >&2
  exit 1
fi

CALLER="$(date +%s)"
ENCODED_KEY_JSON="$(python3 -c 'import json,sys; print(json.dumps(sys.stdin.read()))' < "$PUBLIC_KEY_PEM")"

PUBLIC_KEY_ID="$(aws cloudfront create-public-key --public-key-config "{
  \"CallerReference\": \"fle-key-$CALLER\",
  \"Name\": \"$KEY_NAME\",
  \"EncodedKey\": $ENCODED_KEY_JSON,
  \"Comment\": \"FLE public key for payment fields\"
}" --query 'PublicKey.Id' --output text)"

echo "PublicKeyId=$PUBLIC_KEY_ID"

PROFILE_ID="$(aws cloudfront create-field-level-encryption-profile \
  --field-level-encryption-profile-config "{
    \"Name\": \"$PROFILE_NAME\",
    \"CallerReference\": \"fle-profile-$CALLER\",
    \"Comment\": \"Encrypt credit_card at the edge\",
    \"EncryptionEntities\": {
      \"Quantity\": 1,
      \"Items\": [
        {
          \"PublicKeyId\": \"$PUBLIC_KEY_ID\",
          \"ProviderId\": \"$PROVIDER_NAME\",
          \"FieldPatterns\": {
            \"Quantity\": 1,
            \"Items\": [\"$FIELD_PATTERN\"]
          }
        }
      ]
    }
  }" --query 'FieldLevelEncryptionProfile.Id' --output text)"

echo "ProfileId=$PROFILE_ID"

CONFIG_ID="$(aws cloudfront create-field-level-encryption-config \
  --field-level-encryption-config "{
    \"CallerReference\": \"fle-config-$CALLER\",
    \"Comment\": \"FLE for checkout POST\",
    \"QueryArgProfileConfig\": {
      \"ForwardWhenQueryArgProfileIsUnknown\": false,
      \"QueryArgProfiles\": { \"Quantity\": 0, \"Items\": [] }
    },
    \"ContentTypeProfileConfig\": {
      \"ForwardWhenContentTypeIsUnknown\": false,
      \"ContentTypeProfiles\": {
        \"Quantity\": 1,
        \"Items\": [
          {
            \"Format\": \"URLEncoded\",
            \"ProfileId\": \"$PROFILE_ID\",
            \"ContentType\": \"application/x-www-form-urlencoded\"
          }
        ]
      }
    }
  }" --query 'FieldLevelEncryption.Id' --output text)"

echo "FieldLevelEncryptionId=$CONFIG_ID"
echo
echo "Attach this ID to the checkout cache behavior (FieldLevelEncryptionId)."
echo "ViewerProtocolPolicy must be https-only or redirect-to-https."
echo "AllowedMethods must include POST."
echo "Origin must support chunked transfer encoding."
