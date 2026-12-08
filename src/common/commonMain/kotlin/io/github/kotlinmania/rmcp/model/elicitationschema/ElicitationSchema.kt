// port-lint: source model/elicitation_schema.rs
package io.github.kotlinmania.rmcp.model.elicitationschema

import io.github.kotlinmania.rmcp.model.JsonObject
import io.github.kotlinmania.rmcp.schemars.generate.SchemaSettings
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.cmp.max
import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

// Type-safe schema definitions for MCP elicitation requests.
//
// This module provides strongly-typed schema definitions for elicitation requests
// that comply with the MCP 2025-06-18 specification. Elicitation schemas must be
// objects with primitive-typed properties.
//
// # Example
//
// ```kotlin
// import rmcp.model.*
//
// val schema = ElicitationSchema.builder().requiredEmail("email").requiredInteger("age", 0, 150).optionalBool("newsletter", false).build()
// ```

// =============================================================================
// PRIMITIVE SCHEMA DEFINITIONS
// =============================================================================

/**
 * Primitive schema definition for elicitation properties.
 *
 * According to MCP 2025-06-18 specification, elicitation schemas must have
 * properties of primitive types only (string, number, integer, boolean, enum).
 *
 * Note: Put Enum as the first variant to avoid ambiguity during deserialization.
 * This is due to the fact that EnumSchema can contain StringSchema internally and serde
 * uses first match wins strategy when deserializing untagged enums.
 */
public sealed class PrimitiveSchema {
    /**
     * Enum property (explicit enum schema)
     */
    public data class Enum(public var value: EnumSchema) : PrimitiveSchema()
    /**
     * String property (with optional enum constraint)
     */
    public data class String(public var value: StringSchema) : PrimitiveSchema()
    /**
     * Number property (with optional enum constraint)
     */
    public data class Number(public var value: NumberSchema) : PrimitiveSchema()
    /**
     * Integer property (with optional enum constraint)
     */
    public data class Integer(public var value: IntegerSchema) : PrimitiveSchema()
    /**
     * Boolean property
     */
    public data class Boolean(public var value: BooleanSchema) : PrimitiveSchema()

    public fun rustEquals(other: PrimitiveSchema): Boolean = this == other
}

// =============================================================================
// STRING SCHEMA
// =============================================================================

/**
 * String format types allowed by the MCP specification.
 */
public sealed class StringFormat {
    /**
     * Email address format
     */
    public data object Email : StringFormat()
    /**
     * URI format
     */
    public data object Uri : StringFormat()
    /**
     * Date format (YYYY-MM-DD)
     */
    public data object Date : StringFormat()
    /**
     * Date-time format (ISO 8601)
     */
    public data object DateTime : StringFormat()

    public fun rustEquals(other: StringFormat): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Email -> 0
        Uri -> 1
        Date -> 2
        DateTime -> 3
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()
}

/**
 * Schema definition for string properties.
 *
 * Compliant with MCP 2025-06-18 specification for elicitation schemas.
 * Supports only the fields allowed by the MCP spec:
 * - format limited to: "email", "uri", "date", "date-time"
 */
public open class StringSchema(
    /**
     * Type discriminator
     */
    public var type: StringTypeConst,
    /**
     * Optional title for the schema
     */
    public var title: String?,
    /**
     * Human-readable description
     */
    public var description: String?,
    /**
     * Minimum string length
     */
    public var minLength: UInt?,
    /**
     * Maximum string length
     */
    public var maxLength: UInt?,
    /**
     * String format - limited to: "email", "uri", "date", "date-time"
     */
    public var format: StringFormat?,
) {
    public open fun clone(): StringSchema = StringSchema(type, title, description, minLength, maxLength, format)

    /**
     * Set title
     */
    public open fun title(title: Any): StringSchema {
        this.title = title.into()
        return this
    }

    /**
     * Set description
     */
    public open fun description(description: Any): StringSchema {
        this.description = description.into()
        return this
    }

    /**
     * Set minimum and maximum length
     */
    public open fun withLength(min: UInt, max: UInt): Result<StringSchema, String> {
        if (min > max) {
            return Result.Err<StringSchema, String>("min_length must be <= max_length")
        }
        this.minLength = min
        this.maxLength = max
        return Result.Ok<StringSchema, String>(this)
    }

    /**
     * Set minimum and maximum length (panics on invalid input)
     */
    public open fun length(min: UInt, max: UInt): StringSchema {
        check(min <= max) { "min_length must be <= max_length" }
        this.minLength = min
        this.maxLength = max
        return this
    }

    /**
     * Set minimum length
     */
    public open fun minLength(min: UInt): StringSchema {
        this.minLength = min
        return this
    }

    /**
     * Set maximum length
     */
    public open fun maxLength(max: UInt): StringSchema {
        this.maxLength = max
        return this
    }

    /**
     * Set format (limited to: "email", "uri", "date", "date-time")
     */
    public open fun format(format: StringFormat): StringSchema {
        this.format = format
        return this
    }

    public companion object {
        public fun default(): StringSchema = StringSchema(type = StringTypeConst, title = null, description = null, minLength = null, maxLength = null, format = null)

        /**
         * Create a new string schema
         */
        public fun new(): StringSchema = StringSchema.default()

        /**
         * Create an email string schema
         */
        public fun email(): StringSchema = StringSchema.default().copy(format = StringFormat.Email)

        /**
         * Create a URI string schema
         */
        public fun uri(): StringSchema = StringSchema.default().copy(format = StringFormat.Uri)

        /**
         * Create a date string schema
         */
        public fun date(): StringSchema = StringSchema.default().copy(format = StringFormat.Date)

        /**
         * Create a date-time string schema
         */
        public fun dateTime(): StringSchema = StringSchema.default().copy(format = StringFormat.DateTime)
    }
}

// =============================================================================
// NUMBER SCHEMA
// =============================================================================

/**
 * Schema definition for number properties (floating-point).
 *
 * Compliant with MCP 2025-06-18 specification for elicitation schemas.
 * Supports only the fields allowed by the MCP spec.
 */
public open class NumberSchema(
    /**
     * Type discriminator
     */
    public var type: NumberTypeConst,
    /**
     * Optional title for the schema
     */
    public var title: String?,
    /**
     * Human-readable description
     */
    public var description: String?,
    /**
     * Minimum value (inclusive)
     */
    public var minimum: Double?,
    /**
     * Maximum value (inclusive)
     */
    public var maximum: Double?,
) {
    public open fun clone(): NumberSchema = NumberSchema(type, title, description, minimum, maximum)

    /**
     * Set minimum and maximum (inclusive)
     */
    public open fun withRange(min: Double, max: Double): Result<NumberSchema, String> {
        if (min > max) {
            return Result.Err<NumberSchema, String>("minimum must be <= maximum")
        }
        this.minimum = min
        this.maximum = max
        return Result.Ok<NumberSchema, String>(this)
    }

    /**
     * Set minimum and maximum (panics on invalid input)
     */
    public open fun range(min: Double, max: Double): NumberSchema {
        check(min <= max) { "minimum must be <= maximum" }
        this.minimum = min
        this.maximum = max
        return this
    }

    /**
     * Set minimum (inclusive)
     */
    public open fun minimum(min: Double): NumberSchema {
        this.minimum = min
        return this
    }

    /**
     * Set maximum (inclusive)
     */
    public open fun maximum(max: Double): NumberSchema {
        this.maximum = max
        return this
    }

    /**
     * Set title
     */
    public open fun title(title: Any): NumberSchema {
        this.title = title.into()
        return this
    }

    /**
     * Set description
     */
    public open fun description(description: Any): NumberSchema {
        this.description = description.into()
        return this
    }

    public companion object {
        public fun default(): NumberSchema = NumberSchema(type = NumberTypeConst, title = null, description = null, minimum = null, maximum = null)

        /**
         * Create a new number schema
         */
        public fun new(): NumberSchema = NumberSchema.default()
    }
}

// =============================================================================
// INTEGER SCHEMA
// =============================================================================

/**
 * Schema definition for integer properties.
 *
 * Compliant with MCP 2025-06-18 specification for elicitation schemas.
 * Supports only the fields allowed by the MCP spec.
 */
public open class IntegerSchema(
    /**
     * Type discriminator
     */
    public var type: IntegerTypeConst,
    /**
     * Optional title for the schema
     */
    public var title: String?,
    /**
     * Human-readable description
     */
    public var description: String?,
    /**
     * Minimum value (inclusive)
     */
    public var minimum: Long?,
    /**
     * Maximum value (inclusive)
     */
    public var maximum: Long?,
) {
    public open fun clone(): IntegerSchema = IntegerSchema(type, title, description, minimum, maximum)

    /**
     * Set minimum and maximum (inclusive)
     */
    public open fun withRange(min: Long, max: Long): Result<IntegerSchema, String> {
        if (min > max) {
            return Result.Err<IntegerSchema, String>("minimum must be <= maximum")
        }
        this.minimum = min
        this.maximum = max
        return Result.Ok<IntegerSchema, String>(this)
    }

    /**
     * Set minimum and maximum (panics on invalid input)
     */
    public open fun range(min: Long, max: Long): IntegerSchema {
        check(min <= max) { "minimum must be <= maximum" }
        this.minimum = min
        this.maximum = max
        return this
    }

    /**
     * Set minimum (inclusive)
     */
    public open fun minimum(min: Long): IntegerSchema {
        this.minimum = min
        return this
    }

    /**
     * Set maximum (inclusive)
     */
    public open fun maximum(max: Long): IntegerSchema {
        this.maximum = max
        return this
    }

    /**
     * Set title
     */
    public open fun title(title: Any): IntegerSchema {
        this.title = title.into()
        return this
    }

    /**
     * Set description
     */
    public open fun description(description: Any): IntegerSchema {
        this.description = description.into()
        return this
    }

    public companion object {
        public fun default(): IntegerSchema = IntegerSchema(type = IntegerTypeConst, title = null, description = null, minimum = null, maximum = null)

        /**
         * Create a new integer schema
         */
        public fun new(): IntegerSchema = IntegerSchema.default()
    }
}

// =============================================================================
// BOOLEAN SCHEMA
// =============================================================================

/**
 * Schema definition for boolean properties.
 */
public open class BooleanSchema(
    /**
     * Type discriminator
     */
    public var type: BooleanTypeConst,
    /**
     * Optional title for the schema
     */
    public var title: String?,
    /**
     * Human-readable description
     */
    public var description: String?,
    /**
     * Default value
     */
    public var default: Boolean?,
) {
    public open fun clone(): BooleanSchema = BooleanSchema(type, title, description, default)

    /**
     * Set title
     */
    public open fun title(title: Any): BooleanSchema {
        this.title = title.into()
        return this
    }

    /**
     * Set description
     */
    public open fun description(description: Any): BooleanSchema {
        this.description = description.into()
        return this
    }

    /**
     * Set default value
     */
    public open fun withDefault(default: Boolean): BooleanSchema {
        this.default = default
        return this
    }

    public companion object {
        public fun default(): BooleanSchema = BooleanSchema(type = BooleanTypeConst, title = null, description = null, default = null)

        /**
         * Create a new boolean schema
         */
        public fun new(): BooleanSchema = BooleanSchema.default()
    }
}

// =============================================================================
// ENUM SCHEMA
// =============================================================================

/**
 * Schema definition for enum properties.
 *
 * Represent single entry for titled item
 */
public open class ConstTitle(
    public var const: String,
    public var title: String,
) {
    public open fun clone(): ConstTitle = ConstTitle(const, title)

    public companion object
}

/**
 * Legacy enum schema, keep for backward compatibility
 */
public open class LegacyEnumSchema(
    public var type: StringTypeConst,
    public var title: String?,
    public var description: String?,
    public var enumVal: List<String>,
    public var enumNames: List<String>?,
) {
    public open fun clone(): LegacyEnumSchema = LegacyEnumSchema(type, title, description, enumVal, enumNames)

    public companion object
}

/**
 * Untitled single-select
 */
public open class UntitledSingleSelectEnumSchema(
    public var type: StringTypeConst,
    public var title: String?,
    public var description: String?,
    public var enumVal: List<String>,
    public var default: String?,
) {
    public open fun clone(): UntitledSingleSelectEnumSchema = UntitledSingleSelectEnumSchema(type, title, description, enumVal, default)

    public companion object
}

/**
 * Titled single-select
 */
public open class TitledSingleSelectEnumSchema(
    public var type: StringTypeConst,
    public var title: String?,
    public var description: String?,
    public var oneOf: List<ConstTitle>,
    public var default: String?,
) {
    public open fun clone(): TitledSingleSelectEnumSchema = TitledSingleSelectEnumSchema(type, title, description, oneOf, default)

    public companion object
}

/**
 * Combined single-select
 */
public sealed class SingleSelectEnumSchema {
    public data class Untitled(public var value: UntitledSingleSelectEnumSchema) : SingleSelectEnumSchema()
    public data class Titled(public var value: TitledSingleSelectEnumSchema) : SingleSelectEnumSchema()

    public fun rustEquals(other: SingleSelectEnumSchema): Boolean = this == other
}

/**
 * Items for untitled multi-select options
 */
public open class UntitledItems(
    public var type: StringTypeConst,
    public var enumVal: List<String>,
) {
    public open fun clone(): UntitledItems = UntitledItems(type, enumVal)

    public companion object
}

/**
 * Items for titled multi-select options
 */
public open class TitledItems(
    // MCP spec requires "anyOf" for multi-select enums (allows any combination)
    // Alias "oneOf" for compatibility with schemars
    public var anyOf: List<ConstTitle>,
) {
    public open fun clone(): TitledItems = TitledItems(anyOf)

    public companion object
}

/**
 * Multi-select untitled options
 */
public open class UntitledMultiSelectEnumSchema(
    public var type: ArrayTypeConst,
    public var title: String?,
    public var description: String?,
    public var minItems: ULong?,
    public var maxItems: ULong?,
    public var items: UntitledItems,
    public var default: List<String>?,
) {
    public open fun clone(): UntitledMultiSelectEnumSchema = UntitledMultiSelectEnumSchema(type, title, description, minItems, maxItems, items, default)

    public companion object
}

/**
 * Multi-select titled options
 */
public open class TitledMultiSelectEnumSchema(
    public var type: ArrayTypeConst,
    public var title: String?,
    public var description: String?,
    public var minItems: ULong?,
    public var maxItems: ULong?,
    public var items: TitledItems,
    public var default: List<String>?,
) {
    public open fun clone(): TitledMultiSelectEnumSchema = TitledMultiSelectEnumSchema(type, title, description, minItems, maxItems, items, default)

    public companion object
}

/**
 * Multi-select enum options
 */
public sealed class MultiSelectEnumSchema {
    public data class Untitled(public var value: UntitledMultiSelectEnumSchema) : MultiSelectEnumSchema()
    public data class Titled(public var value: TitledMultiSelectEnumSchema) : MultiSelectEnumSchema()

    public fun rustEquals(other: MultiSelectEnumSchema): Boolean = this == other
}

/**
 * Compliant with MCP 2025-06-18 specification for elicitation schemas.
 * Enums must have string type for values and can optionally include human-readable names.
 *
 * # Example
 *
 * ```kotlin
 * import rmcp.model.*
 *
 * val enumSchema = EnumSchema.builder(mutableListOf("US".toString(), "UK".toString())).multiselect().minItems(1uL).expect("Min items should be correct value").maxItems(4uL).expect("Max items should be correct value").description("Country code").build()
 * ```
 */
public sealed class EnumSchema {
    public data class Single(public var value: SingleSelectEnumSchema) : EnumSchema()
    public data class Multi(public var value: MultiSelectEnumSchema) : EnumSchema()
    public data class Legacy(public var value: LegacyEnumSchema) : EnumSchema()

    public fun rustEquals(other: EnumSchema): Boolean = this == other

    public companion object {
        /**
         * Creates a new `EnumSchemaBuilder` with the given enum values.
         *
         * This convenience method allows you to construct an enum schema by specifying
         * the possible string values for the enum. Use the returned builder to further
         * configure the schema before building it.
         *
         * # Arguments
         *
         * * `values` - A vector of strings representing the allowed enum values.
         *
         * # Example
         *
         * ```kotlin
         * import rmcp.model.*
         *
         * val enumSchema = EnumSchema.builder(mutableListOf("A".toString(), "B".toString())).withDefault("A").expect("Default value should be valid").enumTitles(mutableListOf("Option A".toString(), "Option B".toString())).expect("Number of titles should match number of values").build()
         * ```
         */
        public fun builder(values: List<String>): EnumSchemaBuilder<SingleSelect> = EnumSchemaBuilder.new(values)
    }
}

/**
 * Marker type for single-select enum builder
 */
public open class SingleSelect {
    public companion object
}

/**
 * Marker type for multi-select enum builder
 */
public open class MultiSelect {
    public companion object
}

/**
 * Builder for EnumSchema
 * Allows to create various enum schema types (single/multi select, titled/untitled)
 * with validation of provided parameters
 *
 * # Example
 * ```kotlin
 * import rmcp.model.*
 *
 * val enumSchema = EnumSchema.builder(mutableListOf("Red".toString(), "Green".toString(), "Blue".toString())).multiselect().enumTitles(mutableListOf("Red Color".toString(), "Green Color".toString(), "Blue Color".toString())).expect("Number of titles should match number of values").minItems(1uL).expect("Min items should be correct value").maxItems(3uL).expect("Max items should be correct value").description("Select your favorite colors").build()
 * ```
 */
public open class EnumSchemaBuilder<T>(
    /**
     * Enum values
     */
    public var enumValues: List<String>,
    /**
     * If true generate Titled EnumSchema, UnTitled otherwise
     */
    public var titled: Boolean,
    /**
     * Title of EnumSchema
     */
    public var title: String?,
    /**
     * Description of EnumSchema
     */
    public var description: String?,
    /**
     * Titles of given enum values
     */
    public var enumTitles: List<String>,
    /**
     * Minimum number of items to choose for MultiSelect
     */
    public var minItems: ULong?,
    /**
     * Maximum number of items to choose for MultiSelect
     */
    public var maxItems: ULong?,
    /**
     * Default values for enum
     */
    public var default: List<String>,
    public var selectType: Unit,
) {
    /**
     * Common enum schema builder methods
     */
    /**
     * Set title of enum schema
     */
    public open fun title(value: Any): EnumSchemaBuilder<T> {
        this.title = value.into()
        return this
    }

    /**
     * Set description of enum schema
     */
    public open fun description(value: Any): EnumSchemaBuilder<T> {
        this.description = value.into()
        return this
    }

    /**
     * Set enum as untitled
     * Clears any previously set titles
     */
    public open fun untitled(): EnumSchemaBuilder<T> {
        this.enumTitles = mutableListOf()
        this.titled = false
        return this
    }

    /**
     * Set titles to enum values. Also, implicitly set this enum schema as titled
     */
    public open fun enumTitles(titles: List<String>): Result<EnumSchemaBuilder<T>, String> {
        if (titles.size != this.enumValues.size) {
            return Result.Err<EnumSchemaBuilder<T>, String>("Provided number of titles do not match number of values: expected ${this.enumValues.size}, but got ${titles.size}")
        }
        this.titled = true
        this.enumTitles = titles
        return Result.Ok<EnumSchemaBuilder<T>, String>(this)
    }

    public companion object
}

/**
 * Default implementation for single-select enum builder
 */
public fun defaultEnumSchemaBuilderSingleSelect(): EnumSchemaBuilder<SingleSelect> = EnumSchemaBuilder(title = null, description = null, titled = false, enumTitles = mutableListOf(), enumValues = mutableListOf(), minItems = null, maxItems = null, default = mutableListOf(), selectType = Unit)

/**
 * Enum selection builder for single-select enums
 */
public fun EnumSchemaBuilder.Companion.new(values: List<String>): EnumSchemaBuilder<SingleSelect> = EnumSchemaBuilder.default().copy(enumValues = values)

/**
 * Transition to multi-select enum builder.
 *
 * Clears any previously set default values and resets min/max items.
 * After this transition, you can use `minItems()`, `maxItems()`, and
 * `withDefault()` for multi-select semantics.
 */
public fun EnumSchemaBuilder<SingleSelect>.multiselect(): EnumSchemaBuilder<MultiSelect> = EnumSchemaBuilder(enumValues = this.enumValues, titled = this.titled, title = this.title, description = this.description, enumTitles = this.enumTitles, minItems = null, maxItems = null, default = mutableListOf(), selectType = Unit)

/**
 * Set default value
 */
public fun EnumSchemaBuilder<SingleSelect>.withDefault(defaultValue: Any): Result<EnumSchemaBuilder<SingleSelect>, String> {
    val value: String = defaultValue.into()
    if (!this.enumValues.contains(value)) {
        return Result.Err<EnumSchemaBuilder<SingleSelect>, String>("Provided default value is not in enum values".toString())
    }
    this.default = mutableListOf(value)
    return Result.Ok<EnumSchemaBuilder<SingleSelect>, String>(this)
}

/**
 * Build enum schema
 */
public fun EnumSchemaBuilder<SingleSelect>.build(): EnumSchema =
    when (this.titled) {
        false -> EnumSchema.Single(SingleSelectEnumSchema.Untitled(UntitledSingleSelectEnumSchema(type = StringTypeConst, title = this.title, description = this.description, enumVal = this.enumValues, default = this.default.removeLastOrNull())))
        true -> EnumSchema.Single(SingleSelectEnumSchema.Titled(TitledSingleSelectEnumSchema(type = StringTypeConst, title = this.title, description = this.description, oneOf = (this.enumTitles.zip(this.enumValues)).map({ (title, const) -> ConstTitle(const = const, title = title) }).toMutableList(), default = this.default.removeLastOrNull())))
    }

/**
 * Enum selection builder for multi-select enums
 */
/**
 * Set enum as single-select
 * If it was multi-select, clear default values
 */
public fun EnumSchemaBuilder<MultiSelect>.singleSelect(): EnumSchemaBuilder<SingleSelect> = EnumSchemaBuilder(enumValues = this.enumValues, titled = this.titled, title = this.title, description = this.description, enumTitles = this.enumTitles, minItems = null, maxItems = null, default = mutableListOf(), selectType = Unit)

/**
 * Set default values
 */
public fun EnumSchemaBuilder<MultiSelect>.withDefault(defaultValues: List<String>): Result<EnumSchemaBuilder<MultiSelect>, String> {
    for (value in defaultValues) {
        if (!this.enumValues.contains(value)) {
            return Result.Err<EnumSchemaBuilder<MultiSelect>, String>("One of the provided default values is not in enum values".toString())
        }
    }
    when (val matchVal = this.minItems) {
        null -> {}
        else -> {
            val min = matchVal
            if ((defaultValues.size.toULong()) < min) {
                return Result.Err<EnumSchemaBuilder<MultiSelect>, String>("Number of provided default values is less than min_items".toString())
            }
        }
    }
    when (val matchVal1 = this.maxItems) {
        null -> {}
        else -> {
            val max = matchVal1
            if ((defaultValues.size.toULong()) > max) {
                return Result.Err<EnumSchemaBuilder<MultiSelect>, String>("Number of provided default values is greater than max_items".toString())
            }
        }
    }
    this.default = defaultValues
    return Result.Ok<EnumSchemaBuilder<MultiSelect>, String>(this)
}

/**
 * Set minimal number of items for multi-select enum options
 */
public fun EnumSchemaBuilder<MultiSelect>.minItems(value: ULong): Result<EnumSchemaBuilder<MultiSelect>, String> {
    if (this.maxItems != null && value > max) {
        return Result.Err<EnumSchemaBuilder<MultiSelect>, String>("Provided value is greater than max_items".toString())
    }
    this.minItems = value
    return Result.Ok<EnumSchemaBuilder<MultiSelect>, String>(this)
}

/**
 * Set maximal number of items for multi-select enum options
 */
public fun EnumSchemaBuilder<MultiSelect>.maxItems(value: ULong): Result<EnumSchemaBuilder<MultiSelect>, String> {
    if (this.minItems != null && value < min) {
        return Result.Err<EnumSchemaBuilder<MultiSelect>, String>("Provided value is less than min_items".toString())
    }
    this.maxItems = value
    return Result.Ok<EnumSchemaBuilder<MultiSelect>, String>(this)
}

// =============================================================================
// ELICITATION SCHEMA
// =============================================================================

/**
 * Type-safe elicitation schema for requesting structured user input.
 *
 * This enforces the MCP 2025-06-18 specification that elicitation schemas
 * must be objects with primitive-typed properties.
 *
 * # Example
 *
 * ```kotlin
 * import rmcp.model.*
 *
 * val schema = ElicitationSchema.builder().requiredEmail("email").requiredInteger("age", 0, 150).optionalBool("newsletter", false).build()
 * ```
 */
public open class ElicitationSchema(
    /**
     * Always "object" for elicitation schemas
     */
    public var type: ObjectTypeConst,
    /**
     * Optional title for the schema
     */
    public var title: String?,
    /**
     * Property definitions (must be primitive types)
     */
    public var properties: MutableMap<String, PrimitiveSchema>,
    /**
     * List of required property names
     */
    public var required: List<String>?,
    /**
     * Optional description of what this schema represents
     */
    public var description: String?,
) {
    public open fun clone(): ElicitationSchema = ElicitationSchema(type, title, properties, required, description)

    /**
     * Set the required fields
     */
    public open fun withRequired(required: List<String>): ElicitationSchema {
        this.required = required
        return this
    }

    /**
     * Set the title
     */
    public open fun withTitle(title: Any): ElicitationSchema {
        this.title = title.into()
        return this
    }

    /**
     * Set the description
     */
    public open fun withDescription(description: Any): ElicitationSchema {
        this.description = description.into()
        return this
    }

    public companion object {
        /**
         * Create a new elicitation schema with the given properties
         */
        public fun new(properties: MutableMap<String, PrimitiveSchema>): ElicitationSchema = ElicitationSchema(type = ObjectTypeConst, title = null, properties = properties, required = null, description = null)

        /**
         * Convert from a JSON Schema object (typically generated by schemars)
         *
         * This allows converting from JsonObject to ElicitationSchema, which is useful
         * when working with automatically generated schemas from types.
         *
         * # Example
         *
         * ```rust,ignore
         * use rmcp.model::*;
         *
         * let jsonSchema = schemaForType::<MyType>();
         * let elicitationSchema = ElicitationSchema.fromJsonSchema(jsonSchema)?;
         * ```
         *
         * # Errors
         *
         * Returns a [serdeJson.Error] if the JSON object cannot be deserialized
         * into a valid ElicitationSchema.
         */
        public fun fromJsonSchema(schema: JsonObject): Result<ElicitationSchema, Error> = fromValue(Value.Object(schema))

        /**
         * Generate an ElicitationSchema from a Rust type that implements JsonSchema
         *
         * This is a convenience method that combines schema generation and conversion.
         * It uses the same schema generation settings as the rest of the MCP SDK.
         *
         * # Example
         *
         * ```rust,ignore
         * use rmcp.model::*;
         * use schemars.JsonSchema;
         * use serde::{Deserialize, Serialize};
         *
         * @derive(JsonSchema, Serialize, Deserialize)
         * struct UserInput {
         *     name: String,
         *     age: u32,
         * }
         *
         * let schema = ElicitationSchema.fromType::<UserInput>()?;
         * ```
         *
         * # Errors
         *
         * Returns a [serdeJson.Error] if the generated schema cannot be converted
         * to a valid ElicitationSchema.
         */
        public fun <T> fromType(): Result<ElicitationSchema, Error> where T : JsonSchema {
            val settings = SchemaSettings.draft07()
            settings.transforms = mutableListOf(AddNullable.default())
            val generator = settings.intoGenerator()
            val schema = generator.intoRootSchemaFor<T>()
            val obj = toValue(schema).expect("failed to serialize schema")
            return when (obj) {
                is Value.Object -> {
                    val (obj1) = obj
                    ElicitationSchema.fromJsonSchema(obj1)
                }
                else -> error("Schema serialization produced non-object value: expected JSON object but got $obj")
            }
        }

        /**
         * Create a builder for constructing elicitation schemas fluently
         */
        public fun builder(): ElicitationSchemaBuilder = ElicitationSchemaBuilder.new()
    }
}

// =============================================================================
// BUILDER
// =============================================================================

/**
 * Fluent builder for constructing elicitation schemas.
 *
 * # Example
 *
 * ```kotlin
 * import rmcp.model.*
 *
 * val schema = ElicitationSchema.builder().requiredEmail("email").requiredInteger("age", 0, 150).optionalBool("newsletter", false).description("User registration").build()
 * ```
 */
public open class ElicitationSchemaBuilder(
    public var properties: MutableMap<String, PrimitiveSchema>,
    public var required: List<String>,
    public var title: String?,
    public var description: String?,
) {
    /**
     * Add a property to the schema
     */
    public open fun property(name: Any, schema: PrimitiveSchema): ElicitationSchemaBuilder {
        this.properties.put(name.into(), schema)
        return this
    }

    /**
     * Add a required property to the schema
     */
    public open fun requiredProperty(name: Any, schema: PrimitiveSchema): ElicitationSchemaBuilder {
        val nameStr = name.into()
        this.required.add(nameStr.clone())
        this.properties.put(nameStr, schema)
        return this
    }

    // ===========================================================================
    // TYPED PROPERTY METHODS - Cleaner API without PrimitiveSchema wrapper
    // ===========================================================================

    /**
     * Add a string property with custom builder (required)
     */
    public open fun stringProperty(name: Any, f: (StringSchema) -> StringSchema): ElicitationSchemaBuilder {
        this.properties.put(name.into(), PrimitiveSchema.String(f(StringSchema.new())))
        return this
    }

    /**
     * Add a required string property with custom builder
     */
    public open fun requiredStringProperty(name: Any, f: (StringSchema) -> StringSchema): ElicitationSchemaBuilder {
        val nameStr = name.into()
        this.required.add(nameStr.clone())
        this.properties.put(nameStr, PrimitiveSchema.String(f(StringSchema.new())))
        return this
    }

    /**
     * Add a number property with custom builder
     */
    public open fun numberProperty(name: Any, f: (NumberSchema) -> NumberSchema): ElicitationSchemaBuilder {
        this.properties.put(name.into(), PrimitiveSchema.Number(f(NumberSchema.new())))
        return this
    }

    /**
     * Add a required number property with custom builder
     */
    public open fun requiredNumberProperty(name: Any, f: (NumberSchema) -> NumberSchema): ElicitationSchemaBuilder {
        val nameStr = name.into()
        this.required.add(nameStr.clone())
        this.properties.put(nameStr, PrimitiveSchema.Number(f(NumberSchema.new())))
        return this
    }

    /**
     * Add an integer property with custom builder
     */
    public open fun integerProperty(name: Any, f: (IntegerSchema) -> IntegerSchema): ElicitationSchemaBuilder {
        this.properties.put(name.into(), PrimitiveSchema.Integer(f(IntegerSchema.new())))
        return this
    }

    /**
     * Add a required integer property with custom builder
     */
    public open fun requiredIntegerProperty(name: Any, f: (IntegerSchema) -> IntegerSchema): ElicitationSchemaBuilder {
        val nameStr = name.into()
        this.required.add(nameStr.clone())
        this.properties.put(nameStr, PrimitiveSchema.Integer(f(IntegerSchema.new())))
        return this
    }

    /**
     * Add a boolean property with custom builder
     */
    public open fun boolProperty(name: Any, f: (BooleanSchema) -> BooleanSchema): ElicitationSchemaBuilder {
        this.properties.put(name.into(), PrimitiveSchema.Boolean(f(BooleanSchema.new())))
        return this
    }

    /**
     * Add a required boolean property with custom builder
     */
    public open fun requiredBoolProperty(name: Any, f: (BooleanSchema) -> BooleanSchema): ElicitationSchemaBuilder {
        val nameStr = name.into()
        this.required.add(nameStr.clone())
        this.properties.put(nameStr, PrimitiveSchema.Boolean(f(BooleanSchema.new())))
        return this
    }

    // ===========================================================================
    // CONVENIENCE METHODS - Simple common cases
    // ===========================================================================

    /**
     * Add a required string property
     */
    public open fun requiredString(name: Any): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.String(StringSchema.new()))

    /**
     * Add an optional string property
     */
    public open fun optionalString(name: Any): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.String(StringSchema.new()))

    /**
     * Add a required email property
     */
    public open fun requiredEmail(name: Any): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.String(StringSchema.email()))

    /**
     * Add an optional email property
     */
    public open fun optionalEmail(name: Any): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.String(StringSchema.email()))

    /**
     * Add a required string property with custom builder
     */
    public open fun requiredStringWith(name: Any, f: (StringSchema) -> StringSchema): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.String(f(StringSchema.new())))

    /**
     * Add an optional string property with custom builder
     */
    public open fun optionalStringWith(name: Any, f: (StringSchema) -> StringSchema): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.String(f(StringSchema.new())))

    // Convenience methods for numbers

    /**
     * Add a required number property with range
     */
    public open fun requiredNumber(name: Any, min: Double, max: Double): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.Number(NumberSchema.new().range(min, max)))

    /**
     * Add an optional number property with range
     */
    public open fun optionalNumber(name: Any, min: Double, max: Double): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.Number(NumberSchema.new().range(min, max)))

    /**
     * Add a required number property with custom builder
     */
    public open fun requiredNumberWith(name: Any, f: (NumberSchema) -> NumberSchema): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.Number(f(NumberSchema.new())))

    /**
     * Add an optional number property with custom builder
     */
    public open fun optionalNumberWith(name: Any, f: (NumberSchema) -> NumberSchema): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.Number(f(NumberSchema.new())))

    // Convenience methods for integers

    /**
     * Add a required integer property with range
     */
    public open fun requiredInteger(name: Any, min: Long, max: Long): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.Integer(IntegerSchema.new().range(min, max)))

    /**
     * Add an optional integer property with range
     */
    public open fun optionalInteger(name: Any, min: Long, max: Long): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.Integer(IntegerSchema.new().range(min, max)))

    /**
     * Add a required integer property with custom builder
     */
    public open fun requiredIntegerWith(name: Any, f: (IntegerSchema) -> IntegerSchema): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.Integer(f(IntegerSchema.new())))

    /**
     * Add an optional integer property with custom builder
     */
    public open fun optionalIntegerWith(name: Any, f: (IntegerSchema) -> IntegerSchema): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.Integer(f(IntegerSchema.new())))

    // Convenience methods for booleans

    /**
     * Add a required boolean property
     */
    public open fun requiredBool(name: Any): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.Boolean(BooleanSchema.new()))

    /**
     * Add an optional boolean property with default value
     */
    public open fun optionalBool(name: Any, default: Boolean): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.Boolean(BooleanSchema.new().withDefault(default)))

    /**
     * Add a required boolean property with custom builder
     */
    public open fun requiredBoolWith(name: Any, f: (BooleanSchema) -> BooleanSchema): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.Boolean(f(BooleanSchema.new())))

    /**
     * Add an optional boolean property with custom builder
     */
    public open fun optionalBoolWith(name: Any, f: (BooleanSchema) -> BooleanSchema): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.Boolean(f(BooleanSchema.new())))

    // Enum convenience methods

    /**
     * Add a required enum property using EnumSchema
     */
    public open fun requiredEnumSchema(name: Any, enumSchema: EnumSchema): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.Enum(enumSchema))

    /**
     * Add an optional enum property using EnumSchema
     */
    public open fun optionalEnumSchema(name: Any, enumSchema: EnumSchema): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.Enum(enumSchema))

    /**
     * Add a required enum property using values. Creates an untitled single-select enum.
     */
    public open fun requiredEnum(name: Any, values: List<String>): ElicitationSchemaBuilder = this.requiredProperty(name, PrimitiveSchema.Enum(EnumSchema.Legacy(LegacyEnumSchema(type = StringTypeConst, title = null, description = null, enumVal = values, enumNames = null))))

    /**
     * Add an optional enum property using values. Creates an untitled single-select enum.
     */
    public open fun optionalEnum(name: Any, values: List<String>): ElicitationSchemaBuilder = this.property(name, PrimitiveSchema.Enum(EnumSchema.Legacy(LegacyEnumSchema(type = StringTypeConst, title = null, description = null, enumVal = values, enumNames = null))))

    /**
     * Mark an existing property as required
     */
    public open fun markRequired(name: Any): ElicitationSchemaBuilder {
        this.required.add(name.into())
        return this
    }

    /**
     * Set the schema title
     */
    public open fun title(title: Any): ElicitationSchemaBuilder {
        this.title = title.into()
        return this
    }

    /**
     * Set the schema description
     */
    public open fun description(description: Any): ElicitationSchemaBuilder {
        this.description = description.into()
        return this
    }

    /**
     * Build the elicitation schema with validation
     *
     * # Errors
     *
     * Returns an error if:
     * - Required fields reference non-existent properties
     * - No properties are defined (empty schema)
     */
    public open fun build(): Result<ElicitationSchema, String> {
        // Validate that all required fields exist in properties
        if (!this.required.isEmpty()) {
            for (fieldName in this.required) {
                if (!this.properties.containsKey(fieldName)) {
                    return Result.Err<ElicitationSchema, String>("Required field does not exist in properties")
                }
            }
        }
        return Result.Ok<ElicitationSchema, String>(ElicitationSchema(type = ObjectTypeConst, title = this.title, properties = this.properties, required = if (this.required.isEmpty()) {
            null
        } else {
            this.required
        }, description = this.description))
    }

    /**
     * Build the elicitation schema without validation (panics on invalid schema)
     *
     * # Panics
     *
     * Panics if required fields reference non-existent properties
     */
    public open fun buildUnchecked(): ElicitationSchema = this.build().expect("Invalid elicitation schema")

    public companion object {
        /**
         * Create a new builder
         */
        public fun new(): ElicitationSchemaBuilder = ElicitationSchemaBuilder.default()
    }
}
