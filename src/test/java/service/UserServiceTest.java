package service;

import exception.UserNotFoundException;
import model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import repository.InMemoryUserRepository;
import repository.UserRepository;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.*;


class UserServiceTest {
    private UserService userService;
    private UserRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryUserRepository();
        userService = new UserService(repository);
    }

    @Test
    void testCreateUser_Success() {
        // When
        User user = userService.createUser("John Doe", "john@example.com");

        // Then
        assertNotNull(user);
        assertNotNull(user.getId());
        assertEquals("John Doe", user.getName());
        assertEquals("john@example.com", user.getEmail());
    }

    @Test
    void testCreateUser_GeneratesUniqueIds() {
        // When
        User user1 = userService.createUser("John Doe", "john@example.com");
        User user2 = userService.createUser("Jane Smith", "jane@example.com");

        // Then
        assertNotEquals(user1.getId(), user2.getId());
    }

    @Test
    void testGetUserById_Success() {
        // Given
        User createdUser = userService.createUser("John Doe", "john@example.com");

        // When
        User foundUser = userService.getUserById(createdUser.getId());

        // Then
        assertNotNull(foundUser);
        assertEquals(createdUser.getId(), foundUser.getId());
        assertEquals(createdUser.getName(), foundUser.getName());
        assertEquals(createdUser.getEmail(), foundUser.getEmail());
    }

    @Test
    void testGetUserById_NotFound() {
        // When and Then
        UserNotFoundException exception = assertThrows(
            UserNotFoundException.class,
            () -> userService.getUserById(999L)
        );
        
        assertEquals(999L, exception.getUserId());
        assertTrue(exception.getMessage().contains("999"));
    }

    @Test
    void testUpdateUserEmail_Success() {
        // Given
        User user = userService.createUser("John Doe", "john@example.com");
        Long userId = user.getId();

        // When
        User updatedUser = userService.updateUserEmail(userId, "newemail@example.com");

        // Then
        assertNotNull(updatedUser);
        assertEquals(userId, updatedUser.getId());
        assertEquals("newemail@example.com", updatedUser.getEmail());
        assertEquals("John Doe", updatedUser.getName()); // Name unchanged
        
        // Verify the change persisted
        User retrievedUser = userService.getUserById(userId);
        assertEquals("newemail@example.com", retrievedUser.getEmail());
    }

    @Test
    void testUpdateUserEmail_NotFound() {
        // When & Then
        UserNotFoundException exception = assertThrows(
            UserNotFoundException.class,
            () -> userService.updateUserEmail(999L, "newemail@example.com")
        );
        
        assertEquals(999L, exception.getUserId());
    }

    @Test
    void testDeleteUser_Success() {
        // Given
        User user = userService.createUser("John Doe", "john@example.com");
        Long userId = user.getId();

        // When
        userService.deleteUser(userId);

        // Then
        UserNotFoundException exception = assertThrows(
            UserNotFoundException.class,
            () -> userService.getUserById(userId)
        );
        assertEquals(userId, exception.getUserId());
    }

    @Test
    void testDeleteUser_NotFound() {
        // When & Then
        UserNotFoundException exception = assertThrows(
            UserNotFoundException.class,
            () -> userService.deleteUser(999L)
        );
        
        assertEquals(999L, exception.getUserId());
    }

    @Test
    void testGetAllUsers() {
        // Given
        User user1 = userService.createUser("John Doe", "john@example.com");
        User user2 = userService.createUser("Jane Smith", "jane@example.com");
        User user3 = userService.createUser("Bob Johnson", "bob@example.com");

        // When
        Collection<User> users = userService.getAllUsers();

        // Then
        assertEquals(3, users.size());
        assertTrue(users.stream().anyMatch(u -> u.getId().equals(user1.getId())));
        assertTrue(users.stream().anyMatch(u -> u.getId().equals(user2.getId())));
        assertTrue(users.stream().anyMatch(u -> u.getId().equals(user3.getId())));
    }

    @Test
    void testGetAllUsers_Empty() {
        // When
        Collection<User> users = userService.getAllUsers();

        // Then
        assertTrue(users.isEmpty());
    }

    @Test
    void testDependencyInjection_DifferentRepository() {
        // Given - Create a new repository and service
        UserRepository newRepository = new InMemoryUserRepository();
        UserService newService = new UserService(newRepository);

        // When - Create user in new service
        User user = newService.createUser("Test User", "test@example.com");

        // Then - User exists in new service but not in old service
        assertNotNull(newService.getUserById(user.getId()));
        
        UserNotFoundException exception = assertThrows(
            UserNotFoundException.class,
            () -> userService.getUserById(user.getId())
        );
        assertEquals(user.getId(), exception.getUserId());
    }

    @Test
    void testCompleteUserLifecycle() {
        // Create
        User user = userService.createUser("John Doe", "john@example.com");
        Long userId = user.getId();
        
        // Read
        User foundUser = userService.getUserById(userId);
        assertEquals("john@example.com", foundUser.getEmail());
        
        // Update
        userService.updateUserEmail(userId, "updated@example.com");
        User updatedUser = userService.getUserById(userId);
        assertEquals("updated@example.com", updatedUser.getEmail());
        
        // Delete
        userService.deleteUser(userId);
        assertThrows(UserNotFoundException.class, () -> userService.getUserById(userId));
    }
}
