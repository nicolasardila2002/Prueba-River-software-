package com.example.auth.com.example.auth.service;

import com.example.auth.dao.UserDAO;
import com.example.auth.model.User;
import com.example.auth.exception.UserException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class UserService {
    private final UserDAO userDAO;
    
    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }
    
    public User createUser(User user) throws UserException {
        validateUser(user);
        user.setPasswordHash(hashPassword(user.getPasswordHash()));
        return userDAO.create(user);
    }
    
    public List<User> getAllUsers() {
        return userDAO.findAll();
    }
    
    public Optional<User> getUserById(Long id) {
        return userDAO.findById(id);
    }
    
    public Optional<User> getUserByUsername(String username) {
        return userDAO.findByUsername(username);
    }
    
    public User updateUser(User user) throws UserException {
        if (user.getId() == null) {
            throw new UserException("ID de usuario es requerido para actualizar");
        }
        validateUser(user);
        return userDAO.update(user);
    }
    
    public boolean deleteUser(Long id) throws UserException {
        if (id == null) {
            throw new UserException("ID de usuario es requerido para eliminar");
        }
        return userDAO.delete(id);
    }
    
    private void validateUser(User user) throws UserException {
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            throw new UserException("El nombre de usuario es obligatorio");
        }
        if (user.getUsername().length() < 3) {
            throw new UserException("El nombre de usuario debe tener al menos 3 caracteres");
        }
        
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new UserException("El email es obligatorio");
        }
        if (!isValidEmail(user.getEmail())) {
            throw new UserException("Formato de email inválido");
        }
        
        if (user.getPasswordHash() == null || user.getPasswordHash().trim().isEmpty()) {
            throw new UserException("La contraseña es obligatoria");
        }
        if (user.getPasswordHash().length() < 6) {
            throw new UserException("La contraseña debe tener al menos 6 caracteres");
        }
    }
    
    private boolean isValidEmail(String email) {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@" +
                           "(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        Pattern pattern = Pattern.compile(emailRegex);
        return pattern.matcher(email).matches();
    }
    
    public String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error al hashear contraseña", e);
        }
    }
    
    public boolean authenticate(String username, String password) {
        Optional<User> userOpt = userDAO.findByUsername(username);
        if (userOpt.isEmpty() || !userOpt.get().isActive()) {
            return false;
        }
        
        User user = userOpt.get();
        String hashedPassword = hashPassword(password);
        return hashedPassword.equals(user.getPasswordHash());
    }
}