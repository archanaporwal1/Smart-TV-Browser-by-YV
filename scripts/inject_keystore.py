import base64
import binascii
import hashlib
import os
import sys


def main() -> int:
    raw_b64 = os.environ.get("KEYSTORE_BASE64", "").strip().strip('"').strip("'")
    output_path = os.environ.get("KEYSTORE_OUT", "my-upload-key.jks").strip()

    if not raw_b64:
        print("Error: KEYSTORE_BASE64 environment variable is empty.", file=sys.stderr)
        return 1

    # Remove accidental newlines, spaces, or whitespace from copy-pasted Base64
    cleaned_b64 = "".join(raw_b64.split())

    try:
        keystore_bytes = base64.b64decode(cleaned_b64, validate=True)
    except binascii.Error as exc:
        print(f"Error: Invalid Base64 in KEYSTORE_BASE64: {exc}", file=sys.stderr)
        return 1

    if len(keystore_bytes) < 64:
        print("Error: Decoded keystore looks unexpectedly small.", file=sys.stderr)
        return 1

    # Sanity check JKS (0xFEEDFEED) or PKCS12 (ASN.1 SEQUENCE 0x30) magic bytes
    is_jks = keystore_bytes[:4] == b"\xfe\xed\xfe\xed"
    is_pkcs12 = keystore_bytes[0:1] == b"\x30"
    if not (is_jks or is_pkcs12):
        print(
            "Warning: Keystore header does not match standard JKS or PKCS12 magic bytes.",
            file=sys.stderr,
        )

    out_dir = os.path.dirname(os.path.abspath(output_path))
    if out_dir:
        os.makedirs(out_dir, exist_ok=True)

    with open(output_path, "wb") as f:
        f.write(keystore_bytes)

    digest = hashlib.sha256(keystore_bytes).hexdigest()[:16]
    fmt = "JKS" if is_jks else ("PKCS12" if is_pkcs12 else "UNKNOWN")
    print(
        f"Successfully injected {fmt} keystore ({len(keystore_bytes)} bytes, sha256:{digest}...) to {output_path}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
