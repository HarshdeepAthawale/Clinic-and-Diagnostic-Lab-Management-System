package com.cdlms;

import java.net.URI;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

/** Dependency-free tests. Run with backend/test.ps1. */
public final class AppTest {
    public static void main(String[] args) throws Exception {
        ClinicData data = new ClinicData();
        check(data.patients().size() == 3, "demo patients are loaded");
        ClinicData.Patient added = data.addPatient("Test Patient", 30, "9999999999", "Test visit");
        check(added.id().equals("P00004"), "patient IDs are generated in order");
        check(data.patients().size() == 4, "a patient can be registered");

        Security security = new Security();
        check(security.authenticate("doctor@demo.cdlms.dev", "Demo@12345") != null, "valid login works");
        check(security.authenticate("doctor@demo.cdlms.dev", "wrong") == null, "invalid login is rejected");
        check(Pages.escape("<script>").equals("&lt;script&gt;"), "HTML is escaped");

        ClinicServer server = new ClinicServer(0, new ClinicData());
        server.start();
        try {
            HttpClient client = HttpClient.newHttpClient();
            String base = "http://localhost:" + server.port();
            HttpResponse<String> health = client.send(HttpRequest.newBuilder(URI.create(base + "/health")).build(), HttpResponse.BodyHandlers.ofString());
            check(health.statusCode() == 200 && health.body().equals("OK"), "health route works");
            HttpResponse<String> login = client.send(HttpRequest.newBuilder(URI.create(base + "/login")).build(), HttpResponse.BodyHandlers.ofString());
            check(login.statusCode() == 200, "login page works");
            check(!login.body().toLowerCase().contains("<script"), "pages contain no JavaScript");

            CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
            HttpClient patientClient = HttpClient.newBuilder().cookieHandler(cookies)
                .followRedirects(HttpClient.Redirect.NORMAL).build();
            String credentials = "email=" + URLEncoder.encode("patient@demo.cdlms.dev", StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode("Demo@12345", StandardCharsets.UTF_8);
            HttpRequest signIn = HttpRequest.newBuilder(URI.create(base + "/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(credentials)).build();
            check(patientClient.send(signIn, HttpResponse.BodyHandlers.ofString()).statusCode() == 200,
                "patient login redirects to the dashboard");
            HttpResponse<String> forbidden = patientClient.send(
                HttpRequest.newBuilder(URI.create(base + "/inventory")).build(), HttpResponse.BodyHandlers.ofString());
            check(forbidden.statusCode() == 403, "role checks block a patient from inventory");
        } finally {
            server.stop();
        }
        System.out.println("All JDK-only tests passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError("Failed: " + message);
        System.out.println("PASS: " + message);
    }
}
