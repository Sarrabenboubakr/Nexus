package tn.esprit.autoloc.userservice.controller;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.userservice.dto.*;
import tn.esprit.autoloc.userservice.service.UserRoleService;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api/user-roles") @Transactional(readOnly = true)
public class UserRoleController {
 private final UserRoleService service; public UserRoleController(UserRoleService service) { this.service=service; }
 @PostMapping @Transactional public ResponseEntity<UserRoleResponse> assign(@Valid @RequestBody UserRoleRequest request) { var a=service.assign(request.userId(),request.roleId(),request.assignedBy()); return ResponseEntity.status(201).body(UserRoleResponse.from(a)); }
 @GetMapping public List<UserRoleResponse> all() { return service.all().stream().map(UserRoleResponse::from).toList(); }
 @GetMapping("/users/{userId}") public List<UserRoleResponse> byUser(@PathVariable UUID userId) { return service.byUser(userId).stream().map(UserRoleResponse::from).toList(); }
 @GetMapping("/roles/{roleId}") public List<UserRoleResponse> byRole(@PathVariable UUID roleId) { return service.byRole(roleId).stream().map(UserRoleResponse::from).toList(); }
 @DeleteMapping("/users/{userId}/roles/{roleId}") @Transactional public ResponseEntity<Void> remove(@PathVariable UUID userId,@PathVariable UUID roleId) { service.remove(userId,roleId); return ResponseEntity.noContent().build(); }
}
