package client;

import config.TestConfig;
import utils.JsonValues;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

public final class ApiSupport {

    private ApiSupport() {
    }

    public static RequestSpecification baseRequest() {
        return given()
                .baseUri(TestConfig.API_BASE_URL)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .relaxedHTTPSValidation();
    }

    public static RequestSpecification authed(String token) {
        return baseRequest().header("Authorization", "Bearer " + token);
    }

    public static Map<String, Object> unwrapData(Response response) {
        response.then().statusCode(200);
        Map<String, Object> body = response.jsonPath().getMap(".");
        Object code = body.get("code");
        if (code != null && JsonValues.apiCode(code) != 0) {
            throw new AssertionError("API business error code=" + code + ", message=" + body.get("message"));
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) body.get("data");
        return data == null ? Map.of() : data;
    }

    public static Map<String, Object> unwrapBody(Response response) {
        response.then().statusCode(200);
        return response.jsonPath().getMap(".");
    }
}
