package repository;

import model.User;
import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;


public class InMemoryUserRepository implements UserRepository {
    private final ConcurrentHashMap<Long, User> users;
    private final AtomicLong idGenerator;

    public InMemoryUserRepository() {
        this.users = new ConcurrentHashMap<>();
        this.idGenerator = new AtomicLong(0);
    }

    @Override
    public User save(User user) {
        users.put(user.getId(), user);
        return user;
    }

    @Override
    public Optional<User> findById(Long id) {
        return Optional.ofNullable(users.get(id));
    }

    @Override
    public User update(User user) {
        users.put(user.getId(), user);
        return user;
    }

    @Override
    public boolean deleteById(Long id) {
        return users.remove(id) != null;
    }

    @Override
    public Collection<User> findAll() {
        return users.values();
    }

    @Override
    public Long generateId() {
        return idGenerator.incrementAndGet();
    }
}
