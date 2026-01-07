package repository;

import model.User;
import java.util.Optional;
import java.util.Collection;


public interface UserRepository {
    User save(User user);
    Optional<User> findById(Long id);
    User update(User user);
    boolean deleteById(Long id);
    Collection<User> findAll();
    Long generateId();
}
