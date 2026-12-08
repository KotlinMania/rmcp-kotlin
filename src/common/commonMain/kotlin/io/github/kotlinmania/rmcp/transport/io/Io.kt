// port-lint: source transport/io.rs
package io.github.kotlinmania.rmcp.transport.io

/**
 * # StdIO Transport
 *
 * Create a pair of [tokio.io.Stdin] and [tokio.io.Stdout].
 */
public fun stdio(): Pair<Stdin, Stdout> = Pair(stdin(), stdout())
