## [4.3.11](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.10...4.3.11) (2026-12-09)


### Bug Fixes

* **sandbox:** refine property resolution ([8bf195a](https://github.com/gravitee-io/gravitee-policy-groovy/commit/8bf195abad13b5cb6894d68ebd8314475512cbc1))
* **sandbox:** refine script class detection ([3f44471](https://github.com/gravitee-io/gravitee-policy-groovy/commit/3f44471ccdbfb65cd690633c0c9ade16bf0cd428))
* **sandbox:** refine super call resolution ([ceff1c4](https://github.com/gravitee-io/gravitee-policy-groovy/commit/ceff1c4eab868e281369f288f9e6da6ac10b6fbf))
* **sandbox:** refine typed value handling ([3f3d93b](https://github.com/gravitee-io/gravitee-policy-groovy/commit/3f3d93b84e123346df80aa8389dd46b330aff524))

## [4.3.10](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.9...4.3.10) (2026-12-04)


### Bug Fixes

* **sandbox:** support subscript access on all maps, jwt claims and xml ([1f12741](https://github.com/gravitee-io/gravitee-policy-groovy/commit/1f12741a6822f6631b754a8c4e1719d4a4bcb01d))

## [4.3.9](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.8...4.3.9) (2026-12-03)


### Bug Fixes

* **sandbox:** apply property rules to subscript access ([c6eb765](https://github.com/gravitee-io/gravitee-policy-groovy/commit/c6eb765316775e441dca75dcf00ff5b2da2f616b))
* **sandbox:** restrict asType, method closures and XmlSlurper as on 5.x ([f7368c0](https://github.com/gravitee-io/gravitee-policy-groovy/commit/f7368c09bb09e3f6dc68a7d2597cbd29f488e7ac))

## [4.3.8](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.7...4.3.8) (2026-09-04)


### Bug Fixes

* **sandbox:** intercept the typed for-each implicit cast (SECURITY-3792) ([8de8889](https://github.com/gravitee-io/gravitee-policy-groovy/commit/8de88899743d33e557ba335b18c85c7ddf8ee8e7))

## [4.3.7](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.6...4.3.7) (2026-08-12)


### Bug Fixes

* remove default value for deprecated scope field in Groovy policy schema ([1da8187](https://github.com/gravitee-io/gravitee-policy-groovy/commit/1da8187c462a2f7a59a819575689aee783cbf77d))

## [4.3.6](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.5...4.3.6) (2026-07-10)


### Reverts

* Revert "fix(groovy): limit script execution time and always run scripts off the event loop" ([c87d50b](https://github.com/gravitee-io/gravitee-policy-groovy/commit/c87d50b175f79e0e21821be6c46c17b2fa84a34d))

## [4.3.5](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.4...4.3.5) (2026-07-07)


### Bug Fixes

* declare default schema explicitly in plugin manifest ([96faea6](https://github.com/gravitee-io/gravitee-policy-groovy/commit/96faea68b0edcd1266971b8efe2da00e1c6faec0))

## [4.3.4](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.3...4.3.4) (2026-06-09)


### Bug Fixes

* **docs:** document native Kafka support in policy overview ([#128](https://github.com/gravitee-io/gravitee-policy-groovy/issues/128)) ([4ca046a](https://github.com/gravitee-io/gravitee-policy-groovy/commit/4ca046a88084bb94f2c29ed3f7ead305ca02c2bd))

## [4.3.3](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.2...4.3.3) (2026-05-20)


### Bug Fixes

* **groovy:** limit script execution time and always run scripts off the event loop ([ad10d44](https://github.com/gravitee-io/gravitee-policy-groovy/commit/ad10d440813034c250912ff8186d884e045724fe))

## [4.3.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.1...4.3.2) (2026-05-06)


### Bug Fixes

* hide overrideContent toggle for INTERACT phase in native Kafka ([#126](https://github.com/gravitee-io/gravitee-policy-groovy/issues/126)) ([82adeb1](https://github.com/gravitee-io/gravitee-policy-groovy/commit/82adeb1aa0884bafa4ae3e1c38b682c67c5169f1))

## [4.3.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.0...4.3.1) (2026-04-23)


### Bug Fixes

* support Groovy subscript header assignment on HTTP and Kafka messages ([#124](https://github.com/gravitee-io/gravitee-policy-groovy/issues/124)) ([ae2367d](https://github.com/gravitee-io/gravitee-policy-groovy/commit/ae2367d37c036597853dbb97a2ce87ab15498f7c))

# [4.3.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.2.0...4.3.0) (2026-03-17)


### Features

* add Kafka support ([#121](https://github.com/gravitee-io/gravitee-policy-groovy/issues/121)) ([f64d7e3](https://github.com/gravitee-io/gravitee-policy-groovy/commit/f64d7e30858efb5558f9bc3257ca2d3881a34135))

# [4.2.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.1.0...4.2.0) (2026-02-19)


### Features

* enable for A2A proxy ([4075422](https://github.com/gravitee-io/gravitee-policy-groovy/commit/4075422734ef219b4b85398727298373c8d25777))

# [4.1.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.0.0...4.1.0) (2025-11-14)


### Features

* enable for LLM & MCP Proxy API ([4f67dc6](https://github.com/gravitee-io/gravitee-policy-groovy/commit/4f67dc650c62760cbcee0f758fc33ae160f9e2af))

# [4.0.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/3.0.3...4.0.0) (2025-09-18)


### Features

* include cause throwable in the execution failure ([1cf1409](https://github.com/gravitee-io/gravitee-policy-groovy/commit/1cf140916aa5e69d36f2bfd4bb78013a3895728d))


### BREAKING CHANGES

* requires APIM version 4.9.0 or later

## [3.0.3](https://github.com/gravitee-io/gravitee-policy-groovy/compare/3.0.2...3.0.3) (2025-08-08)


### Bug Fixes

* **deps:** update dependency org.apache.commons:commons-lang3 to v3.18.0 [security] ([7913dc6](https://github.com/gravitee-io/gravitee-policy-groovy/commit/7913dc60a528a5b17ffa326a27ab8ebb19192986))

## [3.0.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/3.0.1...3.0.2) (2025-06-18)


### Bug Fixes

* doc gen ([24bde45](https://github.com/gravitee-io/gravitee-policy-groovy/commit/24bde452c0b94ed1fad55169d8afe1cea00b35cf))

## [3.0.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/3.0.0...3.0.1) (2025-01-15)


### Bug Fixes

* **deps:** upgrade groovy-sandbox to 1.30 ([32fba8f](https://github.com/gravitee-io/gravitee-policy-groovy/commit/32fba8f5f3cd8b89b16bb1be5b9535048eb43612))

# [3.0.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.6.3...3.0.0) (2024-12-30)


### Bug Fixes

* **deps:** bump apim version ([4eb775a](https://github.com/gravitee-io/gravitee-policy-groovy/commit/4eb775a8c3e81921e2f5ca68199902e501b3bda8))
* use latest node and apim version ([fb3706b](https://github.com/gravitee-io/gravitee-policy-groovy/commit/fb3706b1a7016f6229de992026a85362293f2cb0))
* warning messages ([5b3b334](https://github.com/gravitee-io/gravitee-policy-groovy/commit/5b3b334924b84d2dae870fefd778288d82768ba2))


### Features

* support new OpenTelemetry feature ([14ca260](https://github.com/gravitee-io/gravitee-policy-groovy/commit/14ca2604e7ad08f3340885b1f67119c43a7cf02e))


### BREAKING CHANGES

* Tracer interface is not more available through tracer-api module
* tracer and components are no longer allowed for groovy context

# [3.0.0-alpha.3](https://github.com/gravitee-io/gravitee-policy-groovy/compare/3.0.0-alpha.2...3.0.0-alpha.3) (2024-12-30)


### Bug Fixes

* **deps:** bump apim version ([4eb775a](https://github.com/gravitee-io/gravitee-policy-groovy/commit/4eb775a8c3e81921e2f5ca68199902e501b3bda8))

# [3.0.0-alpha.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/3.0.0-alpha.1...3.0.0-alpha.2) (2024-12-16)


### Bug Fixes

* warning messages ([5b3b334](https://github.com/gravitee-io/gravitee-policy-groovy/commit/5b3b334924b84d2dae870fefd778288d82768ba2))

# [3.0.0-alpha.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.6.2...3.0.0-alpha.1) (2024-11-06)


### Bug Fixes

* use latest node and apim version ([fb3706b](https://github.com/gravitee-io/gravitee-policy-groovy/commit/fb3706b1a7016f6229de992026a85362293f2cb0))


### Features

* support new OpenTelemetry feature ([14ca260](https://github.com/gravitee-io/gravitee-policy-groovy/commit/14ca2604e7ad08f3340885b1f67119c43a7cf02e))


### BREAKING CHANGES

* Tracer interface is not more available through tracer-api module
* tracer and components are no longer allowed for groovy context

## [2.6.3](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.6.2...2.6.3) (2024-12-13)


### Bug Fixes

* warning messages in logs for groovy classes ([612f554](https://github.com/gravitee-io/gravitee-policy-groovy/commit/612f5542a14fb13f100408f0c616ccf86ec9df53))

## [2.6.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.6.1...2.6.2) (2024-10-02)


### Bug Fixes

* avoid blocking eventloop when compiling ([5bccbe2](https://github.com/gravitee-io/gravitee-policy-groovy/commit/5bccbe21442b73e6936bb62f6cc5cd4bc03dfa3c))

## [2.6.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.6.0...2.6.1) (2024-08-21)


### Bug Fixes

* add missing dateutil extension ([f6ab32d](https://github.com/gravitee-io/gravitee-policy-groovy/commit/f6ab32d778088bcaf9a154318ca491de98ec2a85))
* add missing java.time classes to whitelist ([c1f7456](https://github.com/gravitee-io/gravitee-policy-groovy/commit/c1f74563a03e4d1b5137d19cb8426c46e460bbc6))

# [2.6.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.5.2...2.6.0) (2024-06-03)


### Features

* add methods for binary content of messages ([707519e](https://github.com/gravitee-io/gravitee-policy-groovy/commit/707519e220256f9d00386fec1d0525c7d37309be))

## [2.5.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.5.1...2.5.2) (2023-11-09)


### Bug Fixes

* do not write body if onRequest/Response only ([62f692c](https://github.com/gravitee-io/gravitee-policy-groovy/commit/62f692c5c685a4afaf537958fa61fef77be7c215))

## [2.5.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.5.0...2.5.1) (2023-10-05)


### Bug Fixes

* add request and response to message phases ([154db98](https://github.com/gravitee-io/gravitee-policy-groovy/commit/154db98744d3614f2f8d085ad8029b8f452afe15))

# [2.5.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.4.2...2.5.0) (2023-10-02)


### Features

* add message level support to policy ([632813e](https://github.com/gravitee-io/gravitee-policy-groovy/commit/632813e1ab7496a58fae8b3918889beac0420d31))

## [2.4.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.4.1...2.4.2) (2023-07-20)


### Bug Fixes

* update policy description ([b0e00a0](https://github.com/gravitee-io/gravitee-policy-groovy/commit/b0e00a0b44c8d7fcffb1cc6d80f55fdf1a948976))

## [2.4.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.4.0...2.4.1) (2023-06-27)


### Bug Fixes

* add policy result key to readme ([f8b6774](https://github.com/gravitee-io/gravitee-policy-groovy/commit/f8b677474eac47758946a2d5be831a0686b866fc))

# [2.4.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.3.0...2.4.0) (2023-06-27)


### Features

* allow to add response template key in policy result ([b26046e](https://github.com/gravitee-io/gravitee-policy-groovy/commit/b26046ee229cd9fe0225c90798f24f2533a047b9))

# [2.3.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.2.2...2.3.0) (2023-04-12)


### Bug Fixes

* properly return the scheme with `scheme()` and `getScheme()` methods ([2a827b9](https://github.com/gravitee-io/gravitee-policy-groovy/commit/2a827b9154664800032543429d2bfba0e4db58de))


### Features

* add a `getHost()` method so that "request.host" expression is correctly resolved ([12a3a04](https://github.com/gravitee-io/gravitee-policy-groovy/commit/12a3a04bff982fdfa0eac96d110bf59892046c86))

## [2.2.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.2.1...2.2.2) (2022-06-24)


### Bug Fixes

* whitelist gateway-api HttpHeaders ([f4bd528](https://github.com/gravitee-io/gravitee-policy-groovy/commit/f4bd5280544310548037560dcf74b12a2b29df13))

## [2.2.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.2.0...2.2.1) (2022-06-15)


### Bug Fixes

* make header accessor return an iterable instead of a string ([46774f2](https://github.com/gravitee-io/gravitee-policy-groovy/commit/46774f2b817cfe21c732aeb7cbd637af995aee48))

# [2.2.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.1.0...2.2.0) (2022-03-17)


### Bug Fixes

* resolve GStringImpl.trim() ([4ff3390](https://github.com/gravitee-io/gravitee-policy-groovy/commit/4ff3390c4b5fdaa226b27ae49eaa945854da885b))
* resolve iteration on map ([d8fd8e5](https://github.com/gravitee-io/gravitee-policy-groovy/commit/d8fd8e5f18802373663adaf4e8080a9397276dd8)), closes [gravitee-io/issues#7302](https://github.com/gravitee-io/issues/issues/7302)


### Features

* add EncodingGroovyMethods to whitelist ([2ba4f27](https://github.com/gravitee-io/gravitee-policy-groovy/commit/2ba4f27a781a5304da58d3980e1c826165dce010))

# [2.1.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/2.0.0...2.1.0) (2022-01-24)


### Features

* **headers:** Internal rework and introduce HTTP Headers API ([3a3aa33](https://github.com/gravitee-io/gravitee-policy-groovy/commit/3a3aa334cac522d354e94e77fe7f3ffb0eed1de6)), closes [gravitee-io/issues#6772](https://github.com/gravitee-io/issues/issues/6772)
* **perf:** adapt policy for new classloader system ([08c3aea](https://github.com/gravitee-io/gravitee-policy-groovy/commit/08c3aeab9b283181c84baf487f21184d2bc97f86)), closes [gravitee-io/issues#6758](https://github.com/gravitee-io/issues/issues/6758)
