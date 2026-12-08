// port-lint: tests tests/test_with_python.rs
package io.github.kotlinmania.rmcp.testwithpython

import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

public fun init(): Result<Unit> {
    registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
    when (val tryResult = when (val tryResult = Command.new("uv").args(listOf("sync")).currentDir("tests/test_with_python").spawn()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.wait()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
    return Result.Ok(Unit)
}

public class TestWithPythonTests {
    @kotlin.test.Test
    public fun testWithPythonServer(): Result<Unit> {
        when (val tryResult = init()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val transport =
            when (val tryResult = TokioChildProcess.new(Command.new("uv").configure({ cmd ->
                cmd.arg("run").arg("server.py").currentDir("tests/test_with_python")
            }))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val client = when (val tryResult = Unit.serve(transport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val resources = when (val tryResult = client.listAllResources()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        info("{:#?}", resources)
        val tools = when (val tryResult = client.listAllTools()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        info("{:#?}", tools)
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testWithPythonServerStderr(): Result<Unit> {
        when (val tryResult = init()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val (transport, stderr) =
            when (val tryResult = TokioChildProcess.builder(Command.new("uv").configure({ cmd ->
                cmd.arg("run").arg("server.py").currentDir("tests/test_with_python")
            })).stderr(Stdio.piped()).spawn()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val stderr1 = stderr.expect("stderr must be piped")
        val stderrTask =
            spawn(run {
                val buffer = ""
                when (val tryResult = stderr1.readToString(buffer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok<Any?, Error>(buffer)
            })
        val client = when (val tryResult = Unit.serve(transport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = client.listAllResources()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = client.listAllTools()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val stderrOutput = when (val tryResult = when (val tryResult = stderrTask) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(stderrOutput.contains("server starting up..."))
        return Result.Ok(Unit)
    }
}
