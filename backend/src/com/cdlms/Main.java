package com.cdlms;

/** Starts the clinic application using only classes included with the JDK. */
public final class Main {
    private Main() {}

    public static void main(String[] args) throws Exception {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        ClinicServer server = new ClinicServer(port, new ClinicData());
        server.start();
        System.out.println("CDLMS is running at http://localhost:" + server.port());
        System.out.println("Press Ctrl+C to stop the server.");
    }
}
