package handler;

import exception.UserNotFoundException;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.http.HttpServer;
import io.vertx.core.json.DecodeException;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import model.User;
import service.UserService;

import java.util.List;


public class UserHandler {
    private final UserService userService;
    private final Vertx vertx;

    public UserHandler(UserService userService, Vertx vertx) {
        this.userService = userService;
        this.vertx = vertx;
    }

    public void start(int port) {
        Router router = Router.router(vertx);

        router.errorHandler(400, GlobalExceptionHandler::handleFailure);
        router.errorHandler(404, GlobalExceptionHandler::handleNotFound);
        router.errorHandler(405, GlobalExceptionHandler::handleMethodNotAllowed);
        router.errorHandler(413, GlobalExceptionHandler::handlePayloadTooLarge);
        router.errorHandler(415, GlobalExceptionHandler::handleUnsupportedMediaType);
        router.errorHandler(500, GlobalExceptionHandler::handleFailure);

        router.route().handler(BodyHandler.create()
                .setBodyLimit(1024 * 1024)); // 1MB limit

        router.route().handler(this::logRequest);
        router.route(HttpMethod.POST, "/users").handler(this::validateContentType);
        router.route(HttpMethod.PUT, "/users/:id/email").handler(this::validateContentType);

        router.post("/users").handler(this::createUser);
        router.get("/users/:id").handler(this::getUserById);
        router.get("/users").handler(this::getAllUsers);
        router.put("/users/:id/email").handler(this::updateUserEmail);
        router.delete("/users/:id").handler(this::deleteUser);

        router.route().handler(GlobalExceptionHandler::handleNotFound);

        HttpServer server = vertx.createHttpServer();
        server.requestHandler(router)
                .listen(port)
                .onSuccess(s -> System.out.println("Server started on port " + port))
                .onFailure(err -> System.err.println("Failed to start server: " + err.getMessage()));
    }


    private void logRequest(RoutingContext ctx) {
        System.out.printf("[INFO] %s %s - RemoteAddr: %s%n",
                ctx.request().method(),
                ctx.request().path(),
                ctx.request().remoteAddress()
        );
        ctx.next();
    }

    private void validateContentType(RoutingContext ctx) {
        if (!GlobalExceptionHandler.isValidContentType(ctx)) {
            GlobalExceptionHandler.handleUnsupportedMediaType(ctx);
            return;
        }
        ctx.next();
    }

    private void createUser(RoutingContext ctx) {
        try {
            if (!GlobalExceptionHandler.hasBody(ctx)) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Request body is required");
                return;
            }

            JsonObject body;
            try {
                body = ctx.body().asJsonObject();
            } catch (DecodeException e) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Invalid JSON format: " + e.getMessage());
                return;
            }

            if (body == null || !body.containsKey("name") || !body.containsKey("email")) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Missing required fields: name and email");
                return;
            }

            String name = body.getString("name");
            String email = body.getString("email");

            if (name == null || name.trim().isEmpty()) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Name cannot be empty");
                return;
            }

            if (email == null || email.trim().isEmpty()) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Email cannot be empty");
                return;
            }

            if (!isValidEmail(email)) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Invalid email format");
                return;
            }

            User user = userService.createUser(name, email);

            ctx.response()
                    .setStatusCode(201)
                    .putHeader("Content-Type", "application/json")
                    .end(userToJson(user).encode());

        } catch (Exception e) {
            GlobalExceptionHandler.handleException(ctx, e);
        }
    }

    private void getUserById(RoutingContext ctx) {
        try {
            Long id = parseId(ctx.pathParam("id"));
            if (id == null) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Invalid user ID format. ID must be a positive number");
                return;
            }

            User user = userService.getUserById(id);

            ctx.response()
                    .setStatusCode(200)
                    .putHeader("Content-Type", "application/json")
                    .end(userToJson(user).encode());

        } catch (UserNotFoundException e) {
            GlobalExceptionHandler.handleException(ctx, e);
        } catch (Exception e) {
            GlobalExceptionHandler.handleException(ctx, e);
        }
    }

    private void getAllUsers(RoutingContext ctx) {
        try {
            List<User> users = userService.getAllUsers();
            ctx.response()
                    .setStatusCode(200)
                    .putHeader("Content-Type", "application/json")
                    .end(usersToJson(users).encode()); // usersToJson should convert List<User> to JsonArray
        } catch (Exception e) {
            GlobalExceptionHandler.handleException(ctx, e);
        }
    }

    private JsonArray usersToJson(List<User> users) {
        return new JsonArray(
                users.stream()
                        .map(this::userToJson) // reuse your existing userToJson(User)
                        .toList()
        );
    }

    private void updateUserEmail(RoutingContext ctx) {
        try {
            Long id = parseId(ctx.pathParam("id"));
            if (id == null) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Invalid user ID format. ID must be a positive number");
                return;
            }

            if (!GlobalExceptionHandler.hasBody(ctx)) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Request body is required");
                return;
            }

            JsonObject body;
            try {
                body = ctx.body().asJsonObject();
            } catch (DecodeException e) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Invalid JSON format: " + e.getMessage());
                return;
            }

            if (body == null || !body.containsKey("email")) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Missing required field: email");
                return;
            }

            String email = body.getString("email");

            if (email == null || email.trim().isEmpty()) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Email cannot be empty");
                return;
            }

            if (!isValidEmail(email)) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Invalid email format");
                return;
            }

            User user = userService.updateUserEmail(id, email);

            ctx.response()
                    .setStatusCode(200)
                    .putHeader("Content-Type", "application/json")
                    .end(userToJson(user).encode());

        } catch (UserNotFoundException e) {
            GlobalExceptionHandler.handleException(ctx, e);
        } catch (Exception e) {
            GlobalExceptionHandler.handleException(ctx, e);
        }
    }

    private void deleteUser(RoutingContext ctx) {
        try {
            Long id = parseId(ctx.pathParam("id"));
            if (id == null) {
                GlobalExceptionHandler.handleBadRequest(ctx, "Invalid user ID format. ID must be a positive number");
                return;
            }

            userService.deleteUser(id);

            ctx.response()
                    .setStatusCode(204)
                    .end();

        } catch (UserNotFoundException e) {
            GlobalExceptionHandler.handleException(ctx, e);
        } catch (Exception e) {
            GlobalExceptionHandler.handleException(ctx, e);
        }
    }

    private JsonObject userToJson(User user) {
        return new JsonObject()
                .put("id", user.getId())
                .put("name", user.getName())
                .put("email", user.getEmail());
    }

    private Long parseId(String idStr) {
        try {
            long id = Long.parseLong(idStr);
            return id > 0 ? id : null; // Only accept positive IDs
        } catch (NumberFormatException e) {
            return null;
        }
    }


    private boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        return email.matches(emailRegex);
    }
}