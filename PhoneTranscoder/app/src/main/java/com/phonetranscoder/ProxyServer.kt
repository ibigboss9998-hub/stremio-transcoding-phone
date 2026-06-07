package com.phonetranscoder

import android.util.Log
import fi.iki.elonen.NanoHTTPD
import java.io.*
import java.net.HttpURLConnection
import java.net.URL

class ProxyServer(
    private val hfHost: String,
    private val hfPort: Int = 443,
    private val useHttps: Boolean = true
) : NanoHTTPD(3000) {

    companion object {
        private const val TAG = "ProxyServer"
    }

    var isRunning = false

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri
        val method = session.method
        val headers = session.headers

        Log.d(TAG, "[$method] $uri")

        if (method == Method.OPTIONS) {
            return newFixedLengthResponse(Response.Status.NO_CONTENT, "", "")
                .also { addCORSHeaders(it) }
        }

        if (uri == "/health" || uri == "/") {
            val json = """{"status":"ok","server":"phone-bridge"}"""
            return newFixedLengthResponse(Response.Status.OK, "application/json", json)
                .also { addCORSHeaders(it) }
        }

        return proxyToHF(method, uri, headers, session)
    }

    private fun proxyToHF(
        method: Method,
        uri: String,
        headers: Map<String, String>,
        session: IHTTPSession
    ): Response {
        try {
            val protocol = if (useHttps) "https" else "http"
            val url = URL("$protocol://$hfHost:$hfPort$uri")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = method.name
            conn.doOutput = method in listOf(Method.POST, Method.PUT, Method.PATCH)
            conn.connectTimeout = 15000
            conn.readTimeout = 0

            headers.forEach { (k, v) ->
                if (k.lowercase() !in listOf("host", "connection")) {
                    conn.setRequestProperty(k, v)
                }
            }

            if (conn.doOutput) {
                val body = ByteArrayOutputStream()
                session.inputStream.copyTo(body)
                conn.outputStream.write(body.toByteArray())
            }

            val status = Response.Status.lookup(conn.responseCode)
            val ctype = conn.contentType ?: "application/octet-stream"
            val inputStream = try {
                conn.inputStream
            } catch (_: IOException) {
                conn.errorStream
            }

            if (inputStream == null) {
                return newFixedLengthResponse(status, "application/json", """{"error":"empty"}""")
                    .also { addCORSHeaders(it) }
            }

            val response = newChunkedResponse(status, ctype, inputStream)

            conn.headerFields?.forEach { (key, values) ->
                if (!key.isNullOrBlank() && values.isNotEmpty()) {
                    val lower = key.lowercase()
                    if (lower !in listOf("transfer-encoding", "connection")) {
                        response.addHeader(key, values.first())
                    }
                }
            }

            return response.also { addCORSHeaders(it) }

        } catch (e: Exception) {
            Log.e(TAG, "Proxy error: ${e.message}")
            return newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                "application/json",
                """{"error":"${e.message}"}"""
            ).also { addCORSHeaders(it) }
        }
    }

    private fun addCORSHeaders(response: Response) {
        response.addHeader("Access-Control-Allow-Origin", "*")
        response.addHeader("Access-Control-Allow-Methods", "*")
        response.addHeader("Access-Control-Allow-Headers", "*")
        response.addHeader("Access-Control-Expose-Headers", "Content-Length, Content-Range, Content-Type, Accept-Ranges")
        response.addHeader("Access-Control-Allow-Credentials", "true")
        response.addHeader("Access-Control-Max-Age", "86400")
    }
}
