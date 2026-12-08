// port-lint: tests tests/test_embedded_resource_meta.rs
package io.github.kotlinmania.rmcp.testembeddedresourcemeta

import io.github.kotlinmania.rustlang.core.result.Result

public class TestEmbeddedResourceMetaTests {
    @kotlin.test.Test
    public fun serializeEmbeddedTextResourceWithMeta() {
        // Inner contents meta
        val resourceContentMeta = Meta.new()
        resourceContentMeta.insert("inner".toString(), json(2))
        // Top-level embedded resource meta
        val resourceMeta = Meta.new()
        resourceMeta.insert("top".toString(), json(1))
        val content: Content = RawContent.Resource(RawEmbeddedResource(meta = resourceMeta, resource = ResourceContents.TextResourceContents(uri = "str://example".toString(), mimeType = "text/plain".toString(), text = "hello".toString(), meta = resourceContentMeta))).noAnnotation()
        val v = toValue(content).unwrap()
        val expected = json("type", "resource", "_meta", "top", 1, "resource", "uri", "str://example", "mimeType", "text/plain", "text", "hello", "_meta", "inner", 2)
        check(v == expected)
    }

    @kotlin.test.Test
    public fun serializeEmbeddedTextResourceWithoutMetaOmitsFields() {
        val content: Content = RawContent.Resource(RawEmbeddedResource(meta = null, resource = ResourceContents.TextResourceContents(uri = "str://no-meta".toString(), mimeType = "text/plain".toString(), text = "hi".toString(), meta = null))).noAnnotation()
        val v = toValue(content).unwrap()
        check(v.get("_meta") == null)
        val inner = v.get("resource")?.let({ r -> r.asObject() })!!
        check(inner.get("_meta") == null)
    }

    @kotlin.test.Test
    public fun deserializeEmbeddedTextResourceWithMeta() {
        val raw = json("type", "resource", "_meta", "x", true, "resource", "uri", "str://from-json", "text", "ok", "_meta", "y", 42)
        val content: Content = fromValue(raw).unwrap()
        val raw1 =
            when (val matchVal = content.raw) {
                is RawContent.Resource -> {
                    val (er) = matchVal
                    er
                }
                else -> error("expected resource")
            }
        // top-level _meta
        val top = raw1.meta.asRef().expect("top-level meta missing")
        check(top.get("x")!! == json(true))
        // inner contents _meta
        when (val matchVal1 = raw1.resource) {
            is ResourceContents.TextResourceContents -> {
                val meta = matchVal1.meta
                val uri = matchVal1.uri
                val text = matchVal1.text
                check(uri == "str://from-json")
                check(text == "ok")
                val inner = meta.asRef().expect("inner meta missing")
                check(inner.get("y")!! == json(42))
            }
            else -> error("expected text resource contents")
        }
    }

    @kotlin.test.Test
    public fun serializeEmbeddedBlobResourceWithMeta() {
        val resourceContentMeta = Meta.new()
        resourceContentMeta.insert("blob_inner".toString(), json(true))
        val resourceMeta = Meta.new()
        resourceMeta.insert("blob_top".toString(), json("t"))
        val content: Content = RawContent.Resource(RawEmbeddedResource(meta = resourceMeta, resource = ResourceContents.BlobResourceContents(uri = "str://blob".toString(), mimeType = "application/octet-stream".toString(), blob = "Zm9v".toString(), meta = resourceContentMeta))).noAnnotation()
        val v = toValue(content).unwrap()
        check(v.get("_meta")!! == json("blob_top", "t"))
        val inner = v.get("resource")!!
        check(inner.get("_meta")!! == json("blob_inner", true))
    }
}
