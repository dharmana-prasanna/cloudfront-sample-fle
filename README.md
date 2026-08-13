# CloudFront Field-Level Encryption: writeup and Spring Boot sample

TLS protects hops. It does not protect fields after the ALB terminates TLS. CloudFront Field-Level Encryption (FLE) encrypts named POST fields at the edge with your RSA public key so ALB, order services, and logs only ever see ciphertext. The payment service is the only component with the private key.

This repo is a runnable Spring Boot (Gradle) sample of that split.

## Why TLS is not enough

```
  Browser --HTTPS--> CloudFront --HTTPS--> ALB --HTTP/TLS--> EC2/ECS
                                              |
                                              +-- SSL terminated --
                                              |
                                              v
                                      plaintext in memory
                                      plaintext in access logs
                                      plaintext in CloudWatch
                                      plaintext in every downstream hop
```

After ALB (or any TLS terminator) the body is cleartext. A compromised order service, a debug log, or a packet capture inside the VPC all see the PAN.

FLE moves encryption to the CloudFront edge, before the origin ever reads the field.

## Sequence: with FLE

```
  Browser              CloudFront              ALB           OrderService         PaymentService
     |                      |                   |                 |                     |
     | POST /checkout       |                   |                 |                     |
     | credit_card=4111...  |                   |                 |                     |
     |--------------------->|                   |                 |                     |
     |                      | encrypt field     |                 |                     |
     |                      | with RSA pub key  |                 |                     |
     |                      |------------------>|                 |                     |
     |                      |  credit_card=AYA. |                 |                     |
     |                      |                   |---------------->|                     |
     |                      |                   |  ciphertext     | log order (safe)    |
     |                      |                   |                 |-------------------->|
     |                      |                   |                 |  ciphertext         |
     |                      |                   |                 |                     | load private key
     |                      |                   |                 |                     | decrypt PAN
     |                      |                   |                 |                     | authorize (mask logs)
     |                      |                   |                 |<--------------------|
     |<-------------------- |<------------------|<----------------|  AUTHORIZED         |
```

## Who sees the PAN

```
+----------------------+-------------+----------------------------------+
| Component            | Sees PAN?   | Why                              |
+----------------------+-------------+----------------------------------+
| Browser              | Yes         | User typed it                    |
| CloudFront edge      | Yes, briefly| Encrypts then discards plaintext |
| ALB                  | No          | Field is already ciphertext      |
| Order service        | No          | Forwards credit_card as-is       |
| CloudWatch / ALB logs| No          | Ciphertext only                  |
| Payment service      | Yes         | Only holder of private key       |
| Card processor       | Yes         | Needs PAN to authorize           |
+----------------------+-------------+----------------------------------+
```

## How CloudFront encrypts (not raw RSA of the PAN)

CloudFront uses the AWS Encryption SDK envelope, not a bare RSA-OAEP of the field:

```
  plaintext PAN
       |
       v
  random AES data key  ----encrypt payload---->  ciphertext body
       |
       v
  RSA-OAEP-SHA-256 wrap of data key
  (your 2048-bit CloudFront public key)
       |
       v
  AWS Encryption SDK message  ->  Base64  ->  form field value
```

Algorithm string the origin must use: `RSA/ECB/OAEPWithSHA-256AndMGF1Padding`.

Master-key identity that must match the CloudFront profile exactly:

```
+------------------+--------------------------------------------+
| Decrypt param    | CloudFront setting                         |
+------------------+--------------------------------------------+
| PROVIDER_NAME    | FLE profile "Provider name"                |
| KEY_NAME         | Public key "Key name"                      |
| ALGORITHM        | RSA/ECB/OAEPWithSHA-256AndMGF1Padding      |
+------------------+--------------------------------------------+
```

A mismatch in provider or key name fails decryption even with the correct private key.

AWS Encryption SDK Java 2.x defaults to requiring key commitment. CloudFront FLE messages do not include it. This sample sets `CommitmentPolicy.ForbidEncryptAllowDecrypt`.

## Constraints (plan for these)

```
+--------------------------------------+----------------------------------------------+
| Constraint                           | Implication                                  |
+--------------------------------------+----------------------------------------------+
| HTTPS POST/PUT only                  | Viewer protocol HTTPS; methods include POST  |
| Content-Type                         | application/x-www-form-urlencoded only       |
| Not JSON, not multipart              | Checkout must be a form POST, not JSON body  |
| Max 10 fields / request              | Encrypt PAN/CVV/SSN, not the whole payload   |
| Field names case-sensitive           | credit_card != CreditCard                    |
| No overlapping wildcards             | CreditCard* and Credit* cannot both be used  |
| RSA 2048-bit                         | openssl genrsa 2048                          |
| Origin chunked encoding              | Spring Boot / Tomcat already support this    |
| Ciphertext size                      | ~1.5-2 KB per field (envelope overhead)      |
| 10 FLE configs / account             | Share configs across distributions           |
+--------------------------------------+----------------------------------------------+
```

JSON in the request body is **not** encrypted. This is the usual mismatch with architecture diagrams that show `"credit_card": "4111..."`. Use a form POST:

```
POST /checkout HTTP/1.1
Host: dxxxx.cloudfront.net
Content-Type: application/x-www-form-urlencoded

id=123&total=%2450&credit_card=4111-2222-3333-4444
```

After FLE:

```
id=123&total=%2450&credit_card=AYABeHxZ0ZqWyysqxrB5pEBSYw4AAA...
```

If the public API must stay JSON, FLE does not apply. Encrypt in the client, or terminate JSON at a dedicated edge function you control. Do not assume CloudFront will encrypt JSON keys.

## Method call stack (this sample)

```
Browser
  POST application/x-www-form-urlencoded /checkout
    CloudFront FLE (edge, not in this repo)
      ALB
        CheckoutController.checkout(id, total, credit_card)
          OrderService.process(...)
            log.info("Processed order {}, card: {}", ...)   // ciphertext
            PaymentService.charge(...)
              FleDecryptor.decrypt(base64)
                PemKeyParser.publicKeyFromPrivate
                AwsCrypto.decryptData(JceMasterKey)
              CardProcessor.authorize(orderId, pan)
                log last-4 only
              PaymentService.mask(pan)
            return CheckoutAccepted(status, ciphertext preview)
```

Payment service is the only node that calls `FleDecryptor`. Order service never imports decrypt APIs in a real split-deploy; this sample keeps both in one process to make the flow runnable, with the private key loaded only into the decryptor bean.

## Sample layout

```
cloudfront-fle-sample/
  src/main/java/com/example/fle/
    order/       CheckoutController, OrderService   (no private key usage)
    payment/     PaymentService, CardProcessor      (decrypt + mask)
    crypto/      FleDecryptor, key loading
    local/       LocalEncryptController             (dev only)
  scripts/
    generate-keys.sh
    setup-cloudfront-fle.sh
    store-private-key-ssm.sh
```

## Run locally (no CloudFront)

```
cd cloudfront-fle-sample
chmod +x scripts/*.sh
./scripts/generate-keys.sh
./gradlew test
./gradlew bootRun
```

Simulate the edge encrypt, then checkout:

```
CIPHER=$(curl -s -X POST http://localhost:8080/local/encrypt \
  -d 'credit_card=4111-2222-3333-4444' \
  | python3 -c 'import sys,json; print(json.load(sys.stdin)["credit_card"])')

curl -s -X POST http://localhost:8080/checkout \
  -d "id=123&total=%2450&credit_card=${CIPHER}"
```

Expected: `status=AUTHORIZED`, response does not contain `4111-2222-3333-4444`, order log line contains ciphertext.

Disable `/local/encrypt` everywhere except a laptop:

```
fle.local-simulator: false
```

## Wire CloudFront

1. Generate keys (`scripts/generate-keys.sh`).
2. Upload `keys/public_key.pem` to CloudFront (or run `scripts/setup-cloudfront-fle.sh`).
3. Profile: provider `PaymentProvider`, key name `PaymentPublicKey`, field `credit_card`.
4. Config: content type `application/x-www-form-urlencoded`, format `URLEncoded`. Set `ForwardWhenContentTypeIsUnknown=false` so JSON POSTs are not silently forwarded in plaintext.
5. Attach the config ID to the cache behavior that serves `/checkout`.
6. Cache behavior: ViewerProtocolPolicy `https-only` or `redirect-to-https`; AllowedMethods include POST; OriginProtocolPolicy `https-only` or `match-viewer`.
7. Store PKCS#8 private key in SSM and run the app with `--spring.profiles.active=aws`.

```
aws ssm put-parameter \
  --name /cloudfront/fle/payment/private-key \
  --type SecureString \
  --value file://keys/private_key_pkcs8.pem \
  --key-id alias/fle-payment
```

IAM on the payment task role only:

```
ssm:GetParameter  on  arn:...:parameter/cloudfront/fle/payment/private-key
kms:Decrypt       on  the CMK that encrypts that parameter
```

Order service role must not have those permissions.

## Origin decrypt (production shape)

```java
AwsCrypto crypto = AwsCrypto.builder()
    .withCommitmentPolicy(CommitmentPolicy.ForbidEncryptAllowDecrypt)
    .build();

JceMasterKey masterKey = JceMasterKey.getInstance(
    publicKey,
    privateKey,
    "PaymentProvider",   // profile provider name
    "PaymentPublicKey",  // CloudFront public key name
    "RSA/ECB/OAEPWithSHA-256AndMGF1Padding");

byte[] decoded = Base64.getDecoder().decode(formField);
String pan = new String(crypto.decryptData(masterKey, decoded).getResult(), UTF_8);
```

Full class: `src/main/java/com/example/fle/crypto/FleDecryptor.java`.

## Key rotation

```
 t0  generate keypair-B (2048)
 t1  put private-B in SSM (new parameter or version)
 t2  upload public-B; create profile-B; dual-decrypt in payment
     (try B, fall back to A)
 t3  point FLE config at profile-B
 t4  wait for all in-flight POSTs (minutes, not days)
 t5  remove fallback to private-A; disable public-A
```

Do not overwrite the only private key before CloudFront is serving the new public key.

## What FLE does not do

```
+----------------------------------+-----------------------------------------------+
| Not provided                     | Still your job                                |
+----------------------------------+-----------------------------------------------+
| PCI scope disappearance          | Payment service remains in PCI scope          |
| Encryption at rest of PAN        | Tokenize or store in a vault after authorize  |
| Safe logging in payment          | Mask; never log full PAN after decrypt        |
| JSON / GraphQL / multipart       | Use form-urlencoded or a different design     |
| >10 sensitive fields             | Split requests or encrypt client-side         |
| Private key protection           | SSM+KMS, CloudHSM, or HSM; never in git/AMI   |
+----------------------------------+-----------------------------------------------+
```

## Failure modes to set explicitly

```
+---------------------------------------------+---------------------------+
| Situation                                   | Recommended config        |
+---------------------------------------------+---------------------------+
| Content-Type not in the FLE config (JSON)   | Do not forward            |
| fle-profile query arg unknown               | Do not forward            |
| Origin cannot decode chunked bodies         | Fix origin; FLE requires it|
| Provider/key name mismatch on decrypt       | Decrypt fails closed      |
+---------------------------------------------+---------------------------+
```

Fail closed. Forwarding unknown content types is how a JSON client bypasses FLE and puts a PAN in plaintext on the origin.

## References

- https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/field-level-encryption.html
- https://aws.amazon.com/blogs/security/how-to-enhance-the-security-of-sensitive-customer-data-by-using-amazon-cloudfront-field-level-encryption/
