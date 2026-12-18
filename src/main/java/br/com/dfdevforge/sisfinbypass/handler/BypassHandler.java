package br.com.dfdevforge.sisfinbypass.handler;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;

public class BypassHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
	private LambdaLogger logger = null;

	@Override
	public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
		logger = context.getLogger();

		HttpResponse<String> httpResponse = null;
		APIGatewayProxyResponseEvent lambdaResponse = new APIGatewayProxyResponseEvent();

		// Preparando o response
		Map<String, String> headers = new HashMap<>();
		headers.put("Access-Control-Allow-Origin", "*");
		lambdaResponse.setHeaders(headers);

		try {
			if (event.getHttpMethod().equalsIgnoreCase("GET"))
				httpResponse = this.get(event);
			else
				httpResponse = this.post(event);

			lambdaResponse.setBody(httpResponse.body());

			lambdaResponse.setStatusCode(httpResponse.statusCode());
		}
		catch (InterruptedException e) {
			this.log("InterruptedException", e.getMessage());
			Thread.currentThread().interrupt();
			lambdaResponse.setStatusCode(500);
		}
		catch (Exception e) {
			this.log("Exception", e.getMessage());
			lambdaResponse.setStatusCode(500);
		}

		return lambdaResponse;
	}

	private HttpResponse<String> get(APIGatewayProxyRequestEvent event) throws IOException, InterruptedException {
		HttpClient client = HttpClient.newBuilder().build();

		HttpRequest.Builder builder = HttpRequest.newBuilder()
				.uri(this.buildTargetUri(event))
				.header("Content-Type", "application/json")
				.GET();

		this.forwardAuthorizationHeader(event, builder);

		return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

	private HttpResponse<String> post(APIGatewayProxyRequestEvent event) throws IOException, InterruptedException {
		HttpClient client = HttpClient.newBuilder().build();

		HttpRequest.Builder builder = HttpRequest.newBuilder()
				.uri(this.buildTargetUri(event))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(event.getBody()));

		this.forwardAuthorizationHeader(event, builder);

		return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

	private void forwardAuthorizationHeader(APIGatewayProxyRequestEvent event, HttpRequest.Builder builder) {
		if (event.getHeaders() == null)
			return;

		for (Map.Entry<String, String> header : event.getHeaders().entrySet()) {
			if ("Authorization".equalsIgnoreCase(header.getKey()) && header.getValue() != null) {
				builder.header("Authorization", header.getValue());
				return;
			}
		}
	}

	URI buildTargetUri(APIGatewayProxyRequestEvent event) {
		return URI.create(this.getApplication(event.getPath()) + this.buildQueryString(event));
	}

	/**
	 * O API Gateway entrega a query string separada do path (e ja decodificada),
	 * entao ela precisa ser remontada e recodificada para chegar ao servico de destino.
	 */
	private String buildQueryString(APIGatewayProxyRequestEvent event) {
		Map<String, List<String>> params = event.getMultiValueQueryStringParameters();

		if (params == null || params.isEmpty())
			return "";

		StringJoiner joiner = new StringJoiner("&", "?", "");
		joiner.setEmptyValue("");

		for (Map.Entry<String, List<String>> param : params.entrySet()) {
			if (param.getValue() == null)
				continue;

			for (String value : param.getValue())
				joiner.add(this.encode(param.getKey()) + "=" + this.encode(value == null ? "" : value));
		}

		return joiner.toString();
	}

	private String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	public String getApplication(String resource) {
		String sisfinPath = "";

		if (resource.contains("maintenance")) {
			sisfinPath = "http://192.168.0.170:8080" + resource.split("maintenance")[1];
		}
		else {
			sisfinPath = "http://192.168.0.170:8081" + resource.split("transaction")[1];
		}

		return sisfinPath;
	}

	private void log(String identifier, Object value) {
		logger.log("SISFIN: " + identifier + ": " + value);
	}
}