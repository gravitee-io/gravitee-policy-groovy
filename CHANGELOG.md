# [5.3.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.2.4...5.3.0) (2026-12-16)


### Features

* add AM AuthorizationDetails to whitelist ([bc56aac](https://github.com/gravitee-io/gravitee-policy-groovy/commit/bc56aac8c670a2a39c35e7bcbca690a411effcce))

## [5.2.4](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.2.3...5.2.4) (2026-12-09)


### Bug Fixes

* **sandbox:** refine property resolution ([a082d2f](https://github.com/gravitee-io/gravitee-policy-groovy/commit/a082d2fc5a8255550eafee92c208fa171f6748cc))
* **sandbox:** refine script class detection ([df7c6c0](https://github.com/gravitee-io/gravitee-policy-groovy/commit/df7c6c0c79ccb51f0a2526601df44999b7050052))
* **sandbox:** refine super call resolution ([5a39dd9](https://github.com/gravitee-io/gravitee-policy-groovy/commit/5a39dd9889e0ceaaa5fdff85f9b06a83a8db4f62))
* **sandbox:** refine typed value handling ([0fb581e](https://github.com/gravitee-io/gravitee-policy-groovy/commit/0fb581e8961a3772500a993c9c8efd49b455d980))

## [5.2.3](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.2.2...5.2.3) (2026-12-04)


### Bug Fixes

* **sandbox:** support subscript access on all maps, jwt claims and xml ([57f0fc3](https://github.com/gravitee-io/gravitee-policy-groovy/commit/57f0fc3424706ac9faedea4dce54daf0a4ac3f3f))

## [5.2.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.2.1...5.2.2) (2026-12-03)


### Bug Fixes

* **http:** bound the body that Groovy content scripts aggregate ([a04da22](https://github.com/gravitee-io/gravitee-policy-groovy/commit/a04da22693a8142c05ad6982c699f7bf660f14f2))

## [5.2.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.2.0...5.2.1) (2026-12-03)


### Bug Fixes

* **sandbox:** apply property rules to subscript access ([5fee377](https://github.com/gravitee-io/gravitee-policy-groovy/commit/5fee377bae3f763db602d481401f8b2a97c7ee7d))

# [5.2.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.1.3...5.2.0) (2026-11-19)


### Features

* **http:** write byte[] and Buffer script returns as raw bytes ([#152](https://github.com/gravitee-io/gravitee-policy-groovy/issues/152)) ([c3a20cf](https://github.com/gravitee-io/gravitee-policy-groovy/commit/c3a20cf6962b5882ba008d0faf4eea7c32736b24))

## [5.1.3](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.1.2...5.1.3) (2026-11-19)


### Bug Fixes

* **sandbox:** restrict XmlSlurper to safe members ([06f0d9f](https://github.com/gravitee-io/gravitee-policy-groovy/commit/06f0d9fed43776286002851bcef02dced3c0538a))

## [5.1.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.1.1...5.1.2) (2026-11-05)


### Bug Fixes

* **sandbox:** harden whitelist against asType and MethodClosure bypass ([dfce1e4](https://github.com/gravitee-io/gravitee-policy-groovy/commit/dfce1e45841ba62a89322ccf0bcdae085dc20be3))

## [5.1.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.1.0...5.1.1) (2026-09-04)


### Bug Fixes

* **sandbox:** intercept the typed for-each implicit cast (SECURITY-3792) ([c76bf18](https://github.com/gravitee-io/gravitee-policy-groovy/commit/c76bf18a7bf0d0b642193b573b10ad7654aaeaf2))

# [5.1.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.0.5...5.1.0) (2026-08-31)


### Bug Fixes

* **sandbox:** apply the environment given to a later initialize() ([136468f](https://github.com/gravitee-io/gravitee-policy-groovy/commit/136468ff3666092de3b2aee54bdb55069da6610e))
* **sandbox:** cache denied property lookups like denied methods ([d72859c](https://github.com/gravitee-io/gravitee-policy-groovy/commit/d72859c50d93b70d64324467e9c40ee8ff15ad93))
* **sandbox:** key the decision cache by class identity ([3b4f4d4](https://github.com/gravitee-io/gravitee-policy-groovy/commit/3b4f4d4009edfb5c22abcd9ee1192d5362f231f3))
* **sandbox:** key the whitelist by signature instead of class identity ([87483a9](https://github.com/gravitee-io/gravitee-policy-groovy/commit/87483a99ce488138af928bb26834a50e4aaad9ad))
* **sandbox:** publish the whitelist safely and stop destroying it in use ([2a22adb](https://github.com/gravitee-io/gravitee-policy-groovy/commit/2a22adb3fdd2faf1eb99b66453205480efaee064))


### Features

* **sandbox:** instrument whitelist denials for diagnosis ([d2e84ef](https://github.com/gravitee-io/gravitee-policy-groovy/commit/d2e84ef917a932723ee9474086802fd0e1367030))

## [5.0.5](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.0.4...5.0.5) (2026-08-12)


### Bug Fixes

* remove default value for deprecated scope field in Groovy policy schema ([2fb67a5](https://github.com/gravitee-io/gravitee-policy-groovy/commit/2fb67a5283715dc6ffcd3f2101d60f797b528659))

## [5.0.4](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.0.3...5.0.4) (2026-07-13)


### Bug Fixes

* **groovy:** reintroduce script execution timeout with interface-safe default ([17e9f3d](https://github.com/gravitee-io/gravitee-policy-groovy/commit/17e9f3d8007fd94314efd79f58b4051e07a91b5f))

## [5.0.3](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.0.2...5.0.3) (2026-07-10)


### Reverts

* Revert "fix(groovy): limit script execution time and always run scripts off the event loop" ([50ae720](https://github.com/gravitee-io/gravitee-policy-groovy/commit/50ae720699cdb026c865f3fea4753712f351ce72))

## [5.0.2](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.0.1...5.0.2) (2026-07-07)


### Bug Fixes

* declare default schema explicitly in plugin manifest ([3b62772](https://github.com/gravitee-io/gravitee-policy-groovy/commit/3b62772e2972556a3537c2ce84b3b3ca27722b94))

## [5.0.1](https://github.com/gravitee-io/gravitee-policy-groovy/compare/5.0.0...5.0.1) (2026-06-26)


### Bug Fixes

* adapt whitelist for groovy 4 ([c779d30](https://github.com/gravitee-io/gravitee-policy-groovy/commit/c779d30a1794f38852d1cc6cd54d3a4244897009))
* exclude groovy2 from the dependencies ([c3ebdf3](https://github.com/gravitee-io/gravitee-policy-groovy/commit/c3ebdf3c0256f31bb54ad0f91d7f7b49cd754434))
* relay on PropertyExpression constructor to avoid NoSuchMethod exception ([a3f095e](https://github.com/gravitee-io/gravitee-policy-groovy/commit/a3f095e7292e3fc08e24ceceae3a8059eb9389e7))

# [5.0.0](https://github.com/gravitee-io/gravitee-policy-groovy/compare/4.3.4...5.0.0) (2026-06-24)


### Features

* upgrade to Groovy 4 to support Java 25 ([c5f86ef](https://github.com/gravitee-io/gravitee-policy-groovy/commit/c5f86ef085184ea4ca9ee40abad2da5d299965b5))


### BREAKING CHANGES

* Groovy 4 is required (enables Java 25 support).

Also includes the sandbox super-call fix (onSuperCall now dispatches via
senderType, since Groovy 4 made the super-call meta method index strict and
groovy-sandbox failed to resolve inherited methods) and the XmlSlurper package
move (groovy.util -> groovy.xml).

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
