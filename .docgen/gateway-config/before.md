### Whitelist sandbox

The `groovy` policy includes a native sandbox feature, which lets you safely run Groovy scripts. The sandbox is based on a predefined list of allowed methods, fields, constructors, and annotations.

The complete whitelist can be found here: [gravitee groovy whitelist](https://gh.gravitee.io/gravitee-io/gravitee-policy-groovy/master/src/main/resources/groovy-whitelist).

This whitelist should address the majority of possible use cases. If you have specific needs which are not satisfied by the built-in whitelist, you can extend, or even replace, the list with your own declarations. To modify the whitelist, configure the `gravitee.yml` file to specify:

* `groovy.whitelist.mode`: `append` or `replace`. This lets you append whitelisted definitions to the built-in list, or completely replace it. We recommend selecting `append` to avoid unintended behaviors.
* `groovy.whitelist.list`: This lets you declare other methods, constructors, fields, or annotations in the whitelist.
    * Start with `method` to allow a specific method (complete signature)
    * Start with `class` to allow a complete class. All methods, constructors, and fields of the class are then accessible.
    * Start with `new` to allow a specific constructor (complete signature)
    * Start with `field` to allow access to a specific field of a class
    * Start with `annotation` to allow use of a specific annotation

### Maximum content size

When a script reads the request or response content (`readContent`, or an `onRequestContentScript` / `onResponseContentScript`), the gateway loads the whole body in memory before the script runs. To cap the size of that body, set `groovy.content.maxSize` in the `gravitee.yml` file, as a number of bytes or a size with a unit (`B`, `KB`, `MB`, `GB`, multiples of 1024, for example `10MB`):

* The body is counted while it arrives, and the policy stops as soon as it exceeds the limit, without loading the rest.
* An oversized request is rejected with `413 Payload Too Large`, and an oversized response is replaced with `500 Internal Server Error`. Both use the `GROOVY_CONTENT_TOO_LARGE` error key.
* On the v4 engine (v4 APIs, and v2 APIs on the v4 emulation engine), streamed bodies (server-sent events, gRPC, `application/octet-stream` without a content length, WebSocket) are not loaded by content scripts and are not limited. In the legacy v3 execution mode, every body read by a content script is limited.
* The setting is unset by default, which leaves the body size unlimited. A value of `0` or less also means no limit.
* Any other value, such as `10mb` or `1.5MB`, is invalid: the gateway logs an error and, until the value is fixed, content scripts reject every non-empty body with the `GROOVY_CONTENT_TOO_LARGE` error, so a typo never turns the limit off silently.

A script that parses and serializes the content can allocate several copies of the body, so choose a limit well below the gateway heap.
