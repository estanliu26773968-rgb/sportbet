package client;

import io.qameta.allure.Step;
import io.restassured.response.Response;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BaccaratApiClient {

    private final String token;

    public BaccaratApiClient(String token) {
        this.token = token;
    }

    @Step("GET /api/baccarat/round/{tableId}")
    public Map<String, Object> getRound(long tableId) {
        Response response = ApiSupport.authed(token).get("/api/baccarat/round/{tableId}", tableId);
        return ApiSupport.unwrapData(response);
    }

    @Step("POST /api/baccarat/bet tableId={tableId} idempotentKey={idempotentKey}")
    public Map<String, Object> placeBet(long tableId,
                                        List<Map<String, Object>> betAreas,
                                        String idempotentKey,
                                        Long debugSeed) {
        Map<String, Object> body = new HashMap<>();
        body.put("tableId", tableId);
        body.put("betAreas", betAreas);
        body.put("idempotentKey", idempotentKey);
        if (debugSeed != null) {
            body.put("debugSeed", debugSeed);
        }
        Response response = ApiSupport.authed(token).body(body).post("/api/baccarat/bet");
        return ApiSupport.unwrapBody(response);
    }

    @Step("GET /api/baccarat/orders/{orderNo}")
    public Map<String, Object> getOrder(String orderNo) {
        Response response = ApiSupport.authed(token).get("/api/baccarat/orders/{orderNo}", orderNo);
        return ApiSupport.unwrapData(response);
    }

    @Step("GET /api/baccarat/orders history pageNum={pageNum}")
    public Map<String, Object> history(int pageNum, int pageSize) {
        Response response = ApiSupport.authed(token)
                .queryParam("pageNum", pageNum)
                .queryParam("pageSize", pageSize)
                .get("/api/baccarat/orders");
        return ApiSupport.unwrapData(response);
    }

    public static Map<String, Object> betArea(String area, BigDecimal amount) {
        return Map.of("area", area, "amount", amount);
    }
}
