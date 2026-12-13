# ph-totp

<!-- ph-badge-start -->
[![Sonatype Central](https://maven-badges.sml.io/sonatype-central/com.helger/ph-totp-parent-pom/badge.svg)](https://maven-badges.sml.io/sonatype-central/com.helger/ph-totp-parent-pom/)
[![javadoc](https://javadoc.io/badge2/com.helger/ph-totp/javadoc.svg)](https://javadoc.io/doc/com.helger/ph-totp)

> If this project saved you some time or made your day a little easier, a star would mean a lot — it helps others find it too.
<!-- ph-badge-end -->

A Java 17+ library for generating and verifying [Time-based One-Time
Passwords (TOTP)](https://datatracker.ietf.org/doc/html/rfc6238) for Multi-Factor
Authentication, plus an optional ZXing-based QR-code image generator.

Forked and refactored from [`samdjstevens/java-totp`](https://github.com/samdjstevens/java-totp)
v1.7.1 (MIT). See [`NOTICE.txt`](NOTICE.txt) for upstream attribution.

## Modules

| Module | Description | Compile-scope deps |
| ------ | ----------- | ------------------ |
| `ph-totp` | Secret/code/time/recovery logic and the `otpauth://` URI builder (`QrData`). No image dependencies. | `ph-base`, `commons-net` (optional, only for `NtpTimeProvider`) |
| `ph-totp-qrcode` | ZXing-based PNG QR code image generator and `data:` URI helper. | `ph-totp`, `zxing-core`, `zxing-javase` |

## Maven coordinates

```xml
<dependency>
  <groupId>com.helger</groupId>
  <artifactId>ph-totp</artifactId>
  <version>2.0.0</version>
</dependency>

<!-- only if you need QR-code image generation -->
<dependency>
  <groupId>com.helger</groupId>
  <artifactId>ph-totp-qrcode</artifactId>
  <version>2.0.0</version>
</dependency>
```

## Usage

### Generate a shared secret

```java
ISecretGenerator aGen = new DefaultSecretGenerator ();
String sSecret = aGen.generate ();
// sSecret = "BP26TDZUZ5SVPZJRIHCAUVREO5EWMHHV"
```

`DefaultSecretGenerator(int)` accepts a custom Base32 character count
(multiple of 8 recommended to avoid padding).

### Build the otpauth:// URI

```java
QrData aData = new QrData.Builder ()
    .label ("example@example.com")
    .secret (sSecret)
    .issuer ("AppName")
    .algorithm (EHashingAlgorithm.SHA1)
    .digits (6)
    .period (30)
    .build ();
String sUri = aData.getUri ();
```

### Generate a PNG QR code (requires `ph-totp-qrcode`)

```java
IQrCodeImageGenerator aImg = new ZxingPngQrCodeImageGenerator ();
byte [] aPng = aImg.generate (aData);
String sDataUri = DataUriEncoder.getDataUriForImage (aPng, aImg.getImageMimeType ());
// embed in HTML: <img src="${sDataUri}" />
```

### Verify a user-submitted code

```java
ITimeProvider aTime = new SystemTimeProvider ();
ICodeGenerator aCodeGen = new DefaultCodeGenerator ();
ICodeVerifier aVerifier = new DefaultCodeVerifier (aCodeGen, aTime);
boolean bOk = aVerifier.isValidCode (sSecret, sUserSubmittedCode);
```

`DefaultCodeVerifier` defaults to a 30-second period and ±1 bucket discrepancy
window. Both can be configured via fluent setters. The hashing algorithm and
digit count **must match** what was encoded in the `otpauth://` URI.

The verifier loops over the full discrepancy window even after a successful
match (avoids timing leaks) and uses constant-time byte comparison.

### Reject a replayed code

`isValidCode` alone cannot tell you whether a code was already used: a code is
accepted anywhere inside the discrepancy window, so the same one-time password
stays valid across more than one time slot. Use `getMatchingTimeSlot` to learn
which slot the code really belongs to, remember it per user, and reject
anything that is not newer:

```java
Long aSlot = aVerifier.getMatchingTimeSlot (sSecret, sUserSubmittedCode);
if (aSlot == null)
  return false;
// aLastUsedSlot is the value stored on the previous successful login
if (aLastUsedSlot != null && aSlot.longValue () <= aLastUsedSlot.longValue ())
  return false;
storeLastUsedSlot (aSlot);
return true;
```

Storing `getCurrentTimeSlot ()` instead would **not** work: a code matched in
slot `N` and replayed during slot `N+1` is still inside the window, and the
stored value would have advanced past it. Persist the returned slot, and make
the compare-and-store atomic if concurrent logins are possible.

### NTP time provider

If the system clock is unreliable, fetch time from an NTP server. Requires the
optional `commons-net` dependency on the classpath at runtime:

```java
ITimeProvider aTime = new NtpTimeProvider ("pool.ntp.org");
```

### Recovery codes

```java
String [] aCodes = new RecoveryCodeGenerator ().generateCodes (16);
// e.g. "tf8i-exmo-3lcb-slkm", "boyv-yq75-z99k-r308", ...
```

16 lowercase alphanumeric characters in 4 dash-separated groups; ~82 bits of
entropy. Storage, hashing, and association with users are the application's
responsibility.

## Build

```sh
mvn clean install
```

Skip GPG signing for local builds:

```sh
mvn -Dgpg.skip=true clean install
```

## License

Apache License 2.0. See [`LICENSE.txt`](LICENSE.txt). The original `java-totp`
codebase by Sam Stevens was MIT-licensed; that attribution is preserved in
[`NOTICE.txt`](NOTICE.txt).


# News and Noteworthy

v2.2.0 - work in progress
* Requires at least ph-commons 12.9.2
* Added the new class `CTotpVersion` in `ph-totp` with the constants `BUILD_VERSION` and `BUILD_TIMESTAMP`, read from the build-time generated `ph-totp-version.properties`
* **Replaced the `commons-codec` dependency with `ph-base`** (ph-commons 12.9.2). Base32 encoding and decoding now goes through the new class `SecretBase32Helper`.
  Generated secrets are byte for byte identical to before, and all secrets created by previous versions decode to the same key
* **Base32 decoding of secrets is now strict**: whitespace is removed and lower case is accepted, but any other character outside the Base32 alphabet (e.g. `0`, `1`, `-`, `!`) now fails with a `CodeGenerationException` (and so is never a valid code).
  Before, such characters were silently dropped, which resulted in a different key
* `QrData.getUri ()` now writes the secret in upper case, without whitespace and without `=` padding, as recommended by the Key URI Format
* `DefaultSecretGenerator (int)` now requires at least 2 characters - fewer would create an empty secret
* Argument checks use `ValueEnforcer`: a `null` `EHashingAlgorithm` in `DefaultCodeGenerator` now throws a `NullPointerException` instead of an `IllegalArgumentException`

v2.1.2 - 2026-11-13
* Added the new submodule `ph-totp-bom` - a Maven Bill of Materials (BOM) that manages the versions of `ph-totp` and `ph-totp-qrcode`

v2.1.1 - 2026-09-26
* `ZxingPngQrCodeImageGenerator` no longer creates a temporary file while encoding the PNG.
  The `ImageIO` default of caching in a file made QR code generation fail on a read-only file system.
  Based on [phoss-smp#567](https://github.com/phax/phoss-smp/issues/567) - thx @dv0gt

v2.1.0 - 2026-09-09
* Added `ICodeVerifier.getMatchingTimeSlot (String, String)` returning the time slot a code matched, or `null` - the basis for rejecting a replayed one-time password
* `ICodeVerifier.isValidCode (String, String)` is now a `default` method delegating to `getMatchingTimeSlot`. Custom implementations of `ICodeVerifier` must implement `getMatchingTimeSlot` instead
* Added `DefaultCodeVerifier.getCurrentTimeSlot ()` so callers no longer need to duplicate the bucket arithmetic

v2.0.0 - 2026-05-14
* Forked from `samdjstevens/java-totp` v1.7.1 and relicensed Apache 2.0 (original MIT terms preserved in `NOTICE.txt`)
* Java baseline raised to 17 (parent: `com.helger:parent-pom:3.0.3`)
* Group ID changed to `com.helger`; root package changed to `com.helger.totp`
* Split into two modules: `ph-totp` (logic + `otpauth://` URI builder, no image deps) and `ph-totp-qrcode` (ZXing PNG generator + `data:` URI helper)
* Removed the `totp-spring-boot-starter` module
* Removed the CircleCI configuration
* Interfaces re-prefixed (`ICodeGenerator`, `ICodeVerifier`, `ITimeProvider`, `ISecretGenerator`, `IQrCodeImageGenerator`); enum re-prefixed (`EHashingAlgorithm`)
* Renamed `ZxingPngQrGenerator` → `ZxingPngQrCodeImageGenerator`; moved to `ph-totp-qrcode`
* Renamed `Utils.getDataUriForImage` → `DataUriEncoder.getDataUriForImage`; moved to `ph-totp-qrcode`
* New constants holder `CTotp` for defaults (time period 30 s, discrepancy 1, code digits 6, secret length 32)
* `TotpInfo` class removed
* `InvalidParameterException` replaced with `IllegalArgumentException` in argument-validation paths
* Applied ph- code style throughout (Hungarian notation, JSpecify annotations, Allman braces)
* Tests migrated from JUnit 5 + Mockito to JUnit 4 with hand-rolled fakes
* Dependency bumps: `commons-codec` → 1.22.0, `commons-net` → 3.13.0, `zxing` → 3.5.4
* Added `org.jspecify:jspecify` 1.0.0 as a compile dependency

v1.7.1 and earlier - upstream `samdjstevens/java-totp`. See its repository for history.

---

My personal [Coding Styleguide](https://github.com/phax/meta/blob/master/CodingStyleguide.md) |
It is appreciated if you star the GitHub project if you like it.
