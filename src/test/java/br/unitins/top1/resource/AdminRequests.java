package br.unitins.top1.resource;

import java.util.Map;

import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;

final class AdminRequests {

    private static String adminToken;

    private AdminRequests() {
    }

    static synchronized RequestSpecification given() {
        if (adminToken == null) {
            adminToken = login("admin@example.test", "TestAdminOnly908");
        }
        return RestAssured.given().auth().oauth2(adminToken);
    }

    static String login(String email, String password) {
        return RestAssured.given().contentType("application/json").body(Map.of("email", email, "password", password))
                .when().post("/auth/login")
                .then().statusCode(200).extract().path("accessToken");
    }
}
