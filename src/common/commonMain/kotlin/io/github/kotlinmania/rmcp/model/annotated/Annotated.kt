// port-lint: source model/annotated.rs
package io.github.kotlinmania.rmcp.model.annotated

import io.github.kotlinmania.rmcp.model.Role

public open class Annotations internal constructor(
    public var audience: List<Role>?,
    public var priority: Float?,
    lastModifiedCtorArg: DateTime<Utc>?,
) {
    public var lastModified: DateTime<Utc>? = lastModifiedCtorArg
        internal set

    public open fun clone(): Annotations = Annotations(audience, priority, lastModified)

    public companion object {
        public operator fun invoke(
            audience: List<Role>?,
            priority: Float?,
            lastModified: DateTime<Utc>?,
        ): Annotations = Annotations(
            audience = audience,
            priority = priority,
            lastModifiedCtorArg = lastModified,
        )

        /**
         * Creates a new Annotations instance specifically for resources
         * optional priority, and a timestamp (defaults to now if None)
         */
        public fun forResource(priority: Float, timestamp: DateTime<Utc>): Annotations {
            check((0.0..1.0).contains(priority)) { "Priority $priority must be between 0.0 and 1.0" }
            return Annotations(priority = priority, lastModified = timestamp, audience = null)
        }
    }
}

public open class Annotated<T : AnnotateAble<T>>(
    public var raw: T,
    public var annotations: Annotations?,
) {
    public open fun clone(): Annotated<T> = Annotated(raw, annotations)

    public open fun deref(): T = this.raw

    public open fun derefMut(): T = this.raw

    public open fun removeAnnotation(): Annotations? = this.annotations.also { this.annotations = null }

    public open fun audience(): List<Role>? = this.annotations?.let({ a -> a.audience.asRef() })

    public open fun priority(): Float? = this.annotations?.let({ a -> a.priority })

    public open fun timestamp(): DateTime<Utc>? = this.annotations?.let({ a -> a.lastModified })

    public open fun withAudience(audience: List<Role>): Annotated<T> =
        when (val matchVal = this.annotations) {
            null -> {
                Annotated(raw = this.raw, annotations = Annotations(audience = audience, priority = null, lastModified = null))
            }
            else -> {
                val annotations = matchVal
                Annotated(raw = this.raw, annotations = annotations.copy(audience = audience))
            }
        }

    public open fun withPriority(priority: Float): Annotated<T> =
        when (val matchVal = this.annotations) {
            null -> {
                Annotated(raw = this.raw, annotations = Annotations(priority = priority, lastModified = null, audience = null))
            }
            else -> {
                val annotations = matchVal
                Annotated(raw = this.raw, annotations = annotations.copy(priority = priority))
            }
        }

    public open fun withTimestamp(timestamp: DateTime<Utc>): Annotated<T> =
        when (val matchVal = this.annotations) {
            null -> {
                Annotated(raw = this.raw, annotations = Annotations(lastModified = timestamp, priority = null, audience = null))
            }
            else -> {
                val annotations = matchVal
                Annotated(raw = this.raw, annotations = annotations.copy(lastModified = timestamp))
            }
        }

    public open fun withTimestampNow(): Annotated<T> = this.withTimestamp(Utc.now())

    public companion object {
        public fun <T : AnnotateAble<T>> new(raw: T, annotations: Annotations?): Annotated<T> = Annotated(raw = raw, annotations = annotations)
    }
}

public interface AnnotateAble<T> {
    public fun optionalAnnotate(annotations: Annotations?): Annotated<T> = Annotated.new(this, annotations)

    public fun annotate(annotations: Annotations): Annotated<T> = Annotated.new(this, annotations)

    public fun noAnnotation(): Annotated<T> = Annotated.new(this, null)

    public fun withAudience(audience: List<Role>): Annotated<T> = this.annotate(Annotated.default().copy(audience = audience))

    public fun withPriority(priority: Float): Annotated<T> = this.annotate(Annotated.default().copy(priority = priority))

    public fun withTimestamp(timestamp: DateTime<Utc>): Annotated<T> = this.annotate(Annotated.default().copy(lastModified = timestamp))

    public fun withTimestampNow(): Annotated<T> = this.withTimestamp(Utc.now())
}
