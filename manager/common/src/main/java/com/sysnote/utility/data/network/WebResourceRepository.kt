package com.sysnote.utility.data.network

import com.sysnote.utility.domain.model.DocumentPolicy
import com.sysnote.utility.domain.model.WebResource
import okhttp3.Headers.Companion.toHeaders
import okhttp3.Request

class WebResourceRepository(private val httpClients: HttpClientProvider) {
    fun load(url: String, method: String, requestHeaders: Map<String, String>, policy: DocumentPolicy, callTimeoutSeconds: Long? = null): WebResource? = runCatching {
        if (!policy.allowsRequest(url, method)) return null
        val request = Request.Builder().url(url).headers(requestHeaders.toHeaders()).build()
        val response = httpClients.current().documentResponse(request, policy, callTimeoutSeconds)
        if (!response.isSuccessful) {
            response.close()
            return null
        }
        val body = response.body
        val type = body.contentType()
        WebResource(
            mimeType = type?.let { "${it.type}/${it.subtype}" } ?: "text/plain",
            encoding = type?.charset()?.name() ?: "utf-8",
            body = body.byteStream(),
        )
    }.getOrNull()
}
