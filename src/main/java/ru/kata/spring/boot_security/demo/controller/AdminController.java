package ru.kata.spring.boot_security.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import ru.kata.spring.boot_security.demo.entity.Role;
import ru.kata.spring.boot_security.demo.entity.User;
import ru.kata.spring.boot_security.demo.service.RoleService;
import ru.kata.spring.boot_security.demo.service.UserService;

import javax.validation.Valid;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;
    private final RoleService roleService;

    public AdminController(UserService userService, RoleService roleService) {
        this.userService = userService;
        this.roleService = roleService;
    }

    @GetMapping
    public String adminPanel(Model model) {
        List<User> users = userService.findAllUsers();
        model.addAttribute("users", users != null ? users : Collections.emptyList());
        return "admin/admin-panel";
    }

    @GetMapping("/user")
    public String userPage(Model model) {
        List<User> users = userService.findAllUsers();

        List<User> adminUsers = users.stream()
                .filter(user -> user.getRoles().stream()
                        .anyMatch(role -> role.getName().equals("ROLE_ADMIN")))
                .collect(Collectors.toList());

        model.addAttribute("users", adminUsers != null ? adminUsers : Collections.emptyList());
        return "user-page";
    }



    @GetMapping("/new")
    public String showAddUserForm(Model model) {
        model.addAttribute("newUser", new User())
                .addAttribute("roles", roleService.getAllRoles());
        return "admin/add-new-user";
    }

    @PostMapping("/new")
    public String createUser(@Valid @ModelAttribute("newUser") User user,
                             BindingResult bindingResult,
                             @RequestParam(value = "roles", required = false) List<String> roles,
                             Model model) {

        System.out.println("=== DEBUG: CREATE USER STARTED ===");
        System.out.println("User data: " + user.getFirstName() + " " + user.getLastName() + ", " + user.getEmail());

        if (bindingResult.hasErrors()) {
            System.out.println("Validation errors: " + bindingResult.getAllErrors());
            model.addAttribute("roles", roleService.getAllRoles());
            return "admin/add-new-user";
        }

        try {

            User savedUser = userService.createUser(user);
            System.out.println("=== DEBUG: USER CREATED SUCCESSFULLY ===");
            System.out.println("Saved user ID: " + savedUser.getId());
            System.out.println("Saved user email: " + savedUser.getEmail());

            return "redirect:/admin?success=user_created";

        } catch (Exception e) {
            System.out.println("=== DEBUG: ERROR CREATING USER ===");
            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("error", "Error creating user: " + e.getMessage())
                    .addAttribute("roles", roleService.getAllRoles());
            return "admin/add-new-user";
        }
    }

    @PostMapping("/users/{id}/edit")
    public String updateUser(@PathVariable Long id,
                             @RequestParam String firstName,
                             @RequestParam String lastName,
                             @RequestParam int age,
                             @RequestParam String email,
                             @RequestParam(required = false) String password,
                             @RequestParam(value = "roles", required = false) List<String> roles) {

        try {
            User existingUser = userService.findUserById(id);
            if (existingUser == null) {
                return "redirect:/admin?error=user_not_found";
            }

            existingUser.setFirstName(firstName);
            existingUser.setLastName(lastName);
            existingUser.setAge(age);
            existingUser.setEmail(email);

            if (password != null && !password.trim().isEmpty()) {
            }

            if (roles != null && !roles.isEmpty()) {
                Set<Role> userRoles = new HashSet<>();
                for (String roleName : roles) {
                    Role role = roleService.getAllRoles().stream()
                            .filter(r -> r.getName().equals("ROLE_" + roleName))
                            .findFirst()
                            .orElse(null);
                    if (role != null) {
                        userRoles.add(role);
                    }
                }
                existingUser.setRoles(userRoles);
            }

            userService.updateUser(existingUser);
            return "redirect:/admin?success=user_updated";

        } catch (Exception e) {
            return "redirect:/admin?error=update_failed";
        }
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id) {
        try {
            userService.deleteUser(id);
            return "redirect:/admin?success=user_deleted";
        } catch (Exception e) {
            return "redirect:/admin?error=delete_failed";
        }
    }

    private void setUserRoles(User user, List<Long> roleIds) {
        if (roleIds != null && !roleIds.isEmpty()) {
            Set<Role> roles = new HashSet<>();
            for (Long roleId : roleIds) {
                Role role = roleService.getAllRoles().stream()
                        .filter(r -> r.getId().equals(roleId))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Invalid role ID: " + roleId));
                roles.add(role);
            }
            user.setRoles(roles);
        }
    }
}