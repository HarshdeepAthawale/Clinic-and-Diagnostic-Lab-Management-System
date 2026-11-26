package com.cdlms;

import java.util.List;
import java.util.function.Function;

/** Generates all HTML and CSS on the server. No template engine or JavaScript is used. */
public final class Pages {
    private Pages() {}

    public static String login(String error) {
        String message = error == null ? "" : "<p class='error'>" + escape(error) + "</p>";
        return document("Sign in", """
            <main class='login'><section class='brand'>
              <p class='eyebrow'>CDLMS</p><h1>Clinic and Diagnostic Lab Management System</h1>
              <p>A small enterprise web application written with Java and JDK APIs only.</p>
            </section><section class='login-card'><h2>Sign in</h2>%s
              <form method='post' action='/login'>
                <label>Email<input name='email' type='email' required></label>
                <label>Password<input name='password' type='password' required></label>
                <button type='submit'>Sign in</button>
              </form>
              <p class='muted'>Demo password: <code>Demo@12345</code></p>
              <p class='muted'>Accounts: reception, doctor, lab, pathologist, admin and patient @demo.cdlms.dev</p>
            </section></main>
            """.formatted(message));
    }

    public static String dashboard(Security.Session session, ClinicData data) {
        String body = """
            <h1>Dashboard</h1><p class='lead'>Welcome, %s. This page is generated entirely by Java.</p>
            <section class='cards'>%s%s%s%s</section>
            <section class='panel'><h2>Today at the clinic</h2>
              <p>%d appointments, %d laboratory samples and %d reports are available.</p>
            </section>
            """.formatted(escape(session.user().name()), card("Patients", data.patients().size()),
                card("Appointments", data.appointments().size()), card("Lab samples", data.samples().size()),
                card("Invoices", data.invoices().size()), data.appointments().size(), data.samples().size(), data.reports().size());
        return page("Dashboard", session, body);
    }

    public static String patients(Security.Session session, ClinicData data, String notice) {
        String rows = rows(data.patients(), p -> "<tr><td>" + escape(p.id()) + "</td><td>" + escape(p.name())
            + "</td><td>" + p.age() + "</td><td>" + escape(p.phone()) + "</td><td>" + escape(p.condition()) + "</td></tr>");
        String add = session.user().role() == Security.Role.RECEPTIONIST || session.user().role() == Security.Role.ADMIN
            ? "<a class='button' href='/patients/add'>Register patient</a>" : "";
        String body = "<div class='title-row'><div><h1>Patients</h1><p class='lead'>Clinic patient records.</p></div>"
            + add + "</div>" + notice(notice) + table(new String[]{"ID", "Name", "Age", "Phone", "Condition"}, rows);
        return page("Patients", session, body);
    }

    public static String patientForm(Security.Session session, String error) {
        return page("Register patient", session, """
            <h1>Register patient</h1><p class='lead'>Create a new record using a normal HTML form handled by Java.</p>
            %s<form class='panel form' method='post' action='/patients/add'>
              <input type='hidden' name='csrf' value='%s'>
              <label>Full name<input name='name' required maxlength='80'></label>
              <label>Age<input name='age' type='number' min='0' max='120' required></label>
              <label>Phone<input name='phone' required maxlength='20'></label>
              <label>Reason for visit<input name='condition' required maxlength='120'></label>
              <button type='submit'>Save patient</button>
            </form>
            """.formatted(error == null ? "" : "<p class='error'>" + escape(error) + "</p>", escape(session.csrfToken())));
    }

    public static String appointments(Security.Session session, ClinicData data) {
        String rows = rows(data.appointments(), a -> "<tr><td>" + escape(a.time()) + "</td><td>" + escape(a.patient())
            + "</td><td>" + escape(a.doctor()) + "</td><td><span class='badge'>" + escape(a.status()) + "</span></td></tr>");
        return page("Appointments", session, "<h1>Appointments</h1><p class='lead'>Today's clinic schedule.</p>"
            + table(new String[]{"Time", "Patient", "Doctor", "Status"}, rows));
    }

    public static String laboratory(Security.Session session, ClinicData data) {
        String rows = rows(data.samples(), s -> "<tr><td>" + escape(s.code()) + "</td><td>" + escape(s.patient())
            + "</td><td>" + escape(s.test()) + "</td><td><span class='badge'>" + escape(s.status()) + "</span></td></tr>");
        return page("Laboratory", session, "<h1>Laboratory</h1><p class='lead'>Sample worklist.</p>"
            + table(new String[]{"Sample", "Patient", "Test", "Status"}, rows));
    }

    public static String inventory(Security.Session session, ClinicData data) {
        String rows = rows(data.inventory(), i -> "<tr><td>" + escape(i.name()) + "</td><td>" + i.quantity()
            + "</td><td>" + i.minimum() + "</td><td>" + (i.quantity() < i.minimum() ? "<span class='danger'>Low</span>" : "OK") + "</td></tr>");
        return page("Inventory", session, "<h1>Inventory</h1><p class='lead'>Laboratory consumables.</p>"
            + table(new String[]{"Item", "Quantity", "Minimum", "Level"}, rows));
    }

    public static String billing(Security.Session session, ClinicData data) {
        String rows = rows(data.invoices(), i -> "<tr><td>" + escape(i.number()) + "</td><td>" + escape(i.patient())
            + "</td><td>₹" + i.total() + "</td><td>₹" + i.paid() + "</td><td>₹" + i.balance() + "</td></tr>");
        return page("Billing", session, "<h1>Billing</h1><p class='lead'>Invoices and balances.</p>"
            + table(new String[]{"Invoice", "Patient", "Total", "Paid", "Balance"}, rows));
    }

    public static String reports(Security.Session session, ClinicData data) {
        String rows = rows(data.reports(), r -> "<tr><td>" + escape(r.number()) + "</td><td>" + escape(r.patient())
            + "</td><td>" + escape(r.test()) + "</td><td>" + escape(r.result()) + "</td><td><span class='badge'>" + escape(r.status()) + "</span></td></tr>");
        return page("Reports", session, "<h1>Reports</h1><p class='lead'>Verified laboratory results.</p>"
            + table(new String[]{"Report", "Patient", "Test", "Result", "Status"}, rows));
    }

    public static String forbidden(Security.Session session) {
        return page("Access denied", session, "<h1>Access denied</h1><p class='error'>Your role cannot open this page.</p>");
    }

    public static String notFound(Security.Session session) {
        return page("Not found", session, "<h1>Page not found</h1><p>The requested page does not exist.</p>");
    }

    public static String error() {
        return document("Error", "<main class='shell'><h1>Something went wrong</h1><p>Please try again.</p></main>");
    }

    public static String css() {
        return """
            :root{font-family:Arial,sans-serif;color:#171717;background:#f5f4f1}*{box-sizing:border-box}body{margin:0}a{color:#8d1d14}.shell{max-width:1180px;margin:auto;padding:22px}.topbar{display:flex;align-items:center;justify-content:space-between;background:#fff;border:1px solid #ddd;border-radius:14px;padding:12px 18px}.topbar nav{display:flex;gap:6px;flex-wrap:wrap}.topbar nav a{padding:9px 12px;text-decoration:none;color:#27211d;border-radius:9px}.topbar nav a:hover{background:#eee}.identity{display:flex;gap:12px;align-items:center}.role,.badge{background:#eeeae5;border-radius:99px;padding:4px 8px;font-size:12px}.content{padding:34px 16px}.lead,.muted{color:#625a54}.cards{display:grid;grid-template-columns:repeat(4,1fr);gap:16px;margin:20px 0}.card,.panel{background:#fff;border:1px solid #ddd;border-radius:12px;padding:20px}.card strong{font-size:30px;display:block}.title-row{display:flex;justify-content:space-between;align-items:center}.button,button{display:inline-block;background:#bd2519;color:#fff;border:0;border-radius:8px;padding:11px 16px;text-decoration:none;font-weight:bold;cursor:pointer}table{width:100%;border-collapse:collapse;background:#fff;border:1px solid #ddd}th,td{text-align:left;padding:12px;border-bottom:1px solid #e5e5e5}th{background:#ece9e5}.danger,.error{color:#b42318}.notice{color:#087f5b;background:#e6fcf5;padding:12px;border-radius:8px}.form{max-width:620px;display:grid;gap:15px}.form label,.login-card label{display:grid;gap:6px;font-weight:bold}.form input,.login-card input{padding:11px;border:1px solid #bbb;border-radius:7px;font:inherit}.login{min-height:100vh;display:grid;grid-template-columns:1fr 1fr}.brand{background:#1b1a18;color:#fff;padding:12vw 7vw}.brand h1{font-size:42px;max-width:650px}.eyebrow{font-weight:bold;color:#ff8e83}.login-card{padding:12vw 9vw;background:#fff}.login-card form{display:grid;gap:16px;max-width:440px}.logout{margin:0}.logout button{background:#fff;color:#333;border:1px solid #ccc;padding:8px 10px}@media(max-width:800px){.login{grid-template-columns:1fr}.brand{padding:50px 30px}.login-card{padding:50px 30px}.cards{grid-template-columns:1fr 1fr}.topbar{align-items:flex-start;gap:12px;flex-direction:column}}
            """;
    }

    private static String page(String title, Security.Session session, String body) {
        String header = """
            <header class='topbar'><div><strong>CDLMS</strong> <span class='role'>%s</span></div>
              <nav>%s</nav><div class='identity'><span>%s</span>
              <form class='logout' method='post' action='/logout'><input type='hidden' name='csrf' value='%s'><button>Sign out</button></form></div>
            </header>
            """.formatted(escape(session.user().role().label()), navigation(session.user().role()),
                escape(session.user().name()), escape(session.csrfToken()));
        return document(title, "<main class='shell'>" + header + "<section class='content'>" + body + "</section></main>");
    }

    private static String navigation(Security.Role role) {
        StringBuilder nav = new StringBuilder("<a href='/dashboard'>Dashboard</a>");
        if (role != Security.Role.LAB && role != Security.Role.PATHOLOGIST) nav.append("<a href='/patients'>Patients</a>");
        if (role != Security.Role.LAB && role != Security.Role.PATHOLOGIST) nav.append("<a href='/appointments'>Appointments</a>");
        if (role != Security.Role.PATIENT) nav.append("<a href='/laboratory'>Laboratory</a>");
        if (role == Security.Role.LAB || role == Security.Role.ADMIN) nav.append("<a href='/inventory'>Inventory</a>");
        if (role == Security.Role.RECEPTIONIST || role == Security.Role.ADMIN || role == Security.Role.PATIENT) nav.append("<a href='/billing'>Billing</a>");
        nav.append("<a href='/reports'>Reports</a>");
        return nav.toString();
    }

    private static String card(String label, int value) {
        return "<article class='card'><strong>" + value + "</strong><span>" + escape(label) + "</span></article>";
    }

    private static String table(String[] headings, String rows) {
        StringBuilder result = new StringBuilder("<table><thead><tr>");
        for (String heading : headings) result.append("<th>").append(escape(heading)).append("</th>");
        return result.append("</tr></thead><tbody>").append(rows).append("</tbody></table>").toString();
    }

    private static <T> String rows(List<T> values, Function<T, String> renderer) {
        StringBuilder result = new StringBuilder();
        for (T value : values) result.append(renderer.apply(value));
        return result.toString();
    }

    private static String notice(String value) {
        return value == null || value.isBlank() ? "" : "<p class='notice'>" + escape(value) + "</p>";
    }

    private static String document(String title, String body) {
        return "<!doctype html><html lang='en'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>"
            + escape(title) + " - CDLMS</title><link rel='stylesheet' href='/style.css'></head><body>" + body + "</body></html>";
    }

    public static String escape(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
