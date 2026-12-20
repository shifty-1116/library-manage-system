package org.example.library.model;

import java.io.Serializable;

public class LoginUser implements Serializable {
    private int id;
    private String username;
    private String role;
    private Integer readerId;

    public LoginUser() {
    }

    public LoginUser(int id, String username, String role, Integer readerId) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.readerId = readerId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getReaderId() {
        return readerId;
    }

    public void setReaderId(Integer readerId) {
        this.readerId = readerId;
    }

    public boolean isAdmin() {
        return "管理员".equals(role);
    }
}
