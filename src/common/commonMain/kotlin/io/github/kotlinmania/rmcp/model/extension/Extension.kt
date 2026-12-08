// port-lint: source model/extension.rs
package io.github.kotlinmania.rmcp.model.extension

import io.github.kotlinmania.rustlang.core.RustAny
import io.github.kotlinmania.rustlang.core.RustTypeId
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

// A container for those extra data could be carried on request or notification.
//
// This file is copied and modified from crate [http](https://github.com/hyperium/http).
//
// - Original code license: <https://github.com/hyperium/http/blob/master/LICENSE-MIT>
// - Original code: <https://github.com/hyperium/http/blob/master/src/extensions.rs>

public typealias AnyMap = MutableMap<RustTypeId, AnyClone>

// With TypeIds as keys, there's no need to hash them. They are already hashes
// themselves, coming from the compiler. The IdHasher just holds the u64 of
// the TypeId, and then returns it, instead of doing any bit fiddling.
public open class IdHasher(
    public var value: ULong,
) {
    public var field0: ULong
        get() = value
        set(v) {
            value = v
        }

    public open fun write(arg0: List<UByte>) {
        error("TypeId calls write_u64")
    }

    public open fun writeU64(id: ULong) {
        this.value = id
    }

    public open fun finish(): ULong = this.value

    public companion object
}

/**
 * A type map of protocol extensions.
 *
 * `Extensions` can be used by `Request` `Notification` and `Response` to store
 * extra data derived from the underlying protocol.
 */
public open class Extensions(
    // If extensions are never used, no need to carry around an empty HashMap.
    // That's 3 words. Instead, this is only 1 word.
    public var map: AnyMap?,
) {
    public open fun clone(): Extensions = Extensions(map)

    /**
     * Insert a type into this `Extensions`.
     *
     * If a extension of this type already existed, it will
     * be returned and replaced with the new one.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * check(ext.insert(5) == null)
     * check(ext.insert(4u.toUByte()) == null)
     * check(ext.insert(9) == 5)
     * ```
     */
    public open fun <T> insert(value: T): T? = this.map.getOrInsertWith(Box::default).insert(RustTypeId.of<T>(), value).andThen({ boxed -> boxed.intoAny().downcast().ok()?.let({ boxed1 -> boxed1 }) })

    /**
     * Get a reference to a type previously inserted on this `Extensions`.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * check(ext.get<Int>() == null)
     * ext.insert(5)
     * check(ext.get<Int>() == 5)
     * ```
     */
    public open fun <T> get(): T? = this.map?.let({ map -> map.get(RustTypeId.of<T>()) })?.let({ boxed -> boxed.asAny().downcastRef() })

    /**
     * Get a mutable reference to a type previously inserted on this `Extensions`.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * ext.insert("Hello")
     * ext.getMut<String>()!!.pushStr(" World")
     * check(ext.get<String>()!! == "Hello World")
     * ```
     */
    public open fun <T> getMut(): T? = this.map?.let({ map -> map.getMut(RustTypeId.of<T>()) })?.let({ boxed -> boxed.asAnyMut().downcastMut() })

    /**
     * Get a mutable reference to a type, inserting `value` if not already present on this
     * `Extensions`.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * ext.getOrInsert(1) += 2
     * check(ext.get<Int>()!! == 3)
     * ```
     */
    public open fun <T> getOrInsert(value: T): T = this.getOrInsertWith({ value })

    /**
     * Get a mutable reference to a type, inserting the value created by `f` if not already present
     * on this `Extensions`.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * ext.getOrInsertWith({ 1 }) += 2
     * check(ext.get<Int>()!! == 3)
     * ```
     */
    public open fun <T> getOrInsertWith(f: () -> T): T {
        val out = this.map.getOrInsertWith(Box::default).entry(RustTypeId.of<T>()).orInsertWith({ f() })
        return out.asAnyMut().downcastMut().unwrap()
    }

    /**
     * Get a mutable reference to a type, inserting the type's default value if not already present
     * on this `Extensions`.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * ext.getOrInsertDefault<Int>() += 2
     * check(ext.get<Int>()!! == 2)
     * ```
     */
    public open fun <T> getOrInsertDefault(defaultTFn: () -> T): T = this.getOrInsertWith(defaultTFn)

    /**
     * Remove a type from this `Extensions`.
     *
     * If a extension of this type existed, it will be returned.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * ext.insert(5)
     * check(ext.remove<Int>() == 5)
     * check(ext.get<Int>() == null)
     * ```
     */
    public open fun <T> remove(): T? = this.map?.let({ map -> map.remove(RustTypeId.of<T>()) })?.let({ boxed -> boxed.intoAny().downcast().ok()?.let({ boxed1 -> boxed1 }) })

    /**
     * Clear the `Extensions` of all inserted extensions.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * ext.insert(5)
     * ext.clear()
     * check(ext.get<Int>() == null)
     * ```
     */
    public open fun clear() {
        when (val matchVal = this.map) {
            null -> {}
            else -> {
                val map = matchVal
                map.clear()
            }
        }
    }

    /**
     * Check whether the extension set is empty or not.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * check(ext.isEmpty())
     * ext.insert(5)
     * check(!ext.isEmpty())
     * ```
     */
    public open fun isEmpty(): Boolean = this.map.isNoneOr({ map -> map.isEmpty() })

    /**
     * Get the number of extensions available.
     *
     * # Example
     *
     * ```kotlin
     * var ext = Extensions.new()
     * check(ext.len() == 0)
     * ext.insert(5)
     * check(ext.len() == 1)
     * ```
     */
    public open fun len(): Int = (this.map?.let({ map -> map.len() }) ?: 0)

    /**
     * Extends `self` with another `Extensions`.
     *
     * If an instance of a specific type exists in both, the one in `self` is overwritten with the
     * one from `other`.
     *
     * # Example
     *
     * ```kotlin
     * var extA = Extensions.new()
     * extA.insert(8u.toUByte())
     * extA.insert(16u.toUShort())
     * var extB = Extensions.new()
     * extB.insert(4u.toUByte())
     * extB.insert("hello")
     * extA.extend(extB)
     * check(extA.len() == 3)
     * check(extA.get<UByte>() == 4u.toUByte())
     * check(extA.get<UShort>() == 16u.toUShort())
     * check(extA.get<String>() == "hello")
     * ```
     */
    public open fun extend(other: Extensions) {
        when (val matchVal = other.map) {
            null -> {}
            else -> {
                val other1 = matchVal
                when (val matchVal1 = this.map) {
                    null -> {
                        this.map = other1
                    }
                    else -> {
                        val map = matchVal1
                        map.extend(other1)
                    }
                }
            }
        }
    }

    public open fun fmt(f: StringBuilder) {
        DebugStruct(f, "Extensions").finish()
    }

    public companion object {
        /**
         * Create an empty `Extensions`.
         */
        public fun new(): Extensions = Extensions(map = null)
    }
}

public interface AnyClone : Any {
    public fun cloneBox(): AnyClone

    public fun asAny(): RustAny

    public fun asAnyMut(): RustAny

    public fun intoAny(): RustAny
}

public fun <T> T.cloneBox(): AnyClone = this.clone()

public fun <T> T.asAny(): RustAny = this

public fun <T> T.asAnyMut(): RustAny = this

public fun <T> T.intoAny(): RustAny = this

public fun AnyClone.clone(): AnyClone = this.cloneBox()
