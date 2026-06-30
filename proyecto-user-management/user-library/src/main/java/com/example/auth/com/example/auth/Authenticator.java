package com.example.auth.com.example.auth;

import com.example.auth.model.User;

public abstract class Authenticator {
    
    public abstract User authenticate(String username, String password);
    
    public abstract boolean hasPermission(User user, String resource);
    
    public abstract User getCurrentUser();
    
    public abstract void logout();
}