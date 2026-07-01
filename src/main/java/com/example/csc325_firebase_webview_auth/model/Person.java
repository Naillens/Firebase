package com.example.csc325_firebase_webview_auth.model;

/**
 * Model class for one Firestore record.
 * docId keeps track of the Firestore document id so records
 * can be deleted from the Edit menu.
 */
public class Person {
    private String docId;
    private String name;
    private String major;
    private int age;

    public Person(String name, String major, int age) {
        this(null, name, major, age);
    }

    public Person(String docId, String name, String major, int age) {
        this.docId = docId;
        this.name = name;
        this.major = major;
        this.age = age;
    }

    public String getDocId() { return docId; }
    public void setDocId(String docId) { this.docId = docId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getMajor() { return major; }
    public void setMajor(String major) { this.major = major; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
}
