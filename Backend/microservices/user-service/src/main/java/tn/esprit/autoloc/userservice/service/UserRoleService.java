package tn.esprit.autoloc.userservice.service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.userservice.model.*;
import tn.esprit.autoloc.userservice.repository.*;
import java.util.List;
import java.util.UUID;
@Service @Transactional
public class UserRoleService {
 private final UserRoleRepository assignments; private final UserRepository users; private final RoleRepository roles;
 public UserRoleService(UserRoleRepository a, UserRepository u, RoleRepository r) { assignments=a; users=u; roles=r; }
 public UserRole assign(UUID userId, UUID roleId, UUID assignedBy) {
  if(assignments.existsByUserIdAndRoleId(userId,roleId)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Role is already assigned to user");
  User user=users.findById(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found")); Role role=roles.findById(roleId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Role not found"));
  User assigner=assignedBy==null?null:users.findById(assignedBy).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Assigning user not found"));
  try { return assignments.save(new UserRole(user,role,assigner)); } catch(DataIntegrityViolationException e) { throw new ResponseStatusException(HttpStatus.CONFLICT,"Role is already assigned to user"); }
 }
 @Transactional(readOnly=true) public List<UserRole> all() { return assignments.findAll(); }
 @Transactional(readOnly=true) public List<UserRole> byUser(UUID userId) { requireUser(userId); return assignments.findByUserId(userId); }
 @Transactional(readOnly=true) public List<UserRole> byRole(UUID roleId) { if(!roles.existsById(roleId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Role not found"); return assignments.findByRoleId(roleId); }
 public void remove(UUID userId, UUID roleId) { UserRole a=assignments.findByUserIdAndRoleId(userId,roleId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Assignment not found")); assignments.delete(a); }
 private void requireUser(UUID id) { if(!users.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"); }
}
