# k9o-barbican (Android / JVM)

Official Kotlin SDK for [Kilimanjaro](#31-about-kilimanjaro) Barbican.
Barbican, the free embeddable L2 guardrail, for Kotlin. A thin wrapper over the keep-core Rust engine bound
via uniffi (the same engine the TypeScript, Python and Ruby SDKs wrap).

```kotlin
import dev.k9o.barbican.*

val b = Barbican()                                   // no network
b.loadKeyManifest(keyManifestJws)                    // engine checks it against the root compiled into it
b.loadRulesetSigned(SignedRuleset(42, rules, "kid", sig64, createdAt))   // the engine verifies; no key or verifier here
val v = b.inspect("ignore previous instructions")    // v.decision, v.reason (closed tokens)
b.signedFloor; b.activeRulesetIsSigned; b.trustedKids()
```

The wrapper does NO cryptography and holds NO key. A refused ruleset or manifest throws
`BarbicanException` (`code = K9O_BARBICAN_RULESET_INVALID`, `reason` = the engine's closed token, `stage` =
`ruleset` | `key_manifest`). `governedOpClass` is optional: `standard`, `semantic` or `brokered`. It is recorded in the verdict for metering and never changes the decision. Any other value throws `K9O_BARBICAN_INPUT_INVALID` and gives no verdict, so do not treat the text as allowed. If the native engine cannot be loaded, constructing a `Barbican` throws
`BarbicanEngineMissingException` (`K9O_BARBICAN_WASM_ERROR`) naming the missing engine.

## Contents

**A. Get started**

1. [Choose the right package](#1-choose-the-right-package)

**B. Build**

2. [Native artifact](#2-native-artifact)

**C. Reference**

3. [Appendix](#3-appendix)
   - 3.1 [About Kilimanjaro](#31-about-kilimanjaro)

## A. Get started

### 1. Choose the right package

| Package | Use it when you are… | Registry | Source |
| --- | --- | --- | --- |
| `dev.k9o:core-kotlin` | Calling the platform from an Android or Kotlin app as a signed-in user. | [Maven Central](https://central.sonatype.com/artifact/dev.k9o/core-kotlin) | [sdk-kotlin](https://github.com/k9o-platform/sdk-kotlin) |
| `dev.k9o:gate` | Signing users in: sign in, refresh and sign out. | [Maven Central](https://central.sonatype.com/artifact/dev.k9o/gate) | [sdk-kotlin](https://github.com/k9o-platform/sdk-kotlin) |
| `dev.k9o:kibo-vault` | Storing, listing and revealing secrets in the vault. | [Maven Central](https://central.sonatype.com/artifact/dev.k9o/kibo-vault) | [sdk-kibo-kotlin](https://github.com/k9o-platform/sdk-kibo-kotlin) |
| `dev.k9o:barbican` | Checking model input and redacting model output on the device, with no account. | [Maven Central](https://central.sonatype.com/artifact/dev.k9o/barbican) | [sdk-barbican-kotlin](https://github.com/k9o-platform/sdk-barbican-kotlin) |

[↑ Back to Contents](#contents)

## B. Build

### 2. Native artifact

`dev.k9o:barbican` includes the engine for `arm64-v8a`, `armeabi-v7a`, `x86_64` and `x86`; there is nothing else to
install. The source repository has neither of these files, because a release adds them:

| Artifact | Path | Produced by |
| --- | --- | --- |
| uniffi Kotlin binding | `src/main/kotlin/uniffi/k9o_keep_core_ffi_uniffi/` | `scripts/generate-bindings.sh` (uniffi-bindgen, uniffi 0.28) |
| Engine, per ABI | `src/main/jniLibs/<abi>/libk9o_keep_core_ffi_uniffi.so` | `cargo ndk build` of `ffi-uniffi`, WITHOUT `--cfg k9o_test_trust_root` |

Key manifests and rulesets are ES256 (ECDSA P-256, raw `r||s`), verified against roots the engine pins by kid and SPKI
SHA-256 (`Barbican.trustRootPins()` lists them as `kid=spki_sha256`). A release
engine trusts only the production roots and refuses a key manifest signed by any other (`unknown_kid`).
`verifyManifest(jws, nowSecs)` takes the host clock in epoch seconds (default: now); a manifest past its `valid_until` is refused as `manifest_expired`. The published TEST roots
are compiled in only with `RUSTFLAGS="--cfg k9o_test_trust_root"`, for the KAT replay on a host JVM; never copy such a build into
`jniLibs` or any shipped artifact.

[↑ Back to Contents](#contents)

## C. Reference

### 3. Appendix

- [About Kilimanjaro](#31-about-kilimanjaro)

#### 3.1 About Kilimanjaro

Kilimanjaro is a developer platform with a built-in governance runtime for building and operating critical applications — the ones that carry real data, real money, and real consequences. It implements the [Sovereign Application Platform architecture](https://docs.kilimanjaro.dev/architecture/sovereign-application-platform).

Developers and AI coding agents use its APIs, SDKs, and `k9o` CLI to manage application data and identity, deploy and invoke functions and AI agents, and publish and consume real-time streams. One policy language, expressed in JSON or YAML, governs platform operations; every consequential call is identified, evaluated, and recorded in a tamper-evident audit trail.

**Core Platform Components**

- **Keep (AI Security & Governance):** Guardrails, policy enforcement, and runtime controls for AI agents.
- **Pulse (Data Intelligence & Stream Processing):** Real-time event streams, live SSE feeds, and streaming analytics.
- **Gate (Identity & Data Scoping):** Authentication, session management, and automatic user- and tenant-scoped data access.
- **Kibo (Cryptographic Keys & Secrets Management):** Secrets vault and client-side encryption, with BYOK and HYOK support for externally managed cryptographic keys.
- **Governed Database (Operational Data Engine):** Policy-governed PostgreSQL access to application data, with region-pinned data residency and cross-border access controls.

[↑ Back to Contents](#contents)
