package com.cdlms;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Routes HTTP requests to small Java methods using the JDK HttpServer. */
public final class ClinicServer {
    private final HttpServer server;
    private final ClinicData data;
    private final Security security = new Security();

    public ClinicServer(int port, ClinicData data) throws IOException {
        this.data = data;
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this::handle);
    }

    public void start() { server.start(); }
    public void stop() { server.stop(0); }
    public int port() { return server.getAddress().getPort(); }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            route(exchange);
        } catch (IllegalArgumentException badInput) {
            send(exchange, 400, "text/html; charset=utf-8", Pages.error());
        } catch (Exception unexpected) {
            unexpected.printStackTrace();
            send(exchange, 500, "text/html; charset=utf-8", Pages.error());
        } finally {
            exchange.close();
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        if (path.equals("/style.css")) { send(exchange, 200, "text/css; charset=utf-8", Pages.css()); return; }
        if (path.equals("/health")) { send(exchange, 200, "text/plain; charset=utf-8", "OK"); return; }
        if (path.equals("/login")) { login(exchange, method); return; }

        Security.Session session = session(exchange);
        if (session == null) { redirect(exchange, "/login"); return; }

        if (path.equals("/logout") && method.equals("POST")) {
            Map<String, String> form = form(exchange);
            if (!validCsrf(session, form)) { forbidden(exchange, session); return; }
            security.closeSession(sessionId(exchange));
            exchange.getResponseHeaders().add("Set-Cookie", "SESSION=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
            redirect(exchange, "/login");
        } else if (path.equals("/") || path.equals("/dashboard")) {
            sendHtml(exchange, 200, Pages.dashboard(session, data));
        } else if (path.equals("/patients") && method.equals("GET")) {
            if (!allowed(session, Security.Role.RECEPTIONIST, Security.Role.DOCTOR, Security.Role.ADMIN, Security.Role.PATIENT)) { forbidden(exchange, session); return; }
            sendHtml(exchange, 200, Pages.patients(session, data, query(exchange).get("notice")));
        } else if (path.equals("/patients/add")) {
            patientForm(exchange, method, session);
        } else if (path.equals("/appointments") && method.equals("GET")) {
            if (!allowed(session, Security.Role.RECEPTIONIST, Security.Role.DOCTOR, Security.Role.ADMIN, Security.Role.PATIENT)) { forbidden(exchange, session); return; }
            sendHtml(exchange, 200, Pages.appointments(session, data));
        } else if (path.equals("/laboratory") && method.equals("GET")) {
            if (session.user().role() == Security.Role.PATIENT) { forbidden(exchange, session); return; }
            sendHtml(exchange, 200, Pages.laboratory(session, data));
        } else if (path.equals("/inventory") && method.equals("GET")) {
            if (!allowed(session, Security.Role.LAB, Security.Role.ADMIN)) { forbidden(exchange, session); return; }
            sendHtml(exchange, 200, Pages.inventory(session, data));
        } else if (path.equals("/billing") && method.equals("GET")) {
            if (!allowed(session, Security.Role.RECEPTIONIST, Security.Role.ADMIN, Security.Role.PATIENT)) { forbidden(exchange, session); return; }
            sendHtml(exchange, 200, Pages.billing(session, data));
        } else if (path.equals("/reports") && method.equals("GET")) {
            sendHtml(exchange, 200, Pages.reports(session, data));
        } else {
            sendHtml(exchange, 404, Pages.notFound(session));
        }
    }

    private void login(HttpExchange exchange, String method) throws IOException {
        if (method.equals("GET")) { sendHtml(exchange, 200, Pages.login(query(exchange).get("error"))); return; }
        if (!method.equals("POST")) { send(exchange, 405, "text/plain", "Method not allowed"); return; }
        Map<String, String> form = form(exchange);
        Security.User user = security.authenticate(form.get("email"), form.get("password"));
        if (user == null) {
            redirect(exchange, "/login?error=" + encode("That email and password do not match."));
            return;
        }
        String sessionId = security.openSession(user);
        exchange.getResponseHeaders().add("Set-Cookie", "SESSION=" + sessionId + "; Path=/; HttpOnly; SameSite=Lax");
        redirect(exchange, "/dashboard");
    }

    private void patientForm(HttpExchange exchange, String method, Security.Session session) throws IOException {
        if (!allowed(session, Security.Role.RECEPTIONIST, Security.Role.ADMIN)) { forbidden(exchange, session); return; }
        if (method.equals("GET")) { sendHtml(exchange, 200, Pages.patientForm(session, null)); return; }
        if (!method.equals("POST")) { send(exchange, 405, "text/plain", "Method not allowed"); return; }
        Map<String, String> form = form(exchange);
        if (!validCsrf(session, form)) { forbidden(exchange, session); return; }
        String name = required(form, "name");
        int age = Integer.parseInt(required(form, "age"));
        String phone = required(form, "phone");
        String condition = required(form, "condition");
        if (age < 0 || age > 120) { sendHtml(exchange, 400, Pages.patientForm(session, "Age must be between 0 and 120.")); return; }
        ClinicData.Patient patient = data.addPatient(name, age, phone, condition);
        redirect(exchange, "/patients?notice=" + encode("Patient " + patient.id() + " was registered."));
    }

    private static String required(Map<String, String> form, String name) {
        String value = form.get(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }

    private static boolean allowed(Security.Session session, Security.Role... roles) {
        return Set.of(roles).contains(session.user().role());
    }

    private static boolean validCsrf(Security.Session session, Map<String, String> form) {
        return session.csrfToken().equals(form.get("csrf"));
    }

    private void forbidden(HttpExchange exchange, Security.Session session) throws IOException {
        sendHtml(exchange, 403, Pages.forbidden(session));
    }

    private Security.Session session(HttpExchange exchange) { return security.session(sessionId(exchange)); }

    private static String sessionId(HttpExchange exchange) {
        String cookie = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookie == null) return null;
        for (String part : cookie.split(";")) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length == 2 && pair[0].equals("SESSION")) return pair[1];
        }
        return null;
    }

    private static Map<String, String> form(HttpExchange exchange) throws IOException {
        return decodeParameters(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
    }

    private static Map<String, String> query(HttpExchange exchange) {
        return decodeParameters(exchange.getRequestURI().getRawQuery());
    }

    private static Map<String, String> decodeParameters(String value) {
        Map<String, String> result = new LinkedHashMap<>();
        if (value == null || value.isBlank()) return result;
        for (String item : value.split("&")) {
            String[] pair = item.split("=", 2);
            String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
            String data = pair.length == 2 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "";
            result.put(key, data);
        }
        return result;
    }

    private static String encode(String value) { return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8); }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().add("Location", location);
        exchange.sendResponseHeaders(303, -1);
    }

    private static void sendHtml(HttpExchange exchange, int status, String body) throws IOException {
        send(exchange, status, "text/html; charset=utf-8", body);
    }

    private static void send(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Content-Security-Policy", "default-src 'self'; style-src 'self'; script-src 'none'; frame-ancestors 'none'");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
