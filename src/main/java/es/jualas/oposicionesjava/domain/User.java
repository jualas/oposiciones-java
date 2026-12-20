package es.jualas.oposicionesjava.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.Objects;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;

@Entity
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, unique = true, length = 320)
	private String email;

	@Column(name = "hashed_password", nullable = false, length = 255)
	private String hashedPassword;

	@Enumerated(EnumType.STRING)
	@JdbcType(PostgreSQLEnumJdbcType.class)
	@Column(nullable = false, columnDefinition = "userrole")
	private UserRole role;

	@Column(name = "full_name", length = 200)
	private String fullName;

	@Column(name = "is_active")
	private Boolean active;

	@Column(name = "convocatoria_id", length = 160)
	private String convocatoriaId;

	@Column(name = "convocatoria_set_at")
	private LocalDateTime convocatoriaSetAt;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	protected User() {
	}

	public static User newOpositor(String email, String hashedPassword, String fullName) {
		User user = new User();
		user.email = email;
		user.hashedPassword = hashedPassword;
		user.role = UserRole.opositor;
		user.fullName = fullName;
		user.active = true;
		user.createdAt = LocalDateTime.now();
		return user;
	}

	public boolean isActive() {
		return Boolean.TRUE.equals(active);
	}

	public boolean isOpositor() {
		return role == UserRole.opositor;
	}

	public boolean applyConvocatoria(String newId) {
		if (Objects.equals(convocatoriaId, newId)) {
			return false;
		}
		convocatoriaId = newId;
		convocatoriaSetAt = LocalDateTime.now();
		return true;
	}

	public Integer getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getHashedPassword() {
		return hashedPassword;
	}

	public UserRole getRole() {
		return role;
	}

	public String getFullName() {
		return fullName;
	}

	public Boolean getActive() {
		return active;
	}

	public String getConvocatoriaId() {
		return convocatoriaId;
	}

	public LocalDateTime getConvocatoriaSetAt() {
		return convocatoriaSetAt;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
