/*
 * Copyright © 2025 Apple Inc. and the Pkl project authors. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.pkl.core.repl

import java.net.URI
import java.nio.file.Paths
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.pkl.core.Logger
import org.pkl.core.SecurityManager
import org.pkl.core.evaluatorSettings.TraceMode
import org.pkl.core.http.HttpClient
import org.pkl.core.repl.ReplRequest.*
import org.pkl.core.repl.ReplResponse.*

class ReplServerTest {

  private fun createServer(): ReplServer {
    val securityManager = mock(SecurityManager::class.java)
    val httpClient = mock(HttpClient::class.java)
    val logger = mock(Logger::class.java)

    return ReplServer(
      securityManager,
      httpClient,
      logger,
      listOf(),
      listOf(),
      mapOf(),
      mapOf(),
      null,
      null,
      null,
      Paths.get("."),
      { it },
      false,
      TraceMode.COMPACT,
    )
  }

  @Test
  fun `simple eval succeeds`() {
    val server = createServer()

    val response = server.handleRequest(Eval("1", "1 + 1", false, true))

    assertThat(response).hasSize(1)
    assertThat(response[0]).isInstanceOf(EvalSuccess::class.java)
  }

  @Test
  fun `invalid syntax produces EvalError`() {
    val server = createServer()

    val response = server.handleRequest(Eval("2", "1 + ", false, true))

    assertThat(response).hasSize(1)
    assertThat(response[0]).isInstanceOf(EvalError::class.java)
  }

  @Test
  fun `unsupported request produces InvalidRequest`() {
    val server = createServer()

    // Mock an unsupported ReplRequest
    val unsupportedRequest = mock(ReplRequest::class.java)
    val response = server.handleRequest(unsupportedRequest)

    assertThat(response).hasSize(1)
    assertThat(response[0]).isInstanceOf(InvalidRequest::class.java)
  }

  @Test
  fun `reset returns empty list`() {
    val server = createServer()

    // Create an instance of ReplRequest.Reset with the required id
    val response = server.handleRequest(Reset("reset-id"))

    // Reset should return an empty list
    assertThat(response).isEmpty()
  }

  @Test
  fun `completion on whitespace returns some members`() {
    val server = createServer()

    val response = server.handleRequest(ReplRequest.Completion("3", " "))

    assertThat(response).hasSize(1)

    val completion = response[0] as ReplResponse.Completion

    assertThat(completion.members).isNotEmpty
  }

  @Test
  fun `completion after expression returns a Completion response`() {
    val server = createServer()

    val response = server.handleRequest(ReplRequest.Completion("4", "1 + 2"))

    assertThat(response).hasSize(1)
    assertThat(response[0]).isInstanceOf(ReplResponse.Completion::class.java)
  }

  @Test
  fun `load invalid uri returns EvalError`() {
    val server = createServer()

    val response = server.handleRequest(Load("reset-id", URI("invalid:///nope")))

    assertThat(response).hasSize(1)
    assertThat(response[0]).isInstanceOf(EvalError::class.java)
  }

  @Test
  fun `closing the server does not throw`() {
    val server = createServer()
    server.close() // should not throw any exception
  }
}
