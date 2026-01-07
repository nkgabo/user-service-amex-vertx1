import handler.UserHandler;
import io.vertx.core.Vertx;
import repository.InMemoryUserRepository;
import repository.UserRepository;
import service.UserService;


public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        Vertx vertx = Vertx.vertx();
        UserRepository repository = new InMemoryUserRepository();
        UserService userService = new UserService(repository);
        UserHandler userHandler = new UserHandler(userService, vertx);
        userHandler.start(port);
    }
}
