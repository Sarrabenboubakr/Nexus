package tn.esprit.autoloc.userservice.service;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.userservice.model.RefreshToken;
import tn.esprit.autoloc.userservice.repository.RefreshTokenRepository;
import tn.esprit.autoloc.userservice.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
@Service @Transactional
public class RefreshTokenService {
 private final RefreshTokenRepository tokens; private final UserRepository users;
 public RefreshTokenService(RefreshTokenRepository tokens, UserRepository users) { this.tokens=tokens; this.users=users; }
 public RefreshToken create(UUID userId,String raw,LocalDateTime expiresAt,String deviceInfo) { if(!expiresAt.isAfter(LocalDateTime.now())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Expiration must be in the future"); var user=users.findById(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found")); return tokens.save(new RefreshToken(user,hash(raw),expiresAt,deviceInfo)); }
 @Transactional(readOnly=true) public List<RefreshToken> byUser(UUID userId) { if(!users.existsById(userId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"); return tokens.findByUserId(userId); }
 @Transactional(readOnly=true) public boolean validate(String raw) { return tokens.findByTokenHash(hash(raw)).map(t->t.isValidAt(LocalDateTime.now())).orElse(false); }
 public void revoke(UUID id) { RefreshToken t=tokens.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Refresh token not found")); t.revoke(); }
 public int revokeAll(UUID userId) { if(!users.existsById(userId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"); return tokens.revokeAllForUser(userId,LocalDateTime.now()); }
 public int deleteExpired() { return tokens.deleteExpired(LocalDateTime.now()); }
 private String hash(String raw) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8))); } catch(NoSuchAlgorithmException e) { throw new IllegalStateException("SHA-256 unavailable",e); } }
}
