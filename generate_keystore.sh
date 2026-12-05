#!/usr/bin/env bash
set -euo pipefail

: "${KEYSTORE_PASSWORD:?Set KEYSTORE_PASSWORD in your environment}"
: "${KEY_PASSWORD:?Set KEY_PASSWORD in your environment}"
: "${KEY_ALIAS:=megaapp}"

keytool -genkey -v -keystore release.keystore -alias "$KEY_ALIAS" \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "$KEYSTORE_PASSWORD" -keypass "$KEY_PASSWORD" \
  -dname "CN=MegaApp, OU=SuperBrowser, O=MegaApp, L=Istanbul, S=TR, C=TR"

base64 -w0 release.keystore
