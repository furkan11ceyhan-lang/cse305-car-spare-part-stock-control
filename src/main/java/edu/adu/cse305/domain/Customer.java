package edu.adu.cse305.domain;

public class Customer {
    private final String customerID;
    private String name;
    private CustomerType customerType;
    private String phoneNumber;
    private String email;
    private String taxNumber;

    public Customer(String customerID, String name, CustomerType customerType,
                    String phoneNumber, String email, String taxNumber) {
        if (customerID == null || customerID.isBlank()) {
            throw new IllegalArgumentException("customerID is required");
        }
        validateFields(name, customerType, phoneNumber, email, taxNumber);
        this.customerID = customerID.trim();
        this.name = name.trim();
        this.customerType = customerType;
        this.phoneNumber = phoneNumber.trim();
        this.email = email == null ? "" : email.trim();
        this.taxNumber = taxNumber == null ? "" : taxNumber.trim();
    }

    private static void validateFields(String name, CustomerType customerType,
                                       String phoneNumber, String email, String taxNumber) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Customer name is required");
        }
        if (customerType == null) {
            throw new IllegalArgumentException("customerType is required");
        }
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException("phoneNumber is required");
        }
        if (email != null && !email.isBlank() && !email.contains("@")) {
            throw new IllegalArgumentException("Invalid customer email format");
        }
        if (customerType == CustomerType.REPAIR_WORKSHOP && (taxNumber == null || taxNumber.isBlank())) {
            throw new IllegalArgumentException("taxNumber is required for repair workshop customers");
        }
    }

    public void updateProfile(String name, CustomerType customerType,
                              String phoneNumber, String email, String taxNumber) {
        validateFields(name, customerType, phoneNumber, email, taxNumber);
        this.name = name.trim();
        this.customerType = customerType;
        this.phoneNumber = phoneNumber.trim();
        this.email = email == null ? "" : email.trim();
        this.taxNumber = taxNumber == null ? "" : taxNumber.trim();
    }

    public boolean matchesKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String kw = keyword.trim().toLowerCase();
        return customerID.toLowerCase().contains(kw)
                || name.toLowerCase().contains(kw)
                || phoneNumber.toLowerCase().contains(kw)
                || taxNumber.toLowerCase().contains(kw)
                || email.toLowerCase().contains(kw);
    }

    public String getCustomerID() {
        return customerID;
    }

    public String getName() {
        return name;
    }

    public CustomerType getCustomerType() {
        return customerType;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public String getTaxNumber() {
        return taxNumber;
    }
}
