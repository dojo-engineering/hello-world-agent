package com.example.api;

import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.annotations.http.Post;
import akka.javasdk.client.ComponentClient;
import com.example.application.HelloWorldAgent;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * This is a simple Akka Endpoint that uses an agent and LLM to generate
 * greetings in different languages.
 */
// Opened up for access from the public internet to make the service easy to try out.
// For actual services meant for production this must be carefully considered,
// and often set more limited
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
@HttpEndpoint
public class HelloWorldEndpoint {

  private static final String GEMINI_URL =
    "https://ai-gateway-preprod.creator-platform.dojo.dev/gemini-simple/models/gemini-2.5-flash:generateContent";
  private static final String API_KEY = "n1RpCpHJs6iruDdDNwX9FLbJFgPLB5Af";

  public record Request(String user, String text) {}

  private final ComponentClient componentClient;

  public HelloWorldEndpoint(ComponentClient componentClient) {
    this.componentClient = componentClient;
  }

  @Post("/hello")
  public String hello(Request request) {
    try{
      return componentClient
              .forAgent()
              .inSession(request.user)
              .method(HelloWorldAgent::greet)
              .invoke(request.text);
    }
    catch (Exception e) {
      throw new RuntimeException("Failed to call Gemini gateway HELLO: " + e.getMessage(), e);
    }
  }

  @Post("/hello1")
  public String hello1(Request request) {
    try {
      String body = """
          {
            "contents": [{
              "parts": [{
                "text": "%s"
              }]
            }]
          }
          """.formatted(request.text().replace("\"", "\\\""));

      HttpClient client = HttpClient.newHttpClient();
      HttpRequest httpRequest = HttpRequest.newBuilder()
          .uri(URI.create(GEMINI_URL))
          .header("Content-Type", "application/json")
          .header("X-API-Key", API_KEY)
          .POST(HttpRequest.BodyPublishers.ofString(body))
          .build();

      HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());
      return response.body();
    } catch (Exception e) {
      throw new RuntimeException("Failed to call Gemini gateway: " + e.getMessage(), e);
    }
  }
}
