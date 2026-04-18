package com.yikanglife.app;

/**
 * 联系人数据类
 */
public class Contact {
    public long id;
    public String name;
    public String phone;
    public String relation;

    public Contact(long id, String name, String phone, String relation) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.relation = relation;
    }
}