package com.cdlms;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/** Authentication and server-side sessions implemented with JDK classes. */
public final class Security {
    public enum Role {
        RECEPTIONIST("Receptionist"), DOCTOR("Doctor"), LAB("Lab technician"),
        PATHOLOGIST("Pathologist"), ADMIN("Administrator"), PATIENT("Patient");
        private final String label;
        Role(String label) { this.label = label; }
        public String label() { return label; }
    }

    public record User(String email, String name, Role role, String passwordHash) {}
    public record Session(User user, String csrfToken) {}

    private final Map<String, User> users = new LinkedHashMap<>();
    private final Map<String, Session> sessions = new LinkedHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public Security() {
        add("reception@demo.cdlms.dev", "Rohan Das", Role.RECEPTIONIST);
        add("doctor@demo.cdlms.dev", "Dr. Kabir Mehta", Role.DOCTOR);
        add("lab@demo.cdlms.dev", "Priya Nair", Role.LAB);
        add("pathologist@demo.cdlms.dev", "Dr. Meera Iyer", Role.PATHOLOGIST);
        add("admin@demo.cdlms.dev", "Anil Kapoor", Role.ADMIN);
        add("patient@demo.cdlms.dev", "Asha Rao", Role.PATIENT);
    }

    private void add(String email, String name, Role role) {
        users.put(email, new User(email, name, role, hash("Demo@12345")));
    }

    public User authenticate(String email, String password) {
        User user = users.get(email == null ? "" : email.toLowerCase());
        if (user == null) return null;
        byte[] expected = user.passwordHash().getBytes(StandardCharsets.UTF_8);
        byte[] actual = hash(password == null ? "" : password).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, actual) ? user : null;
    }

    public synchronized String openSession(User user) {
        String id = randomToken();
        sessions.put(id, new Session(user, randomToken()));
        return id;
    }

    public synchronized Session session(String id) { return id == null ? null : sessions.get(id); }
    public synchronized void closeSession(String id) { if (id != null) sessions.remove(id); }

    static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update("CDLMS-demo-salt:".getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by the JDK", impossible);
        }
    }

    private String randomToken() {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
