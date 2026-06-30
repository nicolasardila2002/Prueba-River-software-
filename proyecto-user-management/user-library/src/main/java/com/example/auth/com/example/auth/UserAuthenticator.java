package com.example.auth.com.example.auth;

import com.example.auth.model.User;
import com.example.auth.service.UserService;

public class UserAuthenticator extends Authenticator {
    private final UserService userService;
    private User currentUser;
    
    public UserAuthenticator(UserService userService) {
        this.userService = userService;
    }
    
    @Override
    public User authenticate(String username, String password) {
        if (userService.authenticate(username, password)) {
            currentUser = userService.getUserByUsername(username).orElse(null);
            return currentUser;
        }
        return null;
    }
    
    @Override
    public boolean hasPermission(User user, String resource) {
        if (user == null) return false;
        if ("ADMIN".equals(user.getRole())) return true;
        return true;
    }
    
    @Override
    public User getCurrentUser() {
        return currentUser;
    }
    
    @Override
    public void logout() {
        currentUser = null;
    }
}