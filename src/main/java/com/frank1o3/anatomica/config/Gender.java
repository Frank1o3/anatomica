package com.frank1o3.anatomica.config;

public enum Gender {
    MALE("male"),
    FEMALE("female");

    private final String id;

    Gender(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Gender fromId(String id) {
        for (Gender gender : values()) {
            if (gender.id.equalsIgnoreCase(id)) {
                return gender;
            }
        }
        return MALE;
    }
}
