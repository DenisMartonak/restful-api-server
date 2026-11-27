package utb.fai.RESTAPIServer;

import java.util.List;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootApplication
public class RestapiServerApplication {

	public static void main(String[] args) {
		SpringApplication.run(RestapiServerApplication.class, args);
	}

}

interface UserRepository extends JpaRepository<MyUser, Long> {
}

@RestController
@RequestMapping("/users")
class UserController {

	private final UserRepository repository;
	private final ObjectMapper mapper;

	UserController(UserRepository repository, ObjectMapper mapper) {
		this.repository = repository;
		this.mapper = mapper;
	}

	@GetMapping
	public List<MyUser> getAll() {
		return repository.findAll();
	}

	@GetMapping("/search")
	public List<MyUser> search(@RequestParam(required = false) String name,
			@RequestParam(required = false) String email,
			@RequestParam(required = false) String phoneNumber) {
		return repository.findAll().stream()
				.filter(u -> containsIgnoreCase(u.getName(), name))
				.filter(u -> containsIgnoreCase(u.getEmail(), email))
				.filter(u -> phoneNumber == null || (u.getPhoneNumber() != null && u.getPhoneNumber().contains(phoneNumber)))
				.toList();
	}

	@GetMapping("/{id}")
	public ResponseEntity<MyUser> getOne(@PathVariable Long id) {
		return ResponseEntity.of(repository.findById(id));
	}

	@PostMapping
	public ResponseEntity<MyUser> create(@RequestBody String body) {
		MyUser user = parse(body);
		if (user == null || !user.isUserDataValid()) {
			return ResponseEntity.badRequest().build();
		}
		user.setId(null);
		return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(user));
	}

	@PutMapping("/{id}")
	public ResponseEntity<MyUser> update(@PathVariable Long id, @RequestBody String body) {
		if (!repository.existsById(id)) {
			return ResponseEntity.notFound().build();
		}
		MyUser user = parse(body);
		if (user == null || !user.isUserDataValid()) {
			return ResponseEntity.badRequest().build();
		}
		user.setId(id);
		return ResponseEntity.ok(repository.save(user));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<MyUser> delete(@PathVariable Long id) {
		return repository.findById(id)
				.map(user -> {
					repository.delete(user);
					return ResponseEntity.ok(user);
				})
				.orElse(ResponseEntity.badRequest().build());
	}

	@DeleteMapping
	public List<MyUser> deleteAll() {
		repository.deleteAll();
		return List.of();
	}

	private MyUser parse(String body) {
		try {
			return mapper.readValue(body, MyUser.class);
		} catch (Exception e) {
			return null;
		}
	}

	private static boolean containsIgnoreCase(String value, String filter) {
		return filter == null || (value != null && value.toLowerCase().contains(filter.toLowerCase()));
	}
}
