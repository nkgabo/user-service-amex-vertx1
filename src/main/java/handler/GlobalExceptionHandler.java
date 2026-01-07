package handler;

import exception.UserNotFoundException;
import io.vertx.core.json.DecodeException;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;

import java.time.Instant;


public class GlobalExceptionHandler {

    public static void handleFailure(RoutingContext ctx) {
        int statusCode = ctx.statusCode();
        Throwable failure = ctx.failure();

        if (statusCode == -1) {
            statusCode = determineStatusCode(failure);
        }

        JsonObject errorResponse = buildErrorResponse(
                statusCode,
                failure,
                ctx.request().path(),
                ctx.request().method().name()
        );

        logError(ctx, statusCode, failure);
        ctx.response()
                .setStatusCode(statusCode)
                .putHeader("Content-Type", "application/json")
                .end(errorResponse.encodePrettily());
    }


    public static void handleException(RoutingContext ctx, Exception exception) {
        int statusCode = determineStatusCode(exception);

        JsonObject errorResponse = buildErrorResponse(
                statusCode,
                exception,
                ctx.request().path(),
                ctx.request().method().name()
        );

        logError(ctx, statusCode, exception);
        ctx.response()
                .setStatusCode(statusCode)
                .putHeader("Content-Type", "application/json")
                .end(errorResponse.encodePrettily());
    }


    public static void handleNotFound(RoutingContext ctx) {
        JsonObject errorResponse = new JsonObject()
                .put("status", 404)
                .put("error", "Not Found")
                .put("message", "The requested endpoint does not exist")
                .put("path", ctx.request().path())
                .put("method", ctx.request().method().name())
                .put("timestamp", Instant.now().toString());

        ctx.response()
                .setStatusCode(404)
                .putHeader("Content-Type", "application/json")
                .end(errorResponse.encodePrettily());
    }


    public static void handleMethodNotAllowed(RoutingContext ctx) {
        JsonObject errorResponse = new JsonObject()
                .put("status", 405)
                .put("error", "Method Not Allowed")
                .put("message", "The HTTP method is not supported for this endpoint")
                .put("path", ctx.request().path())
                .put("method", ctx.request().method().name())
                .put("timestamp", Instant.now().toString());

        ctx.response()
                .setStatusCode(405)
                .putHeader("Content-Type", "application/json")
                .end(errorResponse.encodePrettily());
    }


    public static void handleBadRequest(RoutingContext ctx, String message) {
        JsonObject errorResponse = new JsonObject()
                .put("status", 400)
                .put("error", "Bad Request")
                .put("message", message)
                .put("path", ctx.request().path())
                .put("method", ctx.request().method().name())
                .put("timestamp", Instant.now().toString());

        ctx.response()
                .setStatusCode(400)
                .putHeader("Content-Type", "application/json")
                .end(errorResponse.encodePrettily());
    }


    public static void handlePayloadTooLarge(RoutingContext ctx) {
        JsonObject errorResponse = new JsonObject()
                .put("status", 413)
                .put("error", "Payload Too Large")
                .put("message", "The request payload exceeds the maximum allowed size")
                .put("path", ctx.request().path())
                .put("timestamp", Instant.now().toString());

        ctx.response()
                .setStatusCode(413)
                .putHeader("Content-Type", "application/json")
                .end(errorResponse.encodePrettily());
    }


    public static void handleUnsupportedMediaType(RoutingContext ctx) {
        JsonObject errorResponse = new JsonObject()
                .put("status", 415)
                .put("error", "Unsupported Media Type")
                .put("message", "The request content type is not supported. Expected: application/json")
                .put("path", ctx.request().path())
                .put("contentType", ctx.request().getHeader("Content-Type"))
                .put("timestamp", Instant.now().toString());

        ctx.response()
                .setStatusCode(415)
                .putHeader("Content-Type", "application/json")
                .end(errorResponse.encodePrettily());
    }


    private static int determineStatusCode(Throwable throwable) {
        if (throwable == null) {
            return 500;
        }

        if (throwable instanceof UserNotFoundException) {
            return 404;
        }

        if (throwable instanceof DecodeException) {
            return 400;
        }

        if (throwable instanceof IllegalArgumentException) {
            return 400;
        }

        if (throwable instanceof NullPointerException ||
                throwable instanceof IllegalStateException) {
            return 400;
        }

        return 500;
    }


    private static JsonObject buildErrorResponse(
            int statusCode,
            Throwable throwable,
            String path,
            String method) {

        JsonObject response = new JsonObject()
                .put("status", statusCode)
                .put("error", getErrorName(statusCode))
                .put("path", path)
                .put("method", method)
                .put("timestamp", Instant.now().toString());

        if (throwable != null && throwable.getMessage() != null) {
            response.put("message", throwable.getMessage());
        } else {
            response.put("message", getDefaultMessage(statusCode));
        }

        if (statusCode == 500 && throwable != null) {
            response.put("exception", throwable.getClass().getSimpleName());
        }

        return response;
    }


    private static String getErrorName(int statusCode) {
        return switch (statusCode) {
            case 400 -> "Bad Request";
            case 401 -> "Unauthorized";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            case 408 -> "Request Timeout";
            case 409 -> "Conflict";
            case 413 -> "Payload Too Large";
            case 415 -> "Unsupported Media Type";
            case 429 -> "Too Many Requests";
            case 500 -> "Internal Server Error";
            case 501 -> "Not Implemented";
            case 502 -> "Bad Gateway";
            case 503 -> "Service Unavailable";
            case 504 -> "Gateway Timeout";
            default -> "Error";
        };
    }


    private static String getDefaultMessage(int statusCode) {
        return switch (statusCode) {
            case 400 -> "The request was invalid or cannot be served";
            case 401 -> "Authentication is required";
            case 403 -> "Access to this resource is forbidden";
            case 404 -> "The requested resource was not found";
            case 405 -> "The HTTP method is not supported for this endpoint";
            case 408 -> "The request took too long to process";
            case 409 -> "The request conflicts with the current state";
            case 413 -> "The request payload is too large";
            case 415 -> "The media type is not supported";
            case 429 -> "Too many requests, please slow down";
            case 500 -> "An internal server error occurred";
            case 501 -> "This functionality is not implemented";
            case 502 -> "Invalid response from upstream server";
            case 503 -> "The service is temporarily unavailable";
            case 504 -> "The upstream server timed out";
            default -> "An error occurred while processing the request";
        };
    }

    private static void logError(RoutingContext ctx, int statusCode, Throwable throwable) {
        String logLevel = statusCode >= 500 ? "ERROR" : "WARN";

        System.err.printf("[%s] %s %s %s - Status: %d%n",
                logLevel,
                Instant.now(),
                ctx.request().method(),
                ctx.request().path(),
                statusCode
        );

        if (throwable != null) {
            if (statusCode >= 500) {
                // Log full stack trace for server errors
                System.err.println("Exception: " + throwable.getClass().getName());
                System.err.println("Message: " + throwable.getMessage());
                throwable.printStackTrace(System.err);
            } else {
                // Just log the message for client errors
                System.err.println("Message: " + throwable.getMessage());
            }
        }
    }


    public static boolean isValidContentType(RoutingContext ctx) {
        String contentType = ctx.request().getHeader("Content-Type");
        if (contentType == null) {
            return false;
        }
        return contentType.toLowerCase().startsWith("application/json");
    }

    public static boolean hasBody(RoutingContext ctx) {
        return ctx.body() != null && ctx.body().length() > 0;
    }

}
