package com.cdlms;

import java.util.ArrayList;
import java.util.List;

/** Plain Java collections used as an easy-to-read in-memory data store. */
public final class ClinicData {
    public record Patient(String id, String name, int age, String phone, String condition) {}
    public record Appointment(String time, String patient, String doctor, String status) {}
    public record LabSample(String code, String patient, String test, String status) {}
    public record InventoryItem(String name, int quantity, int minimum) {}
    public record Invoice(String number, String patient, int total, int paid) {
        public int balance() { return total - paid; }
    }
    public record Report(String number, String patient, String test, String result, String status) {}

    private final List<Patient> patients = new ArrayList<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private final List<LabSample> samples = new ArrayList<>();
    private final List<InventoryItem> inventory = new ArrayList<>();
    private final List<Invoice> invoices = new ArrayList<>();
    private final List<Report> reports = new ArrayList<>();

    public ClinicData() {
        patients.add(new Patient("P00001", "Asha Rao", 32, "9876543210", "Routine check-up"));
        patients.add(new Patient("P00002", "Rahul Verma", 44, "9876500012", "Weakness"));
        patients.add(new Patient("P00003", "Neha Bhatt", 25, "9876500013", "Annual screening"));
        appointments.add(new Appointment("09:30", "Asha Rao", "Dr. Kabir Mehta", "Waiting"));
        appointments.add(new Appointment("10:00", "Rahul Verma", "Dr. Kabir Mehta", "Completed"));
        appointments.add(new Appointment("10:30", "Neha Bhatt", "Dr. Sana Qureshi", "Confirmed"));
        samples.add(new LabSample("LAB-0019", "Neha Bhatt", "Complete Blood Count", "To collect"));
        samples.add(new LabSample("LAB-0020", "Asha Rao", "Fasting Blood Sugar", "Testing"));
        samples.add(new LabSample("LAB-0021", "Rahul Verma", "Liver Function Test", "Verified"));
        inventory.add(new InventoryItem("EDTA tubes", 85, 40));
        inventory.add(new InventoryItem("Disposable gloves", 14, 10));
        inventory.add(new InventoryItem("Glucose reagent kits", 2, 3));
        invoices.add(new Invoice("INV-0001", "Asha Rao", 950, 950));
        invoices.add(new Invoice("INV-0002", "Rahul Verma", 1250, 500));
        invoices.add(new Invoice("INV-0003", "Neha Bhatt", 700, 0));
        reports.add(new Report("RPT-001", "Rahul Verma", "Liver Function Test", "Normal", "Verified"));
        reports.add(new Report("RPT-002", "Asha Rao", "Fasting Blood Sugar", "102 mg/dL", "Ready"));
    }

    public synchronized Patient addPatient(String name, int age, String phone, String condition) {
        String id = "P%05d".formatted(patients.size() + 1);
        Patient patient = new Patient(id, name, age, phone, condition);
        patients.add(patient);
        return patient;
    }

    public synchronized List<Patient> patients() { return List.copyOf(patients); }
    public List<Appointment> appointments() { return List.copyOf(appointments); }
    public List<LabSample> samples() { return List.copyOf(samples); }
    public List<InventoryItem> inventory() { return List.copyOf(inventory); }
    public List<Invoice> invoices() { return List.copyOf(invoices); }
    public List<Report> reports() { return List.copyOf(reports); }
}
