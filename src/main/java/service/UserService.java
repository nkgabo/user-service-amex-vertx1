package service;

import exception.UserNotFoundException;
import model.User;
import repository.UserRepository;

import java.util.ArrayList;
import java.util.List;


public class UserService {
    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }


    public User createUser(String name, String email) {
        Long id = repository.generateId();
        User user = new User(id, name, email);
        return repository.save(user);
    }

    public User getUserById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    public User updateUserEmail(Long id, String email) {
        User user = getUserById(id);
        user.setEmail(email);
        return repository.update(user);
    }

    public void deleteUser(Long id) {
        boolean deleted = repository.deleteById(id);
        if (!deleted) {
            throw new UserNotFoundException(id);
        }
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(repository.findAll());
    }

}
