package br.com.dfdevforge.sisfinbypass.handler;

import static org.junit.Assert.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;

@DisplayName("UserResourceTest")
class BypassHandlerTest {

	@Test 
	void testLoadEventBridgeEvent() {
		StringBuilder jsonMock = new StringBuilder();
		jsonMock.append("{");
		jsonMock.append("  \"path\": \"/maintenance/user/executeAuthentication\"");
		jsonMock.append("}");
		

	    BypassHandler bypassHandler = new BypassHandler();

	    System.out.println(bypassHandler.getApplication("/transaction/location/accessModule"));
	    

	    assertNotNull(bypassHandler);
	}

	@Test
	@DisplayName("GET com query string repassa os parametros ao servico de destino")
	void testBuildTargetUriForwardsQueryStringOnGet() {
		Map<String, List<String>> params = new LinkedHashMap<>();
		params.put("productCategoryIdentity", List.of("123"));
		params.put("description", List.of("arroz integral", "a&b"));

		APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent()
				.withHttpMethod("GET")
				.withPath("/transaction/api/v1/product-infos")
				.withMultiValueQueryStringParameters(params);

		assertEquals(
				"http://192.168.0.170:8081/api/v1/product-infos?productCategoryIdentity=123&description=arroz+integral&description=a%26b",
				new BypassHandler().buildTargetUri(event).toString());
	}

	@Test
	@DisplayName("GET sem query string nao adiciona '?' na URL de destino")
	void testBuildTargetUriWithoutQueryString() {
		APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent()
				.withHttpMethod("GET")
				.withPath("/transaction/api/v1/product-infos");

		assertEquals(
				"http://192.168.0.170:8081/api/v1/product-infos",
				new BypassHandler().buildTargetUri(event).toString());
	}
}
