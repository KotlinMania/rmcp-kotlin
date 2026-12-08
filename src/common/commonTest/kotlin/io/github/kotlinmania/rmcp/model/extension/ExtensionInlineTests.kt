// port-lint: tests model/extension.rs
package io.github.kotlinmania.rmcp.model.extension

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.RustMutableReference
import io.github.kotlinmania.rustlang.core.mem.allocateNativeCell

// A container for those extra data could be carried on request or notification.
//
// This file is copied and modified from crate [http](https://github.com/hyperium/http).
//
// - Original code license: <https://github.com/hyperium/http/blob/master/LICENSE-MIT>
// - Original code: <https://github.com/hyperium/http/blob/master/src/extensions.rs>

public class ExtensionInlineTests {
    @kotlin.test.Test
    public fun testExtensions() {
        open class MyType(
            public var value: Int,
        ) {
            public var field0: Int
                get() = value
                set(v) {
                    value = v
                }

            public open fun clone(): MyType = MyType(value)
        }
        val extensions = Extensions.new()
        extensions.insert(5)
        extensions.insert(MyType(10))
        check(extensions.get() == 5)
        check(extensions.getMut() == RustMutableReference(allocateNativeCell(5, PrimitiveLayouts.I32), PrimitiveLayouts.I32))
        val ext2 = extensions.clone()
        check(extensions.remove<Int>() == 5)
        check(extensions.get<Int>() == null)
        // clone still has it
        check(ext2.get() == 5)
        check(ext2.get() == MyType(10))
        check(extensions.get<Boolean>() == null)
        check(extensions.get() == MyType(10))
    }
}
