package example.brightwater.data;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Data tier: customers. */
@Repository
public class CustomerRepository {

    private final JdbcTemplate jdbc;

    public CustomerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> findByEmail(String email) {
        return jdbc.queryForMap("SELECT customer_id, full_name, email, password_hash FROM customers WHERE email = ?", email);
    }

    public Map<String, Object> findById(long id) {
        return jdbc.queryForMap("SELECT customer_id, full_name, email, address FROM customers WHERE customer_id = ?", id);
    }
}
