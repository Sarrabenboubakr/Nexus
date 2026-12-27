package tn.esprit.autoloc.userservice.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.userservice.model.Role;
import java.util.UUID;
public interface RoleRepository extends JpaRepository<Role, UUID> { boolean existsByNameIgnoreCase(String name); boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id); }
