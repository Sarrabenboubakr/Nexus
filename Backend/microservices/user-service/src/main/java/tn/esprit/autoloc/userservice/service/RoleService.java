package tn.esprit.autoloc.userservice.service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.userservice.dto.RoleRequest;
import tn.esprit.autoloc.userservice.model.Role;
import tn.esprit.autoloc.userservice.repository.RoleRepository;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
@Service
@Transactional
public class RoleService {
 private final RoleRepository roles;
 public RoleService(RoleRepository roles) { this.roles = roles; }
 @Transactional(readOnly=true) public List<Role> findAll() { return roles.findAll(); }
 @Transactional(readOnly=true) public Role findById(UUID id) { return roles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Role not found")); }
 public Role create(RoleRequest request) { String name = normalize(request.name()); if (roles.existsByNameIgnoreCase(name)) throw conflict(); try { return roles.save(new Role(name, request.description())); } catch (DataIntegrityViolationException e) { throw conflict(); } }
 public Role update(UUID id, RoleRequest request) { Role role = findById(id); String name=normalize(request.name()); if (roles.existsByNameIgnoreCaseAndIdNot(name,id)) throw conflict(); role.update(name,request.description()); try { return roles.save(role); } catch (DataIntegrityViolationException e) { throw conflict(); } }
 public void delete(UUID id) { roles.delete(findById(id)); }
 private String normalize(String s) { return s.trim(); } private ResponseStatusException conflict() { return new ResponseStatusException(HttpStatus.CONFLICT,"Role name already exists"); }
}
