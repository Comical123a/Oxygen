package dev.oxygen.client.utils.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(value = 60, unit = TimeUnit.SECONDS)
class HttpRequestsTest {
   private HttpServer server;
   private String baseUrl;

   @BeforeEach
   void startServer() throws IOException {
      this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
      this.server.createContext("/hello", exchange -> respond(exchange, 200, "hello"));
      this.server.createContext("/missing", exchange -> respond(exchange, 404, "nope"));
      this.server.createContext("/echo", exchange -> {
         String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
         String header = exchange.getRequestHeaders().getFirst("X-Test");
         respond(exchange, 200, exchange.getRequestMethod() + "|" + body + "|" + header);
      });
      this.server.start();
      this.baseUrl = "http://" + InetAddress.getLoopbackAddress().getHostAddress() + ":" + this.server.getAddress().getPort();
   }

   @AfterEach
   void stopServer() {
      this.server.stop(0);
   }

   private static void respond(HttpExchange exchange, int status, String body) throws IOException {
      byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(status, bytes.length);
      exchange.getResponseBody().write(bytes);
      exchange.close();
   }

   /** A loopback port that nothing is listening on. */
   private static int closedPort() throws IOException {
      try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
         return socket.getLocalPort();
      }
   }

   // --- Request builders ----------------------------------------------------------------------

   @Test
   void newRequestTargetsTheUrlWithAThirtySecondTimeout() {
      HttpRequest request = HttpRequests.newRequest("https://example.com/path?q=1").build();
      assertEquals(URI.create("https://example.com/path?q=1"), request.uri());
      assertEquals(java.util.Optional.of(Duration.ofSeconds(30)), request.timeout());
   }

   @Test
   void getBuildsAGetRequest() {
      HttpRequest request = HttpRequests.get("https://example.com/").build();
      assertEquals("GET", request.method());
      assertEquals(Duration.ofSeconds(30), request.timeout().orElseThrow());
   }

   @Test
   void postBuildsAPostRequestWithTheBody() {
      HttpRequest request = HttpRequests.post("https://example.com/", HttpRequest.BodyPublishers.ofString("payload")).build();
      assertEquals("POST", request.method());
      assertTrue(request.bodyPublisher().isPresent());
      assertEquals("payload".length(), request.bodyPublisher().get().contentLength());
   }

   @Test
   void postWithAnEmptyBodyHasZeroContentLength() {
      HttpRequest request = HttpRequests.post("https://example.com/", HttpRequest.BodyPublishers.noBody()).build();
      assertEquals(0, request.bodyPublisher().orElseThrow().contentLength());
   }

   @Test
   void buildersReturnedByTheHelpersCanBeCustomized() {
      HttpRequest request = HttpRequests.get("https://example.com/").header("Accept", "application/json").build();
      assertEquals("application/json", request.headers().firstValue("Accept").orElseThrow());
   }

   @Test
   void anInvalidUrlIsRejectedWhenTheRequestIsStarted() {
      assertThrows(IllegalArgumentException.class, () -> HttpRequests.newRequest("http://bad host/"));
      assertThrows(IllegalArgumentException.class, () -> HttpRequests.get("not a url"));
   }

   // --- Synchronous sends ---------------------------------------------------------------------

   @Test
   void sendReturnsTheStatusAndBodyAsAString() {
      HttpResponse<String> response = HttpRequests.send(HttpRequests.get(this.baseUrl + "/hello").build());
      assertEquals(200, response.statusCode());
      assertEquals("hello", response.body());
   }

   @Test
   void sendReturnsErrorStatusesInsteadOfThrowing() {
      HttpResponse<String> response = HttpRequests.send(HttpRequests.get(this.baseUrl + "/missing").build());
      assertEquals(404, response.statusCode());
      assertEquals("nope", response.body());
   }

   @Test
   void sendWithACustomBodyHandlerUsesIt() {
      HttpResponse<byte[]> response = HttpRequests.send(
         HttpRequests.get(this.baseUrl + "/hello").build(),
         HttpResponse.BodyHandlers.ofByteArray()
      );
      assertArrayEquals("hello".getBytes(StandardCharsets.UTF_8), response.body());
   }

   @Test
   void postSendsItsBodyAndHeaders() {
      HttpRequest request = HttpRequests.post(this.baseUrl + "/echo", HttpRequest.BodyPublishers.ofString("ping"))
         .header("X-Test", "abc")
         .build();
      assertEquals("POST|ping|abc", HttpRequests.send(request).body());
   }

   @Test
   void getSendsNoBody() {
      HttpRequest request = HttpRequests.get(this.baseUrl + "/echo").header("X-Test", "abc").build();
      assertEquals("GET||abc", HttpRequests.send(request).body());
   }

   @Test
   void aRefusedConnectionBecomesAnUncheckedIoException() throws IOException {
      HttpRequest request = HttpRequests.get("http://" + InetAddress.getLoopbackAddress().getHostAddress() + ":" + closedPort() + "/").build();
      UncheckedIOException failure = assertThrows(UncheckedIOException.class, () -> HttpRequests.send(request));
      assertEquals("HTTP request failed", failure.getMessage());
      assertInstanceOf(IOException.class, failure.getCause());
   }

   @Test
   void anInterruptedSendThrowsACompletionExceptionAndKeepsTheInterruptFlag() throws Exception {
      CountDownLatch release = new CountDownLatch(1);
      this.server.createContext("/slow", exchange -> {
         try {
            release.await(30, TimeUnit.SECONDS);
         } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
         }
         respond(exchange, 200, "late");
      });
      HttpRequest request = HttpRequests.get(this.baseUrl + "/slow").build();
      Thread.currentThread().interrupt();
      try {
         CompletionException failure = assertThrows(CompletionException.class, () -> HttpRequests.send(request));
         assertInstanceOf(InterruptedException.class, failure.getCause());
         assertTrue(Thread.currentThread().isInterrupted(), "the interrupt status must be restored");
      } finally {
         Thread.interrupted();
         release.countDown();
      }
   }

   // --- Asynchronous sends --------------------------------------------------------------------

   @Test
   void sendAsyncCompletesWithTheResponse() throws Exception {
      CompletableFuture<HttpResponse<String>> future = HttpRequests.sendAsync(HttpRequests.get(this.baseUrl + "/hello").build());
      HttpResponse<String> response = future.get(20, TimeUnit.SECONDS);
      assertEquals(200, response.statusCode());
      assertEquals("hello", response.body());
   }

   @Test
   void sendAsyncWithACustomBodyHandlerUsesIt() throws Exception {
      HttpResponse<byte[]> response = HttpRequests
         .sendAsync(HttpRequests.get(this.baseUrl + "/hello").build(), HttpResponse.BodyHandlers.ofByteArray())
         .get(20, TimeUnit.SECONDS);
      assertEquals(5, response.body().length);
   }

   @Test
   void sendAsyncReportsAConnectionFailureThroughTheFuture() throws IOException {
      HttpRequest request = HttpRequests.get("http://" + InetAddress.getLoopbackAddress().getHostAddress() + ":" + closedPort() + "/").build();
      ExecutionException failure = assertThrows(ExecutionException.class,
         () -> HttpRequests.sendAsync(request).get(20, TimeUnit.SECONDS));
      assertInstanceOf(IOException.class, failure.getCause());
   }

   @Test
   void severalAsyncRequestsCanBeInFlightAtOnce() throws Exception {
      CompletableFuture<HttpResponse<String>> first = HttpRequests.sendAsync(HttpRequests.get(this.baseUrl + "/hello").build());
      CompletableFuture<HttpResponse<String>> second = HttpRequests.sendAsync(HttpRequests.get(this.baseUrl + "/missing").build());
      assertEquals(200, first.get(20, TimeUnit.SECONDS).statusCode());
      assertEquals(404, second.get(20, TimeUnit.SECONDS).statusCode());
   }
}
