package tn.esprit.autoloc.userservice.controller;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.userservice.dto.*;
import tn.esprit.autoloc.userservice.service.RefreshTokenService;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api/refresh-tokens") @Transactional(readOnly = true)
public class RefreshTokenController {
 private final RefreshTokenService service; public RefreshTokenController(RefreshTokenService service) { this.service=service; }
 @PostMapping @Transactional public ResponseEntity<RefreshTokenResponse> create(@Valid @RequestBody RefreshTokenCreateRequest request) { var token=service.create(request.userId(),request.token(),request.expiresAt(),request.deviceInfo()); return ResponseEntity.status(201).body(RefreshTokenResponse.from(token)); }
 @GetMapping("/users/{userId}") public List<RefreshTokenResponse> byUser(@PathVariable UUID userId) { return service.byUser(userId).stream().map(RefreshTokenResponse::from).toList(); }
 @PostMapping("/validate") public TokenValidationResponse validate(@Valid @RequestBody TokenValidationRequest request) { return new TokenValidationResponse(service.validate(request.token())); }
 @PostMapping("/{id}/revoke") @Transactional public ResponseEntity<Void> revoke(@PathVariable UUID id) { service.revoke(id); return ResponseEntity.noContent().build(); }
 @PostMapping("/users/{userId}/revoke-all") @Transactional public ResponseEntity<Void> revokeAll(@PathVariable UUID userId) { service.revokeAll(userId); return ResponseEntity.noContent().build(); }
 @DeleteMapping("/expired") @Transactional public java.util.Map<String,Integer> deleteExpired() { return java.util.Map.of("deleted",service.deleteExpired()); }
}
