package com.banana.booster.core

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.Executors

object Root {
    private const val BBCTL = "/data/adb/modules/banana_booster/bin/bbctl"
    private val lock = Any()
    private val exec = Executors.newSingleThreadExecutor()

    private var proc: Process? = null
    private var writer: BufferedWriter? = null
    private var reader: BufferedReader? = null

    private fun ensureShell(): Boolean {
        if (proc != null && writer != null && reader != null) {
            val alive = try {
                proc!!.exitValue()
                false
            } catch (_: IllegalThreadStateException) {
                true
            }
            if (alive) return true
            try { proc?.destroy() } catch (_: Throwable) {}
            proc = null
            writer = null
            reader = null
        }
        return try {
            val p = ProcessBuilder("su").redirectErrorStream(true).start()
            proc = p
            writer = BufferedWriter(OutputStreamWriter(p.outputStream))
            reader = BufferedReader(InputStreamReader(p.inputStream))
            true
        } catch (_: Throwable) {
            proc = null
            writer = null
            reader = null
            false
        }
    }

    fun runSync(cmd: String): String {
        synchronized(lock) {
            if (!ensureShell()) return ""
            return try {
                val marker = "__BB_DONE_${System.nanoTime()}__"
                val w = writer ?: return ""
                val r = reader ?: return ""
                w.write("$cmd\necho $marker\n")
                w.flush()
                val sb = StringBuilder()
                while (true) {
                    val line = r.readLine() ?: break
                    if (line == marker) break
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append(line)
                }
                sb.toString()
            } catch (_: Throwable) {
                proc?.destroy()
                proc = null
                writer = null
                reader = null
                ""
            }
        }
    }

    fun runAsync(cmd: String, callback: ((String) -> Unit)? = null) {
        exec.execute {
            val out = runSync(cmd)
            callback?.invoke(out)
        }
    }

    fun bbctl(args: String, callback: ((String) -> Unit)? = null) {
        runAsync("if [ -x \"$BBCTL\" ]; then \"$BBCTL\" $args; fi", callback)
    }

    fun bbctlSync(args: String): String =
        runSync("if [ -x \"$BBCTL\" ]; then \"$BBCTL\" $args; fi")

    fun checkRootAsync(callback: (Boolean) -> Unit) {
        runAsync("id") { out ->
            callback(out.contains("uid=0"))
        }
    }
}
