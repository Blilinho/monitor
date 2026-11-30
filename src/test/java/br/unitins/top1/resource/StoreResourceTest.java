package br.unitins.top1.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;

@QuarkusTest
class StoreResourceTest {

    private static final String PASSWORD = "CustomerTest123";

    @Inject
    TestPasswordRecovery recovery;

    @Test
    void catalogUsesStoreDtoAndAdminRoutesRequireAdmin() {
        Number id = given().queryParam("name", "ultragear")
                .when().get("/store/products")
                .then().statusCode(200).body("name", hasItem("UltraGear 27GL850"))
                .extract().path("get(0).id");

        given().when().get("/store/products/" + id).then().statusCode(200)
                .body("name", equalTo("UltraGear 27GL850")).body("brand", equalTo("LG"))
                .body("hardwareSpec", nullValue());
        given().when().get("/store/products/99999999").then().statusCode(404);
        given().when().get("/monitors").then().statusCode(401);
        given().auth().oauth2("invalid-token").when().get("/monitors").then().statusCode(401);
        customer(AdminRequests.login(registerSimple(), PASSWORD)).when().get("/monitors").then().statusCode(403);
        AdminRequests.given().when().get("/monitors").then().statusCode(200);
        AdminRequests.given().when().get("/store/me/orders").then().statusCode(403);
    }

    @Test
    void registersBothProfilesAndKeepsAddressesPrivate() {
        String simpleEmail = registerSimple();
        String token = AdminRequests.login(simpleEmail, PASSWORD);

        customer(token).when().get("/store/me/addresses").then().statusCode(200).body("$", hasSize(0));
        customer(token).body(Map.of("name", "Novo Nome", "phone", "63999999999"))
                .when().put("/store/me").then().statusCode(200)
                .body("name", equalTo("Novo Nome")).body("email", equalTo(simpleEmail));
        customer(token).when().get("/auth/me").then().statusCode(200).body("role", equalTo("CUSTOMER"));
        customer(token).body(address()).when().post("/store/me/addresses").then().statusCode(201);
        customer(token).when().get("/store/me/addresses").then().statusCode(200).body("$", hasSize(1));

        String completeEmail = email();
        registerComplete(completeEmail);
        String completeToken = AdminRequests.login(completeEmail, PASSWORD);
        customer(completeToken).when().get("/store/me/addresses").then().statusCode(200).body("$", hasSize(1))
                .body("[0].postalCode", equalTo("77000-000")).body("[0].state", equalTo("TO"));
        given().when().get("/store/me/addresses").then().statusCode(401);
        given().contentType("application/json").body(credentials(completeEmail.toUpperCase(java.util.Locale.ROOT)))
                .when().post("/auth/register").then().statusCode(409);
    }

    @Test
    void wishlistIsPrivateAndAdditionIsIdempotent() {
        String first = AdminRequests.login(registerSimple(), PASSWORD);
        String second = AdminRequests.login(registerSimple(), PASSWORD);
        Number monitorId = productId();

        customer(first).when().put("/store/me/wishlist/" + monitorId).then().statusCode(204);
        customer(first).when().put("/store/me/wishlist/" + monitorId).then().statusCode(204);
        customer(first).when().get("/store/me/wishlist").then().statusCode(200).body("$", hasSize(1));
        customer(second).when().get("/store/me/wishlist").then().statusCode(200).body("$", hasSize(0));
        customer(first).when().delete("/store/me/wishlist/" + monitorId).then().statusCode(204);
        customer(first).when().get("/store/me/wishlist").then().statusCode(200).body("$", hasSize(0));
    }

    @Test
    void purchaseUsesServerPricesAndRetriesWithoutDuplicatingOrders() {
        String buyerEmail = email();
        registerComplete(buyerEmail);
        String buyer = AdminRequests.login(buyerEmail, PASSWORD);
        String other = AdminRequests.login(registerSimple(), PASSWORD);
        Number addressId = customer(buyer).when().get("/store/me/addresses").then().statusCode(200)
                .extract().path("[0].id");
        Number monitorId = productId();
        Number price = given().when().get("/store/products/" + monitorId).then().statusCode(200).extract().path("price");
        String key = UUID.randomUUID().toString();
        Map<String, Object> purchase = Map.of("addressId", addressId,
                "items", List.of(Map.of("monitorId", monitorId, "quantity", 2, "unitPrice", 0.01)));

        customer(other).header("Idempotency-Key", key).body(purchase)
                .when().post("/store/me/orders").then().statusCode(404);
        customer(buyer).body(purchase).when().post("/store/me/orders").then().statusCode(400);
        Number orderId = customer(buyer).header("Idempotency-Key", key).body(purchase)
                .when().post("/store/me/orders").then().statusCode(201)
                .body("total", equalTo(price.floatValue() * 2))
                .body("items[0].quantity", equalTo(2)).extract().path("id");
        customer(buyer).header("Idempotency-Key", key).body(purchase)
                .when().post("/store/me/orders").then().statusCode(200)
                .body("id", equalTo(orderId.intValue()));
        customer(buyer).header("Idempotency-Key", key).body(Map.of("addressId", addressId,
                "items", List.of(Map.of("monitorId", monitorId, "quantity", 1))))
                .when().post("/store/me/orders").then().statusCode(409);
        customer(buyer).when().get("/store/me/orders").then().statusCode(200).body("$", hasSize(1));
        customer(other).when().get("/store/me/orders").then().statusCode(200).body("$", hasSize(0));
    }

    @Test
    void passwordChangeAndResetInvalidateExistingTokensAndResetCodes() throws InterruptedException {
        String email = registerSimple();
        String first = AdminRequests.login(email, PASSWORD);

        customer(first).body(Map.of("currentPassword", "wrong", "newPassword", "UpdatedPassword456"))
                .when().put("/auth/alterar-senha").then().statusCode(400);
        customer(first).body(Map.of("currentPassword", PASSWORD, "newPassword", "UpdatedPassword456"))
                .when().put("/auth/alterar-senha").then().statusCode(204);
        customer(first).when().get("/auth/me").then().statusCode(401);
        given().contentType("application/json").body(Map.of("email", email, "password", PASSWORD))
                .when().post("/auth/login").then().statusCode(401);
        String second = AdminRequests.login(email, "UpdatedPassword456");

        given().contentType("application/json").body(Map.of("email", email()))
                .when().post("/auth/password-reset/request").then().statusCode(202);
        given().contentType("application/json").body(Map.of("email", email))
                .when().post("/auth/password-reset/request").then().statusCode(202);
        TestPasswordRecovery.Message mail = recovery.awaitDelivery();
        assertNotNull(mail);
        assertEquals(email, mail.recipient());

        Map<String, String> reset = Map.of("token", mail.token(), "newPassword", "RecoveredPassword789");
        given().contentType("application/json").body(reset)
                .when().post("/auth/password-reset/confirm").then().statusCode(204);
        given().contentType("application/json").body(reset)
                .when().post("/auth/password-reset/confirm").then().statusCode(400);
        customer(second).when().get("/auth/me").then().statusCode(401);
        customer(AdminRequests.login(email, "RecoveredPassword789"))
                .when().get("/auth/me").then().statusCode(200);
    }

    private RequestSpecification customer(String token) {
        return given().auth().oauth2(token).contentType("application/json");
    }

    private String registerSimple() {
        String email = email();
        given().contentType("application/json").body(credentials(email)).when().post("/auth/register")
                .then().statusCode(201).body("role", equalTo("CUSTOMER")).body("passwordHash", nullValue());
        return email;
    }

    private void registerComplete(String email) {
        given().contentType("application/json")
                .body(Map.of("account", credentials(email), "phone", "63999999999", "address", address()))
                .when().post("/auth/register/complete").then().statusCode(201).body("role", equalTo("CUSTOMER"));
    }

    private Map<String, String> credentials(String email) {
        return Map.of("name", "Cliente de teste", "email", email, "password", PASSWORD);
    }

    private Map<String, String> address() {
        return Map.of("postalCode", "77000000", "street", "Rua Teste", "number", "15", "neighborhood",
                "Centro", "city", "Palmas", "state", "to");
    }

    private Number productId() {
        return given().queryParam("name", "ultragear").when().get("/store/products").then().statusCode(200)
                .extract().path("[0].id");
    }

    private String email() {
        return UUID.randomUUID() + "@example.test";
    }
}
