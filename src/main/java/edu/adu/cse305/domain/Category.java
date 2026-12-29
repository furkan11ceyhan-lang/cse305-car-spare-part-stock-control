package edu.adu.cse305.domain;

public class Category {
    private final String categoryID;
    private String name;
    private String description;

    public Category(String categoryID, String name, String description) {
        if (categoryID == null || categoryID.isBlank()) {
            throw new IllegalArgumentException("categoryID is required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name is required");
        }
        this.categoryID = categoryID.trim();
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
    }

    public boolean matches(String query) {
        if (query == null || query.isBlank()) {
            return false;
        }
        return this.name.toLowerCase().contains(query.trim().toLowerCase());
    }

    public void rename(String name, String description) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name is required");
        }
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
    }

    public String getCategoryID() {
        return categoryID;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
