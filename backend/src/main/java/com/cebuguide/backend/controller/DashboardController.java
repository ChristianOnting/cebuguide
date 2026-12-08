package com.cebuguide.backend.controller;

import com.cebuguide.backend.dto.AdminDashboardResponse;
import com.cebuguide.backend.dto.PageResponse;
import com.cebuguide.backend.dto.TouristDashboardResponse;
import com.cebuguide.backend.dto.UserResponse;
import com.cebuguide.backend.model.Role;
import com.cebuguide.backend.repository.UserRepository;
import com.cebuguide.backend.service.AuthService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Role-specific endpoints. Access is enforced by SecurityConfig (ROLE_TOURIST / ROLE_ADMIN). */
@RestController
@RequestMapping("/api")
public class DashboardController {

    private final UserRepository users;
    private final AuthService authService;

    public DashboardController(UserRepository users, AuthService authService) {
        this.users = users;
        this.authService = authService;
    }

    @GetMapping("/tourist/dashboard")
    public TouristDashboardResponse touristDashboard(@AuthenticationPrincipal Jwt jwt) {
        UserResponse user = UserResponse.from(authService.currentUser(jwt));
        return new TouristDashboardResponse(
                "Welcome, " + user.name() + "!",
                user,
                List.of("Explore and search Cebu tourist spots", "Plan day-by-day itineraries and save them to your account",
                        "Edit your profile and change your password"),
                List.of("See spots on an interactive map", "Route, travel time, and weather for each itinerary day"));
    }

    @GetMapping("/admin/dashboard")
    public AdminDashboardResponse adminDashboard() {
        List<UserResponse> recent = users.findTop5ByOrderByCreatedAtDesc().stream().map(UserResponse::from).toList();
        return new AdminDashboardResponse(users.count(), users.countByRole(Role.TOURIST),
                users.countByRole(Role.ADMIN), recent);
    }

    @GetMapping("/admin/users")
    public PageResponse<UserResponse> allUsers(@RequestParam(name = "page", defaultValue = "0") int page,
                                               @RequestParam(name = "size", defaultValue = "20") int size) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));
        return PageResponse.from(users.findAll(pageRequest), UserResponse::from);
    }
}
