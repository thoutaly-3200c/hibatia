//package com.collegeconnect.user.exception;
//
//import lombok.Getter;
//import org.springframework.http.HttpStatus;
//
//// ─────────────────────────────────────────────────────
////  Custom Application Exceptions
//// ─────────────────────────────────────────────────────
//
//@Getter
//class AppException extends RuntimeException {
//    private final HttpStatus status;
//    public AppException(String message, HttpStatus status) {
//        super(message);
//        this.status = status;
//    }
//}
//
//public class ResourceNotFoundException extends RuntimeException {
//    public ResourceNotFoundException(String message) { super(message); }
//}
//
//class ConflictException extends RuntimeException {
//    public ConflictException(String message) { super(message); }
//}
//
//class BadRequestException extends RuntimeException {
//    public BadRequestException(String message) { super(message); }
//}
//
//class UnauthorizedException extends RuntimeException {
//    public UnauthorizedException(String message) { super(message); }
//}
//
//class ForbiddenException extends RuntimeException {
//    public ForbiddenException(String message) { super(message); }
//}
//
//class InternalServerException extends RuntimeException {
//    public InternalServerException(String message) { super(message); }
//}
