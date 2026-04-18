package com.yikanglife.app.util;

public class EmergencyContactItem {
    public long id;
    public String contactName;
    public String contactPhone;
    public String relationship;

    public EmergencyContactItem(long id, String name, String phone, String rel) {
        this.id = id;
        this.contactName = name;
        this.contactPhone = phone;
        this.relationship = rel;
    }
}