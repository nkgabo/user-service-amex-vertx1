package repository;

import model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;


class InMemoryUserRepositoryTest {
    private InMemoryUserRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryUserRepository();
    }

    @Test
    void testSaveAndFindById_Success() {
        // Given
        User user = new User(1L, "John Doe", "john@example.com");

        // When
        repository.save(user);
        Optional<User> found = repository.findById(1L);

        // Then
        assertTrue(found.isPresent());
        assertEquals(user.getId(), found.get().getId());
        assertEquals(user.getName(), found.get().getName());
        assertEquals(user.getEmail(), found.get().getEmail());
    }

    @Test
    void testFindById_NotFound() {
        Optional<User> found = repository.findById(999L);

        assertFalse(found.isPresent());
    }

    @Test
    void testUpdate_Success() {
        // Given
        User user = new User(1L, "John Doe", "john@example.com");
        repository.save(user);

        // When
        user.setEmail("newemail@example.com");
        repository.update(user);
        Optional<User> updated = repository.findById(1L);

        // Then
        assertTrue(updated.isPresent());
        assertEquals("newemail@example.com", updated.get().getEmail());
    }

    @Test
    void testDeleteById_Success() {
        // Given
        User user = new User(1L, "John Doe", "john@example.com");
        repository.save(user);

        // When
        boolean deleted = repository.deleteById(1L);
        Optional<User> found = repository.findById(1L);

        // Then
        assertTrue(deleted);
        assertFalse(found.isPresent());
    }

    @Test
    void testDeleteById_NotFound() {
        // When
        boolean deleted = repository.deleteById(999L);

        // Then
        assertFalse(deleted);
    }

    @Test
    void testFindAll() {
        // Given
        User user1 = new User(1L, "John Doe", "john@example.com");
        User user2 = new User(2L, "Jane Smith", "jane@example.com");
        repository.save(user1);
        repository.save(user2);

        // When
        Collection<User> users = repository.findAll();

        // Then
        assertEquals(2, users.size());
        assertTrue(users.contains(user1));
        assertTrue(users.contains(user2));
    }

    @Test
    void testGenerateId_Incremental() {
        // When
        Long id1 = repository.generateId();
        Long id2 = repository.generateId();
        Long id3 = repository.generateId();

        // Then
        assertEquals(1L, id1);
        assertEquals(2L, id2);
        assertEquals(3L, id3);
    }

    @Test
    void testConcurrentAccess() throws InterruptedException {
        // Given
        int threadCount = 10;
        int operationsPerThread = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        // When - Multiple threads generating IDs and saving users concurrently
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        Long id = repository.generateId();
                        User user = new User(id, "User" + id, "user" + id + "@example.com");
                        repository.save(user);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        // Then
        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        // Verify all users were saved (no ID collisions)
        Collection<User> users = repository.findAll();
        assertEquals(threadCount * operationsPerThread, users.size());
    }

    @Test
    void testConcurrentReadWrite() throws InterruptedException {
        // Given
        User user = new User(1L, "John Doe", "john@example.com");
        repository.save(user);

        int threadCount = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        // When - Multiple threads reading and updating concurrently
        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < 50; j++) {
                        // Read
                        Optional<User> found = repository.findById(1L);
                        assertTrue(found.isPresent());

                        // Update
                        User u = found.get();
                        u.setEmail("email" + index + "_" + j + "@example.com");
                        repository.update(u);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        // Then
        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        // Verify user still exists and has valid data
        Optional<User> finalUser = repository.findById(1L);
        assertTrue(finalUser.isPresent());
        assertNotNull(finalUser.get().getEmail());
    }
}
