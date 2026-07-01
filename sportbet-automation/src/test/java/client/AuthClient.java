package client;

import io.qameta.allure.Step;
import io.restassured.response.Response;

import java.util.Map;

public class AuthClient {

    @Step("POST /api/auth/register username={username}")
    public Response register(String username, String password, String phone) {
        Map<String, Object> body = Map.of(
                "username", username,
                "password", password,
                "phone", phone
        );
        return ApiSupport.baseRequest().body(body).post("/api/auth/register");
    }

    @Step("POST /api/auth/login account={account}")
    public Map<String, Object> login(String account, String password) {
        Map<String, Object> body = Map.of("account", account, "password", password);
        Response response = ApiSupport.baseRequest().body(body).post("/api/auth/login");
        Map<String, Object> data = ApiSupport.unwrapData(response);
        @SuppressWarnings("unchecked")
        Map<String, Object> userInfo = (Map<String, Object>) data.get("userInfo");
        return Map.of(
                "accessToken", data.get("accessToken"),
                "userId", userInfo.get("userId")
        );
    }
}
