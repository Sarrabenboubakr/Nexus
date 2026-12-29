package tn.esprit.autoloc.userservice.controller;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.userservice.dto.*;
import tn.esprit.autoloc.userservice.service.RoleService;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api/roles")
public class RoleController {
 private final RoleService service; public RoleController(RoleService service) { this.service=service; }
 @PostMapping public ResponseEntity<RoleResponse> create(@Valid @RequestBody RoleRequest request) { var role=service.create(request); return ResponseEntity.created(java.net.URI.create("/api/roles/"+role.getId())).body(RoleResponse.from(role)); }
 @GetMapping public List<RoleResponse> all() { return service.findAll().stream().map(RoleResponse::from).toList(); }
 @GetMapping("/{id}") public RoleResponse get(@PathVariable UUID id) { return RoleResponse.from(service.findById(id)); }
 @PutMapping("/{id}") public RoleResponse update(@PathVariable UUID id,@Valid @RequestBody RoleRequest request) { return RoleResponse.from(service.update(id,request)); }
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id) { service.delete(id); return ResponseEntity.noContent().build(); }
}
