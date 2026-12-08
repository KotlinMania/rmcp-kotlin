// port-lint: tests handler/server/common.rs
package io.github.kotlinmania.rmcp.handler.server.common

import io.github.kotlinmania.rustlang.core.clone.clone

// Common utilities shared between tool and prompt handlers

public open class TestObject(
    public var value: Int,
) {
    public companion object
}

public open class AnotherTestObject(
    public var value: Int,
) {
    public companion object
}

public class CommonInlineTests {
    @kotlin.test.Test
    public fun testSchemaForTypeHandlesPrimitive() {
        val schema = schemaForType<Int>()
        check(schema.get("type") == json("integer"))
    }

    @kotlin.test.Test
    public fun testSchemaForTypeHandlesArray() {
        val schema = schemaForType<List<Int>>()
        check(schema.get("type") == json("array"))
        val items = schema.get("items")?.let({ v -> v.asObject() })
        check(items!!.get("type") == json("integer"))
    }

    @kotlin.test.Test
    public fun testSchemaForTypeHandlesStruct() {
        val schema = schemaForType<TestObject>()
        check(schema.get("type") == json("object"))
        val properties = schema.get("properties")?.let({ v -> v.asObject() })
        check(properties!!.containsKey("value"))
    }

    @kotlin.test.Test
    public fun testSchemaForTypeCachesPrimitiveTypes() {
        val schema1 = schemaForType<Int>()
        val schema2 = schemaForType<Int>()
        check(Arc.ptrEq(schema1, schema2))
    }

    @kotlin.test.Test
    public fun testSchemaForTypeCachesStructTypes() {
        val schema1 = schemaForType<TestObject>()
        val schema2 = schemaForType<TestObject>()
        check(Arc.ptrEq(schema1, schema2))
    }

    @kotlin.test.Test
    public fun testSchemaForTypeDifferentTypesDifferentSchemas() {
        val schema1 = schemaForType<TestObject>()
        val schema2 = schemaForType<AnotherTestObject>()
        check(!Arc.ptrEq(schema1, schema2))
    }

    @kotlin.test.Test
    public fun testSchemaForTypeArcCanBeShared() {
        val schema = schemaForType<TestObject>()
        val cloned = schema.clone()
        check(Arc.ptrEq(schema, cloned))
    }

    @kotlin.test.Test
    public fun testSchemaForOutputRejectsPrimitive() {
        val result = schemaForOutput<Int>()
        check(result.isErr())
    }

    @kotlin.test.Test
    public fun testSchemaForOutputAcceptsObject() {
        val result = schemaForOutput<TestObject>()
        check(result.isOk())
    }
}
