package edu.adu.cse305.domain;

public class Supplier {
    private final String supplierID;
    private String companyName;
    private String contactPerson;
    private String phoneNumber;
    private String email;

    public Supplier(String supplierID, String companyName, String contactPerson,
                    String phoneNumber, String email) {
        if (supplierID == null || supplierID.isBlank()) {
            throw new IllegalArgumentException("supplierID is required");
        }
        validateContact(companyName, contactPerson, phoneNumber, email);
        this.supplierID = supplierID.trim();
        this.companyName = companyName.trim();
        this.contactPerson = contactPerson.trim();
        this.phoneNumber = phoneNumber.trim();
        this.email = email.trim();
    }

    private static void validateContact(String companyName, String contactPerson,
                                        String phoneNumber, String email) {
        if (companyName == null || companyName.isBlank()) {
            throw new IllegalArgumentException("companyName is required");
        }
        if (contactPerson == null || contactPerson.isBlank()) {
            throw new IllegalArgumentException("contactPerson is required");
        }
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException("phoneNumber is required");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Valid email is required");
        }
    }

    public void updateContact(String companyName, String contactPerson,
                              String phoneNumber, String email) {
        validateContact(companyName, contactPerson, phoneNumber, email);
        this.companyName = companyName.trim();
        this.contactPerson = contactPerson.trim();
        this.phoneNumber = phoneNumber.trim();
        this.email = email.trim();
    }

    public boolean matchesKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String kw = keyword.trim().toLowerCase();
        return supplierID.toLowerCase().contains(kw)
                || companyName.toLowerCase().contains(kw)
                || contactPerson.toLowerCase().contains(kw)
                || email.toLowerCase().contains(kw);
    }

    public String getSupplierID() {
        return supplierID;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getEmail() {
        return email;
    }
}
