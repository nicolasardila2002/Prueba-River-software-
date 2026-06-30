package com.example.web.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.Sessions;
import org.zkoss.zk.ui.select.SelectorComposer;
import org.zkoss.zk.ui.select.annotation.Listen;
import org.zkoss.zk.ui.select.annotation.Wire;
import org.zkoss.zul.Button;
import org.zkoss.zul.Checkbox;
import org.zkoss.zul.Combobox;
import org.zkoss.zul.Listbox;
import org.zkoss.zul.Listcell;
import org.zkoss.zul.Listitem;
import org.zkoss.zul.Messagebox;
import org.zkoss.zul.Textbox;
import org.zkoss.zul.Window;

import com.example.auth.UserAuthenticator;
import com.example.auth.dao.UserDAO;
import com.example.auth.exception.UserException;
import com.example.auth.model.User;
import com.example.auth.service.UserService;

public class UserController extends SelectorComposer<Component> {
    private static final long serialVersionUID = 1L;

    @Wire
    private Listbox userListbox;
    @Wire
    private Textbox searchBox;
    @Wire
    private Button searchButton;
    @Wire
    private Button addButton;
    @Wire
    private Button editButton;
    @Wire
    private Button deleteButton;

    @Wire
    private Window userDialog;
    @Wire
    private Textbox usernameTxt;
    @Wire
    private Textbox emailTxt;
    @Wire
    private Textbox passwordTxt;
    @Wire
    private Textbox fullNameTxt;
    @Wire
    private Combobox roleCmb;
    @Wire
    private Checkbox activeChk;
    @Wire
    private Button saveButton;
    @Wire
    private Button cancelButton;

    private UserService userService;
    private List<User> users;
    private User selectedUser;
    private boolean isEditMode;

    @Override
    public void doAfterCompose(Component comp) throws Exception {
        super.doAfterCompose(comp);
        initServices();
        loadUsers();
    }

    private void initServices() {
        String jdbcUrl = "jdbc:postgresql://localhost:5432/userdb";
        String dbUser = "postgres";
        String dbPassword = "postgres";

        UserDAO userDAO = new UserDAO(jdbcUrl, dbUser, dbPassword);
        userService = new UserService(userDAO);
        UserAuthenticator authenticator = new UserAuthenticator(userService);

        Sessions.getCurrent().setAttribute("authenticator", authenticator);
    }

    private void loadUsers() {
        users = userService.getAllUsers();
        renderUserList(users);
    }

    private void renderUserList(List<User> userList) {
        userListbox.getItems().clear();
        for (User user : userList) {
            Listitem item = new Listitem();
            item.setValue(user);

            item.appendChild(new Listcell(String.valueOf(user.getId())));
            item.appendChild(new Listcell(user.getUsername()));
            item.appendChild(new Listcell(user.getEmail()));
            item.appendChild(new Listcell(user.getFullName() != null ? user.getFullName() : ""));
            item.appendChild(new Listcell(user.getRole()));
            item.appendChild(new Listcell(user.isActive() ? "Activo" : "Inactivo"));

            userListbox.appendChild(item);
        }

        if (userListbox.getItemCount() > 0) {
            userListbox.setSelectedIndex(0);
        }
    }

    @Listen("onSelect = #userListbox")
    public void onSelectUser() {
        Listitem item = userListbox.getSelectedItem();
        if (item != null) {
            selectedUser = (User) item.getValue();
            editButton.setDisabled(false);
            deleteButton.setDisabled(false);
        }
    }

    @Listen("onClick = #searchButton")
    public void searchUsers() {
        String searchTerm = searchBox.getValue().toLowerCase().trim();
        if (searchTerm.isEmpty()) {
            renderUserList(users);
            return;
        }

        List<User> filtered = users.stream()
            .filter(u -> u.getUsername().toLowerCase().contains(searchTerm) ||
                        u.getEmail().toLowerCase().contains(searchTerm) ||
                        (u.getFullName() != null && u.getFullName().toLowerCase().contains(searchTerm)))
            .collect(Collectors.toList());
        renderUserList(filtered);
    }

    @Listen("onClick = #addButton")
    public void showAddDialog() {
        isEditMode = false;
        clearDialog();
        userDialog.setTitle("Agregar Usuario");
        userDialog.setVisible(true);
    }

    @Listen("onClick = #editButton")
    public void showEditDialog() {
        if (selectedUser == null) return;

        isEditMode = true;
        usernameTxt.setValue(selectedUser.getUsername());
        emailTxt.setValue(selectedUser.getEmail());
        fullNameTxt.setValue(selectedUser.getFullName() != null ? selectedUser.getFullName() : "");
        roleCmb.setSelectedIndex(roleCmb.getItems().indexOf(
            roleCmb.getItemByLabel(selectedUser.getRole())));
        activeChk.setChecked(selectedUser.isActive());
        passwordTxt.setValue("");

        userDialog.setTitle("Editar Usuario");
        userDialog.setVisible(true);
    }

    @Listen("onClick = #deleteButton")
    public void deleteUser() {
        if (selectedUser == null) return;

        Messagebox.show("¿Está seguro de eliminar el usuario '" + 
                       selectedUser.getUsername() + "'?", 
                       "Confirmar Eliminación", 
                       Messagebox.OK | Messagebox.CANCEL,
                       Messagebox.QUESTION,
                       event -> {
                           if (Messagebox.ON_OK.equals(event.getName())) {
                               try {
                                   userService.deleteUser(selectedUser.getId());
                                   Messagebox.show("Usuario eliminado exitosamente");
                                   loadUsers();
                               } catch (UserException e) {
                                   Messagebox.show("Error: " + e.getMessage(), 
                                                  "Error", Messagebox.OK, Messagebox.ERROR);
                               }
                           }
                       });
    }

    @Listen("onClick = #saveButton")
    public void saveUser() {
        try {
            if (isEditMode) {
                updateUser();
            } else {
                createUser();
            }
            userDialog.setVisible(false);
            loadUsers();
            Messagebox.show("Operación completada exitosamente");
        } catch (UserException e) {
            Messagebox.show("Error: " + e.getMessage(), "Error", 
                           Messagebox.OK, Messagebox.ERROR);
        }
    }

    @Listen("onClick = #cancelButton")
    public void cancelDialog() {
        userDialog.setVisible(false);
    }

    private void createUser() throws UserException {
        User newUser = new User();
        newUser.setUsername(usernameTxt.getValue().trim());
        newUser.setEmail(emailTxt.getValue().trim());
        newUser.setPasswordHash(passwordTxt.getValue());
        newUser.setFullName(fullNameTxt.getValue().trim());
        newUser.setRole(roleCmb.getSelectedItem().getLabel());
        newUser.setActive(activeChk.isChecked());

        userService.createUser(newUser);
    }

    private void updateUser() throws UserException {
        selectedUser.setUsername(usernameTxt.getValue().trim());
        selectedUser.setEmail(emailTxt.getValue().trim());
        if (!passwordTxt.getValue().isEmpty()) {
            selectedUser.setPasswordHash(passwordTxt.getValue());
        }
        selectedUser.setFullName(fullNameTxt.getValue().trim());
        selectedUser.setRole(roleCmb.getSelectedItem().getLabel());
        selectedUser.setActive(activeChk.isChecked());

        userService.updateUser(selectedUser);
    }

    private void clearDialog() {
        usernameTxt.setValue("");
        emailTxt.setValue("");
        passwordTxt.setValue("");
        fullNameTxt.setValue("");
        roleCmb.setSelectedIndex(0);
        activeChk.setChecked(true);
        selectedUser = null;
    }
}